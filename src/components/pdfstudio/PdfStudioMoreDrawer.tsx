import React from 'react';
import {
  Bookmark,
  ChevronDown,
  ChevronUp,
  Columns2,
  Copy,
  EyeOff,
  FolderPlus,
  History,
  Info,
  Layers,
  Maximize2,
  Minimize2,
  RotateCcw,
  Search,
  Settings,
  SlidersHorizontal,
  View,
  X,
} from 'lucide-react';
import type { WorkspaceVisibility } from '../../types/studyDocs';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

interface PdfStudioMoreDrawerProps {
  isOpen: boolean;
  currentPage: number;
  openTabsCount: number;
  closedSessionsCount: number;
  isSplitActive: boolean;
  hideDrawnAnnotations: boolean;
  isCoverActive: boolean;
  isCurrentBookmarked: boolean;
  tabBarHidden: boolean;
  workspaceVisibility: WorkspaceVisibility;
  canToggleBrowserFullscreen: boolean;
  isBrowserFullscreen: boolean;
  onDismiss: () => void;
  onOpenSettings: () => void;
  onToggleSplitScreen: () => void;
  onToggleHideDrawnAnnotations: () => void;
  onShowDocumentInfo: () => void;
  onToggleSearch: () => void;
  onToggleViewPanel: () => void;
  onToggleCoverSheet: () => void;
  onToggleBookmark: () => void;
  onToggleTabBarHidden: () => void;
  onOpenTabSwitcher: () => void;
  onOpenTabManager: () => void;
  onDuplicateCurrentView: () => void;
  onReopenLastClosedTab: () => void;
  onOpenRecentHistory: () => void;
  onOpenGroupsAndPresets: () => void;
  onEnterPresentationMode: () => void;
  onToggleBrowserFullscreen: () => void;
  onSetWorkspaceVisibility: (vis: WorkspaceVisibility) => void;
}

const VISIBILITY_OPTIONS: Array<{ id: WorkspaceVisibility; label: string }> = [
  { id: 'STANDARD', label: 'Standard' },
  { id: 'IMMERSIVE', label: 'Immersive' },
  { id: 'DISTRACTION_FREE', label: 'Distraction-Free' },
];

