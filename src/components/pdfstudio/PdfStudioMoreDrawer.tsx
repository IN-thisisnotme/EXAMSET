import React, { useEffect } from 'react';
import {
  Bookmark,
  ChevronDown,
  ChevronRight,
  ChevronUp,
  Columns2,
  Copy,
  Crop,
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
import {
  resolvePdfAnnotationUiTokens,
  type PdfAnnotationUiTokens,
} from '../../theme/pdfReaderTheme';

const IOS_SWITCH_GREEN = '#34C759';

interface PdfStudioMoreDrawerProps {
  isOpen: boolean;
  currentPage: number;
  openTabsCount: number;
  closedSessionsCount: number;
  isSplitActive: boolean;
  hideDrawnAnnotations: boolean;
  isCoverActive: boolean;
  cropMarginPreview?: boolean;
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
  onToggleCropMarginPreview?: () => void;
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
  { id: 'DISTRACTION_FREE', label: 'Focus' },
];

export const PdfStudioMoreDrawer: React.FC<PdfStudioMoreDrawerProps> = ({
  isOpen,
  currentPage,
  openTabsCount,
  closedSessionsCount,
  isSplitActive,
  hideDrawnAnnotations,
  isCoverActive,
  cropMarginPreview = false,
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
  onToggleCropMarginPreview,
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
  const uiTokens = resolvePdfAnnotationUiTokens(false);

  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onDismiss();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onDismiss]);

  if (!isOpen) return null;

  const runAndClose = (fn: () => void) => {
    onDismiss();
    fn();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4 backdrop-blur-[2px]"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.56)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Reader Tools"
        data-testid="pdf-more-drawer"
        className="w-full max-w-[520px] max-h-[88dvh] flex flex-col overflow-hidden rounded-t-[28px] sm:rounded-[26px] shadow-2xl"
        style={{
          backgroundColor: uiTokens.sheetSurface,
          border: `1px solid ${uiTokens.border}`,
          color: uiTokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* iOS Header: Grabber + Centered Title + Circular Close Pill */}
        <div className="shrink-0">
          <div className="flex justify-center pt-2">
            <div
              className="h-[5px] w-9 rounded-full"
              style={{ backgroundColor: uiTokens.textSecondary, opacity: 0.38 }}
            />
          </div>
          <div className="relative flex items-center justify-center px-3 py-1.5 min-h-[48px]">
            <h3
              className="text-[16px] font-semibold"
              style={{ color: uiTokens.textPrimary }}
            >
              Reader Tools
            </h3>
            <button
              type="button"
              data-testid="pdf-more-drawer-close-btn"
              onClick={onDismiss}
              aria-label="Close reader tools drawer"
              className="absolute right-2 min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl transition hover:opacity-80"
            >
              <span
                className="w-8 h-8 rounded-full flex items-center justify-center"
                style={{
                  backgroundColor: uiTokens.tileSurface,
                  color: uiTokens.textSecondary,
                }}
              >
                <X className="w-4 h-4" />
              </span>
            </button>
          </div>
          <DrawerHairline tokens={uiTokens} />
        </div>

        {/* Inset Grouped Sections */}
        <div className="flex-1 overflow-y-auto px-4 py-3.5 space-y-3.5">
          {/* Group 1: Reader */}
          <div className="space-y-1.5">
            <DrawerSectionTitle title="Reader" tokens={uiTokens} />
            <DrawerGroupCard tokens={uiTokens}>
              <DrawerRow
                icon={<Settings className="w-[18px] h-[18px]" />}
                title="Reader Settings"
                testId="pdf-more-settings-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onOpenSettings)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Columns2 className="w-[18px] h-[18px]" />}
                title={isSplitActive ? 'Exit Split View' : 'Split View'}
                active={isSplitActive}
                testId="pdf-more-split-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleSplitScreen)}
              />
              <DrawerHairline tokens={uiTokens} />
              <button
                type="button"
                role="switch"
                aria-checked={hideDrawnAnnotations}
                data-testid="pdf-more-hide-notes-row"
                onClick={onToggleHideDrawnAnnotations}
                className="w-full min-h-[50px] px-3.5 py-2 flex items-center gap-3 text-left transition hover:bg-white/[0.03]"
              >
                <span
                  className="shrink-0"
                  style={{
                    color: hideDrawnAnnotations ? uiTokens.amberAccent : uiTokens.textSecondary,
                  }}
                >
                  <EyeOff className="w-[18px] h-[18px]" />
                </span>
                <span
                  className="flex-1 min-w-0 text-[13.5px] font-medium truncate"
                  style={{ color: uiTokens.textPrimary }}
                >
                  Hide Drawn Notes
                </span>
                <span
                  data-testid="pdf-more-hide-notes-switch"
                  className="relative inline-flex h-[28px] w-[48px] shrink-0 items-center rounded-full p-[2px] transition-colors duration-200"
                  style={{
                    backgroundColor: hideDrawnAnnotations
                      ? IOS_SWITCH_GREEN
                      : uiTokens.trackInactive,
                  }}
                >
                  <span
                    className="inline-block h-[24px] w-[24px] rounded-full bg-white shadow transition-transform duration-200"
                    style={{
                      transform: hideDrawnAnnotations ? 'translateX(20px)' : 'translateX(0px)',
                    }}
                  />
                </span>
              </button>
              <DrawerHairline tokens={uiTokens} />
              <button
                type="button"
                role="switch"
                aria-checked={cropMarginPreview}
                aria-label="Crop Margin Preview"
                data-testid="pdf-more-crop-margin-row"
                onClick={onToggleCropMarginPreview}
                className="w-full min-h-[50px] px-3.5 py-2 flex items-center gap-3 text-left transition hover:bg-white/[0.03]"
              >
                <span
                  className="shrink-0"
                  style={{ color: cropMarginPreview ? uiTokens.amberAccent : uiTokens.textSecondary }}
                >
                  <Crop className="w-[18px] h-[18px]" />
                </span>
                <span
                  className="flex-1 min-w-0 text-[13.5px] font-medium truncate"
                  style={{ color: uiTokens.textPrimary }}
                >
                  Crop Margin Preview
                </span>
                <span
                  data-testid="pdf-more-crop-margin-switch"
                  className="relative inline-flex h-[28px] w-[48px] shrink-0 items-center rounded-full p-[2px] transition-colors duration-200"
                  style={{
                    backgroundColor: cropMarginPreview ? IOS_SWITCH_GREEN : uiTokens.trackInactive,
                  }}
                >
                  <span
                    className="inline-block h-[24px] w-[24px] rounded-full bg-white shadow transition-transform duration-200"
                    style={{ transform: cropMarginPreview ? 'translateX(20px)' : 'translateX(0px)' }}
                  />
                </span>
              </button>
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Info className="w-[18px] h-[18px]" />}
                title="Doc Info"
                testId="pdf-more-doc-info-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onShowDocumentInfo)}
              />
            </DrawerGroupCard>
          </div>

          {/* Group 2: Study */}
          <div className="space-y-1.5">
            <DrawerSectionTitle title="Study" tokens={uiTokens} />
            <DrawerGroupCard tokens={uiTokens}>
              <DrawerRow
                icon={<Search className="w-[18px] h-[18px]" />}
                title="Search Document"
                testId="pdf-more-search-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleSearch)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<SlidersHorizontal className="w-[18px] h-[18px]" />}
                title="View Modes & Appearance"
                testId="pdf-more-view-panel-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleViewPanel)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<View className="w-[18px] h-[18px]" />}
                title={isCoverActive ? 'Disable Recall Cover' : 'Recall Cover Sheet'}
                active={isCoverActive}
                testId="pdf-more-recall-cover-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleCoverSheet)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Bookmark className="w-[18px] h-[18px]" />}
                title={isCurrentBookmarked ? 'Manage Bookmark' : `Bookmark Page ${currentPage + 1}`}
                active={isCurrentBookmarked}
                testId="pdf-more-bookmark-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleBookmark)}
              />
            </DrawerGroupCard>
          </div>

          {/* Group 3: Tabs & View */}
          <div className="space-y-1.5">
            <DrawerSectionTitle title="Tabs & View" tokens={uiTokens} />
            <DrawerGroupCard tokens={uiTokens}>
              <DrawerRow
                icon={
                  tabBarHidden ? (
                    <ChevronDown className="w-[18px] h-[18px]" />
                  ) : (
                    <ChevronUp className="w-[18px] h-[18px]" />
                  )
                }
                title={tabBarHidden ? 'Show Tab Bar' : 'Hide Tab Bar'}
                testId="pdf-more-toggle-tab-bar-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onToggleTabBarHidden)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Layers className="w-[18px] h-[18px]" />}
                title={`Tabs (${openTabsCount})`}
                testId="pdf-more-tab-switcher-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onOpenTabSwitcher)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Layers className="w-[18px] h-[18px]" />}
                title="Tab Manager"
                testId="pdf-more-tab-manager-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onOpenTabManager)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Copy className="w-[18px] h-[18px]" />}
                title="Duplicate View"
                testId="pdf-more-duplicate-view-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onDuplicateCurrentView)}
              />
              {closedSessionsCount > 0 && (
                <>
                  <DrawerHairline tokens={uiTokens} />
                  <DrawerRow
                    icon={<RotateCcw className="w-[18px] h-[18px]" />}
                    title={`Reopen Closed (${closedSessionsCount})`}
                    testId="pdf-more-reopen-closed-row"
                    tokens={uiTokens}
                    onClick={() => runAndClose(onReopenLastClosedTab)}
                  />
                </>
              )}
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<History className="w-[18px] h-[18px]" />}
                title="Recent History"
                testId="pdf-more-history-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onOpenRecentHistory)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<FolderPlus className="w-[18px] h-[18px]" />}
                title="Tab Groups & Presets"
                testId="pdf-more-groups-presets-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onOpenGroupsAndPresets)}
              />
              <DrawerHairline tokens={uiTokens} />
              <DrawerRow
                icon={<Maximize2 className="w-[18px] h-[18px]" />}
                title="Presentation (F)"
                testId="pdf-more-presentation-row"
                tokens={uiTokens}
                onClick={() => runAndClose(onEnterPresentationMode)}
              />
              {canToggleBrowserFullscreen && (
                <>
                  <DrawerHairline tokens={uiTokens} />
                  <DrawerRow
                    icon={
                      isBrowserFullscreen ? (
                        <Minimize2 className="w-[18px] h-[18px]" />
                      ) : (
                        <Maximize2 className="w-[18px] h-[18px]" />
                      )
                    }
                    title={isBrowserFullscreen ? 'Exit Fullscreen' : 'Fullscreen'}
                    active={isBrowserFullscreen}
                    testId="pdf-more-browser-fullscreen-row"
                    tokens={uiTokens}
                    onClick={() => runAndClose(onToggleBrowserFullscreen)}
                  />
                </>
              )}
            </DrawerGroupCard>
          </div>

          {/* Group 4: Workspace Visibility Segmented Control */}
          <div className="space-y-1.5">
            <DrawerSectionTitle title="Visibility" tokens={uiTokens} />
            <DrawerGroupCard tokens={uiTokens}>
              <div className="p-2">
                <div
                  className="grid grid-cols-3 gap-[3px] rounded-[10px] p-[3px]"
                  style={{ backgroundColor: uiTokens.sheetSurface }}
                >
                  {VISIBILITY_OPTIONS.map((vis) => {
                    const selected = workspaceVisibility === vis.id;
                    return (
                      <button
                        key={vis.id}
                        type="button"
                        data-testid={`pdf-more-visibility-${vis.id.toLowerCase()}`}
                        onClick={() => onSetWorkspaceVisibility(vis.id)}
                        className="min-h-[44px] rounded-[8px] px-2 text-[11.5px] transition truncate"
                        style={{
                          backgroundColor: selected ? uiTokens.tileSurface : 'transparent',
                          color: selected ? uiTokens.amberAccent : uiTokens.textSecondary,
                          fontWeight: selected ? 600 : 500,
                          border: selected
                            ? `1px solid ${uiTokens.border}`
                            : '1px solid transparent',
                        }}
                      >
                        {vis.label}
                      </button>
                    );
                  })}
                </div>
              </div>
            </DrawerGroupCard>
          </div>
        </div>
      </div>
    </div>
  );
};