export const PdfStudioMoreDrawer: React.FC<PdfStudioMoreDrawerProps> = ({
  isOpen,
  currentPage,
  openTabsCount,
  closedSessionsCount,
  isSplitActive,
  hideDrawnAnnotations,
  isCoverActive,
  isCurrentBookmarked,
  tabBarHidden,
  workspaceVisibility,
  canToggleBrowserFullscreen,
  isBrowserFullscreen,
  onDismiss,
  onOpenSettings,
  onToggleSplitScreen,
  onToggleHideDrawnAnnotations,
  onShowDocumentInfo,
  onToggleSearch,
  onToggleViewPanel,
  onToggleCoverSheet,
  onToggleBookmark,
  onToggleTabBarHidden,
  onOpenTabSwitcher,
  onOpenTabManager,
  onDuplicateCurrentView,
  onReopenLastClosedTab,
  onOpenRecentHistory,
  onOpenGroupsAndPresets,
  onEnterPresentationMode,
  onToggleBrowserFullscreen,
  onSetWorkspaceVisibility,
}) => {
  if (!isOpen) return null;
  const tokens = PDF_READER_CHARCOAL_TOKENS;

  const runAndClose = (fn: () => void) => {
    onDismiss();
    fn();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4"
      style={{ backgroundColor: 'rgba(10, 12, 16, 0.68)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Reader Tools and Workspace"
        data-testid="pdf-more-drawer"
        className="w-full sm:max-w-md max-h-[85dvh] overflow-y-auto rounded-t-2xl sm:rounded-2xl border shadow-2xl p-4 space-y-2.5"
        style={{
          backgroundColor: tokens.surfaceElevated,
          borderColor: tokens.border,
          color: tokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-2 pb-1">
          <h3 className="text-[15px] font-extrabold" style={{ color: tokens.textPrimary }}>
            Reader Tools &amp; Workspace
          </h3>
          <button
            type="button"
            data-testid="pdf-more-drawer-close-btn"
            onClick={onDismiss}
            aria-label="Close reader tools drawer"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/5 transition"
            style={{ color: tokens.textSecondary }}
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Core 4 Displaced Options from ROADMAP 4B-2b */}
        <DrawerRow
          icon={<Settings className="w-4 h-4" />}
          title="Reader Settings"
          subtitle="Toolbar layout, reading defaults, and focus options"
          testId="pdf-more-settings-row"
          onClick={() => runAndClose(onOpenSettings)}
        />
        <DrawerRow
          icon={<Columns2 className="w-4 h-4" />}
          title={isSplitActive ? 'Exit Split View' : 'Split View'}
          subtitle={
            isSplitActive
              ? 'Return to single-document reader'
              : 'Compare two tabs or side-by-side notes'
          }
          active={isSplitActive}
          testId="pdf-more-split-row"
          onClick={() => runAndClose(onToggleSplitScreen)}
        />
        <button
          type="button"
          role="switch"
          aria-checked={hideDrawnAnnotations}
          data-testid="pdf-more-hide-notes-row"
          onClick={onToggleHideDrawnAnnotations}
          className="w-full min-h-[52px] px-3 py-2.5 rounded-xl border flex items-center gap-3 text-left transition hover:bg-white/5"
          style={{
            backgroundColor: hideDrawnAnnotations
              ? tokens.accentMutedContainer
              : tokens.surfaceSubtle,
            borderColor: hideDrawnAnnotations ? tokens.accentAmber : tokens.border,
          }}
        >
          <span
            className="shrink-0"
            style={{ color: hideDrawnAnnotations ? tokens.accentWarmYellow : tokens.textSecondary }}
          >
            <EyeOff className="w-4 h-4" />
          </span>
          <span className="flex-1 min-w-0">
            <span className="block text-xs font-bold" style={{ color: tokens.textPrimary }}>
              Hide Drawn Notes
            </span>
            <span className="block text-[11px]" style={{ color: tokens.textSecondary }}>
              Temporarily hide saved highlights, ink, notes &amp; masks
            </span>
          </span>
          <span
            data-testid="pdf-more-hide-notes-switch"
            className="w-10 h-6 rounded-full p-0.5 flex items-center transition shrink-0"
            style={{
              backgroundColor: hideDrawnAnnotations ? tokens.accentAmber : tokens.border,
              justifyContent: hideDrawnAnnotations ? 'flex-end' : 'flex-start',
            }}
          >
            <span
              className="w-5 h-5 rounded-full"
              style={{
                backgroundColor: hideDrawnAnnotations ? tokens.onAccent : tokens.textPrimary,
              }}
            />
          </span>
        </button>
        <DrawerRow
          icon={<Info className="w-4 h-4" />}
          title="Doc Info"
          subtitle="Page count, storage details, and document metadata"
          testId="pdf-more-doc-info-row"
          onClick={() => runAndClose(onShowDocumentInfo)}
        />

        <div className="my-1 border-t" style={{ borderColor: tokens.border }} />

        <DrawerRow
          icon={<Search className="w-4 h-4" />}
          title="Search Document"
          subtitle="Find keywords inside the current PDF"
          testId="pdf-more-search-row"
          onClick={() => runAndClose(onToggleSearch)}
        />
        <DrawerRow
          icon={<SlidersHorizontal className="w-4 h-4" />}
          title="View Modes & Appearance"
          subtitle="Continuous/Single page, zoom, paper tint, brightness"
          testId="pdf-more-view-panel-row"
          onClick={() => runAndClose(onToggleViewPanel)}
        />
        <DrawerRow
          icon={<View className="w-4 h-4" />}
          title={isCoverActive ? 'Disable Recall Cover Sheet' : 'Enable Recall Cover Sheet'}
          subtitle="Mask part of the page for active recall practice"
          active={isCoverActive}
          testId="pdf-more-recall-cover-row"
          onClick={() => runAndClose(onToggleCoverSheet)}
        />
        <DrawerRow
          icon={<Bookmark className="w-4 h-4" />}
          title={
            isCurrentBookmarked ? 'Manage Page Bookmark' : `Bookmark Page ${currentPage + 1}`
          }
          subtitle={`Save or edit a named bookmark on page ${currentPage + 1}`}
          active={isCurrentBookmarked}
          testId="pdf-more-bookmark-row"
          onClick={() => runAndClose(onToggleBookmark)}
        />

        <div className="my-1 border-t" style={{ borderColor: tokens.border }} />

        <DrawerRow
          icon={tabBarHidden ? <ChevronDown className="w-4 h-4" /> : <ChevronUp className="w-4 h-4" />}
          title={tabBarHidden ? 'Show Tab Bar' : 'Hide Tab Bar'}
          subtitle="Toggle the compact document tab strip"
          testId="pdf-more-toggle-tab-bar-row"
          onClick={() => runAndClose(onToggleTabBarHidden)}
        />
        <DrawerRow
          icon={<Layers className="w-4 h-4" />}
          title={`Tab Switcher (${openTabsCount} open)`}
          subtitle="Visual thumbnails of open study documents"
          testId="pdf-more-tab-switcher-row"
          onClick={() => runAndClose(onOpenTabSwitcher)}
        />
        <DrawerRow
          icon={<Layers className="w-4 h-4" />}
          title="Tab Manager"
          subtitle="Reorder, pin, color-tag, and batch close open tabs"
          testId="pdf-more-tab-manager-row"
          onClick={() => runAndClose(onOpenTabManager)}
        />
        <DrawerRow
          icon={<Copy className="w-4 h-4" />}
          title="Duplicate Current View"
          subtitle="Open another tab for side-by-side comparison"
          testId="pdf-more-duplicate-view-row"
          onClick={() => runAndClose(onDuplicateCurrentView)}
        />
        {closedSessionsCount > 0 && (
          <DrawerRow
            icon={<RotateCcw className="w-4 h-4" />}
            title={`Reopen Last Closed (${closedSessionsCount})`}
            subtitle="Restore recently closed document tab"
            testId="pdf-more-reopen-closed-row"
            onClick={() => runAndClose(onReopenLastClosedTab)}
          />
        )}
        <DrawerRow
          icon={<History className="w-4 h-4" />}
          title="Recent History"
          subtitle="Jump back across recent pages"
          testId="pdf-more-history-row"
          onClick={() => runAndClose(onOpenRecentHistory)}
        />
        <DrawerRow
          icon={<FolderPlus className="w-4 h-4" />}
          title="Tab Groups & Presets"
          subtitle="Organize multi-document study sessions"
          testId="pdf-more-groups-presets-row"
          onClick={() => runAndClose(onOpenGroupsAndPresets)}
        />
        <DrawerRow
          icon={<Maximize2 className="w-4 h-4" />}
          title="Presentation Mode (F)"
          subtitle="Full-canvas slide viewer with step controls"
          testId="pdf-more-presentation-row"
          onClick={() => runAndClose(onEnterPresentationMode)}
        />
        {canToggleBrowserFullscreen && (
          <DrawerRow
            icon={
              isBrowserFullscreen ? (
                <Minimize2 className="w-4 h-4" />
              ) : (
                <Maximize2 className="w-4 h-4" />
              )
            }
            title={isBrowserFullscreen ? 'Exit Browser Fullscreen' : 'Browser Fullscreen'}
            subtitle="Toggle native browser fullscreen window"
            active={isBrowserFullscreen}
            testId="pdf-more-browser-fullscreen-row"
            onClick={() => runAndClose(onToggleBrowserFullscreen)}
          />
        )}

        <div className="pt-1 space-y-1.5">
          <div className="text-[11px] font-bold" style={{ color: tokens.textSecondary }}>
            Workspace Visibility
          </div>
          <div className="grid grid-cols-3 gap-2">
            {VISIBILITY_OPTIONS.map((vis) => {
              const selected = workspaceVisibility === vis.id;
              return (
                <button
                  key={vis.id}
                  type="button"
                  data-testid={`pdf-more-visibility-${vis.id.toLowerCase()}`}
                  onClick={() => onSetWorkspaceVisibility(vis.id)}
                  className="min-h-[44px] px-2 py-2 rounded-xl border text-[11px] text-center transition"
                  style={{
                    backgroundColor: selected
                      ? tokens.accentMutedContainer
                      : tokens.surfaceSubtle,
                    borderColor: selected ? tokens.accentAmber : tokens.border,
                    color: selected ? tokens.accentWarmYellow : tokens.textPrimary,
                    fontWeight: selected ? 800 : 500,
                  }}
                >
                  {vis.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};

const DrawerRow: React.FC<{
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  testId: string;
  active?: boolean;
  onClick: () => void;
}> = ({ icon, title, subtitle, testId, active = false, onClick }) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  return (
    <button
      type="button"
      data-testid={testId}
      onClick={onClick}
      className="w-full min-h-[52px] px-3 py-2.5 rounded-xl border flex items-center gap-3 text-left transition hover:bg-white/5"
      style={{
        backgroundColor: active ? tokens.accentMutedContainer : tokens.surfaceSubtle,
        borderColor: active ? tokens.accentAmber : tokens.border,
      }}
    >
      <span
        className="shrink-0"
        style={{ color: active ? tokens.accentWarmYellow : tokens.textPrimary }}
      >
        {icon}
      </span>
      <span className="flex-1 min-w-0">
        <span
          className="block text-xs font-bold truncate"
          style={{ color: active ? tokens.accentWarmYellow : tokens.textPrimary }}
        >
          {title}
        </span>
        <span className="block text-[11px] truncate" style={{ color: tokens.textSecondary }}>
          {subtitle}
        </span>
      </span>
    </button>
  );
};