const DrawerSectionTitle: React.FC<{
  title: string;
  tokens: PdfAnnotationUiTokens;
}> = ({ title, tokens }) => (
  <h4
    className="px-1.5 text-[11px] font-semibold uppercase tracking-[0.06em]"
    style={{ color: tokens.textSecondary }}
  >
    {title}
  </h4>
);

const DrawerGroupCard: React.FC<{
  tokens: PdfAnnotationUiTokens;
  children: React.ReactNode;
}> = ({ tokens, children }) => (
  <div
    className="overflow-hidden rounded-[14px]"
    style={{
      backgroundColor: tokens.tileSurface,
      border: '1px solid rgba(255,255,255,0.06)',
    }}
  >
    {children}
  </div>
);

const DrawerHairline: React.FC<{ tokens: PdfAnnotationUiTokens }> = ({ tokens }) => (
  <div
    className="w-full"
    style={{ height: '1px', backgroundColor: tokens.divider, opacity: 0.45 }}
  />
);

const DrawerRow: React.FC<{
  icon: React.ReactNode;
  title: string;
  testId: string;
  tokens: PdfAnnotationUiTokens;
  active?: boolean;
  onClick: () => void;
}> = ({ icon, title, testId, tokens, active = false, onClick }) => (
  <button
    type="button"
    data-testid={testId}
    onClick={onClick}
    className="w-full min-h-[50px] px-3.5 py-2 flex items-center gap-3 text-left transition hover:bg-white/[0.03]"
    style={{
      backgroundColor: active ? tokens.amberMutedContainer : 'transparent',
    }}
  >
    <span
      className="shrink-0"
      style={{ color: active ? tokens.amberAccent : tokens.textSecondary }}
    >
      {icon}
    </span>
    <span
      className="flex-1 min-w-0 text-[13.5px] truncate"
      style={{
        color: active ? tokens.amberAccent : tokens.textPrimary,
        fontWeight: active ? 600 : 500,
      }}
    >
      {title}
    </span>
    <ChevronRight
      className="w-[18px] h-[18px] shrink-0"
      style={{ color: tokens.textSecondary, opacity: 0.5 }}
    />
  </button>
);
