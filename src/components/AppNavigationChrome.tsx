import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  CalendarClock,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Eye,
  FileImage,
  Folder,
  HelpCircle,
  Menu,
  Palette,
  Search,
  Settings,
  X,
} from 'lucide-react';
import { QuestionPaper } from '../types/exam';
import {
  ActiveTab,
  type CoreBottomNavTabSpec,
  resolveCoreBottomNavTabs,
} from '../types/navigation';
import { type ExamMode } from '../types/upsc';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';

export type { CoreBottomNavTabSpec };
export { resolveCoreBottomNavTabs };

export type NavGroup = 'exam' | 'study' | 'focus';

export interface NavItemConfig {
  id: ActiveTab;
  label: string;
  shortLabel: string;
  icon: React.ReactNode;
  badge?: string;
  group: NavGroup;
}

export const NAV_GROUP_LABELS: Record<NavGroup, string> = {
  exam: 'Assessment',
  study: 'Study & Languages',
  focus: 'Focus & Backup',
};

interface AppTopHeaderProps {
  currentPaper?: QuestionPaper | null;
  activeTab: ActiveTab;
  navItems: NavItemConfig[];
  canGoBackInApp: boolean;
  railExpanded?: boolean;
  mobileMenuOpen: boolean;
  examMode?: ExamMode;
  upscTargetYear?: number;
  onToggleExamMode?: () => void;
  onBackStep: () => void;
  onToggleRailExpanded?: () => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenSearchModal?: () => void;
  onOpenAppGuide: () => void;
  onOpenThemeModal: () => void;
  onOpenFontModal?: () => void;
  onOpenCountdowns: () => void;
  onToggleMobileMenu: () => void;
}

export const AppTopHeader: React.FC<AppTopHeaderProps> = ({
  activeTab,
  navItems,
  canGoBackInApp,
  mobileMenuOpen,
  examMode = 'STANDARD',
  upscTargetYear = 2026,
  onToggleExamMode,
  onBackStep,
  onNavigateTab,
  onOpenSearchModal,
  onOpenAppGuide,
  onOpenThemeModal,
  onOpenCountdowns,
  onToggleMobileMenu,
}) => {
  const { colors, tokens, appearance } = useTheme();
  const navPref = appearance.navigationLayout;
  const [menuQuery, setMenuQuery] = useState<string>('');
  const [openGroups, setOpenGroups] = useState<Record<NavGroup, boolean>>({
    exam: true,
    study: true,
    focus: true,
  });

  const normalizedMenuQuery = menuQuery.trim().toLowerCase();
  const filteredNavItems = useMemo(() => {
    if (!normalizedMenuQuery) return navItems;
    return navItems.filter(
      (item) =>
        item.label.toLowerCase().includes(normalizedMenuQuery) ||
        item.shortLabel.toLowerCase().includes(normalizedMenuQuery)
    );
  }, [navItems, normalizedMenuQuery]);

  const toggleGroup = (grp: NavGroup) => {
    setOpenGroups((prev) => ({ ...prev, [grp]: !prev[grp] }));
  };

  const showBackButton = canGoBackInApp || mobileMenuOpen;

  return (
    <>
      {/* [DEPRECATED 2026-12-10] Reason: Chunk 4B-2a Flexcil-style minimal Home shell removes ExamSet title, subtitle, Set pill, Std/UPSC chip, text buttons, and secondary header tab strip from AppTopHeader, preserving strictly conditional < Back, Search, and Settings icon buttons in a ~44px header. Restore if: verbose branded header bar is requested. */}
      <header
        data-sticky-header="app"
        data-testid="app-minimal-header"
        className="sticky top-0 z-40 border-b backdrop-blur-md pt-[env(safe-area-inset-top,0px)]"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
        }}
      >
        <div className="max-w-[1600px] mx-auto px-1.5 sm:px-4 lg:px-6">
          <div className="flex items-center justify-between h-[44px] min-h-[44px] gap-1 es-landscape-app-header-row">
            <div className="flex items-center min-w-0">
              <button
                type="button"
                onClick={onBackStep}
                data-testid="topbar-back-button"
                aria-hidden={!showBackButton}
                tabIndex={showBackButton ? 0 : -1}
                className={`min-h-[44px] flex items-center justify-center rounded-lg transition-all overflow-hidden ${
                  showBackButton
                    ? 'min-w-[44px] w-[44px] opacity-100 pointer-events-auto'
                    : 'w-0 min-w-0 opacity-0 pointer-events-none'
                }`}
                style={{
                  color: colors.inkBold,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
                title="Back"
                aria-label="Back"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
            </div>

            <div className="flex-1" />

            <div className="flex items-center gap-0.5 flex-shrink-0">
              <button
                type="button"
                onClick={() => onOpenSearchModal?.()}
                data-testid="topbar-search-button"
                className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-black/5 dark:hover:bg-white/5"
                style={{
                  color: colors.inkBold,
                  transitionDuration: `${tokens.motionMs(150)}ms`,
                }}
                title="Search question sets, PDFs, and notes"
                aria-label="Search"
              >
                <Search className="w-[19px] h-[19px]" />
              </button>

              <button
                type="button"
                onClick={onOpenThemeModal}
                data-testid="topbar-settings-button"
                className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-black/5 dark:hover:bg-white/5"
                style={{
                  color: colors.inkBold,
                  transitionDuration: `${tokens.motionMs(150)}ms`,
                }}
                title="Settings & Appearance Studio"
                aria-label="Settings"
              >
                <Settings className="w-[19px] h-[19px]" />
              </button>
            </div>
          </div>
        </div>
      </header>

      {/* Smooth Slide-In Side Panel Drawer triggered from More tab (sibling of backdrop-blur header so fixed positioning spans 100dvh cleanly) */}
      {navPref !== 'NAVIGATION_RAIL' && (
        <div
          data-testid="side-panel-drawer-backdrop"
          aria-hidden={!mobileMenuOpen}
          className={`fixed inset-0 z-50 transition-opacity ${
            mobileMenuOpen
              ? 'opacity-100 pointer-events-auto'
              : 'opacity-0 pointer-events-none'
          }`}
          style={{
            backgroundColor: 'rgba(15, 23, 42, 0.45)',
            transitionDuration: `${tokens.motionMs(200)}ms`,
          }}
          onClick={() => {
            if (mobileMenuOpen) onToggleMobileMenu();
          }}
        >
          <aside
            data-testid="side-panel-drawer"
            role="dialog"
            aria-modal={mobileMenuOpen}
            aria-label="Studio Side Panel"
            className={`fixed inset-y-0 left-0 w-[min(86vw,340px)] h-[100dvh] border-r shadow-2xl flex flex-col transition-transform ease-out ${
              mobileMenuOpen ? 'translate-x-0' : '-translate-x-full'
            }`}
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              transitionDuration: `${tokens.motionMs(220)}ms`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            {/* Side Panel Top-Left < Back Return Header */}
            <div
              className="flex items-center gap-2 px-2 py-1.5 pt-[max(0.375rem,env(safe-area-inset-top))] border-b flex-shrink-0"
              style={{ borderColor: colors.border }}
            >
              <button
                type="button"
                onClick={onToggleMobileMenu}
                data-testid="side-panel-back-button"
                className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg transition hover:bg-black/5 dark:hover:bg-white/5"
                style={{ color: colors.inkBold }}
                aria-label="Back from side panel"
                title="Back"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
              <div className="min-w-0 flex-1">
                <div className="text-sm font-extrabold truncate" style={{ color: colors.inkBold }}>
                  {examMode === 'UPSC_CSE' ? `UPSC CSE ${upscTargetYear}` : 'Studio Tools'}
                </div>
              </div>
            </div>

            {/* Scrollable Side Panel Body */}
            <div
              className="flex-1 overflow-y-auto overscroll-contain px-3 pt-3 pb-[max(1.5rem,env(safe-area-inset-bottom))] space-y-2.5"
              style={{ scrollbarWidth: 'thin' }}
            >
              {/* Destination Search */}
              <div className="relative">
                <Search className="w-4 h-4 absolute left-3 top-3" style={{ color: colors.muted }} />
                <input
                  type="text"
                  value={menuQuery}
                  onChange={(e) => setMenuQuery(e.target.value)}
                  placeholder="Filter workspaces & tools..."
                  className="w-full min-h-[44px] pl-9 pr-11 py-2 text-xs font-medium focus:outline-none"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    border: `1px solid ${colors.border}`,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                {menuQuery && (
                  <button
                    type="button"
                    onClick={() => setMenuQuery('')}
                    className="absolute right-0.5 top-0 min-w-[44px] min-h-[44px] flex items-center justify-center"
                    style={{ color: colors.muted, borderRadius: `${tokens.controlRadiusPx}px` }}
                    aria-label="Clear filter"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>

              {/* Quick UPSC Mode Toggle inside Side Panel */}
              {onToggleExamMode && !normalizedMenuQuery && (
                <button
                  type="button"
                  onClick={onToggleExamMode}
                  className="w-full min-h-[48px] flex items-center justify-between gap-2 px-3 py-2 border text-left transition"
                  style={{
                    backgroundColor: examMode === 'UPSC_CSE' ? colors.tealLight : colors.surfaceVariant,
                    borderColor: examMode === 'UPSC_CSE' ? colors.teal : colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <div>
                    <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      {examMode === 'UPSC_CSE'
                        ? `UPSC CSE Mode (Prelims ${upscTargetYear})`
                        : 'Standard ExamSet Mode'}
                    </div>
                    <div className="text-[0.65rem]" style={{ color: colors.inkMuted }}>
                      {examMode === 'UPSC_CSE'
                        ? 'Tap to switch back to Standard workspace'
                        : 'Tap to activate UPSC Prelims Studio'}
                    </div>
                  </div>
                  <span
                    className="px-2.5 py-1 text-[0.6875rem] font-extrabold border"
                    style={{
                      backgroundColor: examMode === 'UPSC_CSE' ? colors.teal : colors.surface,
                      color: examMode === 'UPSC_CSE' ? colors.onAccentText : colors.inkBold,
                      borderColor: examMode === 'UPSC_CSE' ? colors.teal : colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {examMode === 'UPSC_CSE' ? 'UPSC' : 'Std'}
                  </span>
                </button>
              )}

              {/* Pinned Utilities */}
              {!normalizedMenuQuery && (
                <div className="grid grid-cols-3 gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      onToggleMobileMenu();
                      onOpenCountdowns();
                    }}
                    className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 px-1.5 py-1.5 text-[10.5px] font-bold border transition"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <CalendarClock className="w-3.5 h-3.5" style={{ color: colors.amber }} />
                    <span>Countdowns</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onToggleMobileMenu();
                      onOpenAppGuide();
                    }}
                    className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 px-1.5 py-1.5 text-[10.5px] font-bold border transition"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <HelpCircle className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                    <span>Guide</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onToggleMobileMenu();
                      onOpenThemeModal();
                    }}
                    className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 px-1.5 py-1.5 text-[10.5px] font-bold border transition"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    <Palette className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
                    <span>Themes</span>
                  </button>
                </div>
              )}

              {/* Grouped Tools (including Knowledge, Vocab, Dictation, Planner, Brain Lab, Vault, etc.) */}
              {(['exam', 'study', 'focus'] as const).map((grp) => {
                const itemsInGroup = filteredNavItems.filter((item) => item.group === grp);
                if (itemsInGroup.length === 0) return null;
                const isGroupExpanded = Boolean(normalizedMenuQuery) || openGroups[grp];
                return (
                  <div key={grp} className="space-y-1">
                    <button
                      type="button"
                      onClick={() => toggleGroup(grp)}
                      className="w-full min-h-[44px] flex items-center justify-between px-2 py-1 text-[0.65rem] font-black uppercase tracking-wider"
                      style={{ color: colors.muted, borderRadius: `${tokens.controlRadiusPx}px` }}
                    >
                      <span>{NAV_GROUP_LABELS[grp]}</span>
                      {isGroupExpanded ? (
                        <ChevronUp className="w-3.5 h-3.5" />
                      ) : (
                        <ChevronDown className="w-3.5 h-3.5" />
                      )}
                    </button>
                    {isGroupExpanded && (
                      <div className="space-y-1">
                        {itemsInGroup.map((item) => {
                          const isActive = activeTab === item.id;
                          return (
                            <button
                              key={item.id}
                              type="button"
                              onClick={() => onNavigateTab(item.id)}
                              className="w-full min-h-[44px] flex items-center justify-between px-3 py-2 text-xs font-bold transition"
                              style={
                                isActive
                                  ? {
                                      backgroundColor: colors.primaryButtonBg,
                                      color: colors.primaryButtonText,
                                      borderRadius: `${tokens.controlRadiusPx}px`,
                                      transitionDuration: `${tokens.motionMs(160)}ms`,
                                    }
                                  : {
                                      color: colors.ink,
                                      backgroundColor: colors.surfaceVariant,
                                      borderRadius: `${tokens.controlRadiusPx}px`,
                                      transitionDuration: `${tokens.motionMs(160)}ms`,
                                    }
                              }
                            >
                              <div className="flex items-center gap-2.5 min-w-0">
                                {item.icon}
                                <span className="truncate">{item.label}</span>
                              </div>
                              {item.badge && (
                                <span
                                  className="text-[0.6875rem] px-2 py-0.5 bg-black/15 flex-shrink-0"
                                  style={{ borderRadius: `${tokens.pillRadiusPx}px` }}
                                >
                                  {item.badge}
                                </span>
                              )}
                            </button>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              })}

              {filteredNavItems.length === 0 && (
                <div className="py-4 text-center text-xs space-y-2" style={{ color: colors.muted }}>
                  <div>No workspaces match "{menuQuery}".</div>
                  <button
                    type="button"
                    onClick={() => setMenuQuery('')}
                    className="min-h-[44px] px-3 py-1.5 font-bold border"
                    style={{
                      borderColor: colors.border,
                      color: colors.teal,
                      backgroundColor: colors.surfaceVariant,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    Clear Filter
                  </button>
                </div>
              )}
            </div>
          </aside>
        </div>
      )}
    </>
  );
};

interface DesktopNavigationRailProps {
  activeTab: ActiveTab;
  navItems: NavItemConfig[];
  railExpanded: boolean;
  onToggleRailExpanded?: () => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenCountdowns?: () => void;
}

export const DesktopNavigationRail: React.FC<DesktopNavigationRailProps> = ({
  activeTab,
  navItems,
  railExpanded,
  onToggleRailExpanded,
  onNavigateTab,
  onOpenCountdowns,
}) => {
  const { colors, tokens, appearance, adaptiveMetrics } = useTheme();
  const navPref = appearance.navigationLayout;
  const [railQuery, setRailQuery] = useState<string>('');
  const [openGroups, setOpenGroups] = useState<Record<NavGroup, boolean>>({
    exam: true,
    study: true,
    focus: true,
  });

  if (navPref === 'BOTTOM_BAR') return null;
  if (navPref === 'AUTO' && adaptiveMetrics.shouldCollapseRail) return null;

  const q = railExpanded ? railQuery.trim().toLowerCase() : '';
  const visibleItems = q
    ? navItems.filter(
        (item) =>
          item.label.toLowerCase().includes(q) || item.shortLabel.toLowerCase().includes(q)
      )
    : navItems;

  return (
    <aside
      className={`${
        navPref === 'NAVIGATION_RAIL' ? 'flex' : 'hidden lg:flex'
      } flex-col flex-shrink-0 p-2.5 self-start sticky top-[3.5rem] max-h-[calc(100dvh-4.5rem)] overflow-y-auto overscroll-contain transition-all ${
        railExpanded ? 'w-56 xl:w-60' : 'w-[62px] sm:w-[72px]'
      }`}
      style={{
        ...resolveCardSurfaceCss(colors, tokens),
        transitionDuration: `${tokens.motionMs(200)}ms`,
        scrollbarWidth: 'thin',
      }}
    >
      <div className="space-y-2.5">
        {onToggleRailExpanded && (
          <div className={`flex ${railExpanded ? 'justify-end' : 'justify-center'}`}>
            <button
              type="button"
              onClick={onToggleRailExpanded}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
              title={railExpanded ? 'Collapse Sidebar Rail' : 'Expand Sidebar Rail'}
              aria-label="Toggle workspace navigation rail"
            >
              {railExpanded ? <ChevronLeft className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
            </button>
          </div>
        )}

        {railExpanded && (
          <div className="space-y-1.5">
            <div className="relative">
              <Search className="w-3.5 h-3.5 absolute left-2.5 top-3.5" style={{ color: colors.muted }} />
              <input
                type="text"
                value={railQuery}
                onChange={(e) => setRailQuery(e.target.value)}
                placeholder="Quick filter..."
                className="w-full min-h-[44px] pl-8 pr-9 py-1.5 text-xs focus:outline-none"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  border: `1px solid ${colors.border}`,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              {railQuery && (
                <button
                  type="button"
                  onClick={() => setRailQuery('')}
                  className="absolute right-0.5 top-0 min-w-[40px] min-h-[44px] flex items-center justify-center"
                  style={{ color: colors.muted }}
                  aria-label="Clear filter"
                >
                  <X className="w-3 h-3" />
                </button>
              )}
            </div>
            {onOpenCountdowns && !q && (
              <button
                type="button"
                onClick={onOpenCountdowns}
                className="w-full min-h-[44px] flex items-center gap-2 px-3 py-1.5 text-xs font-bold border transition"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.border,
                  color: colors.tealDark,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                <CalendarClock className="w-3.5 h-3.5 flex-shrink-0" style={{ color: colors.teal }} />
                <span className="truncate">Exam Countdowns</span>
              </button>
            )}
          </div>
        )}

        {(['exam', 'study', 'focus'] as const).map((grp) => {
          const groupItems = visibleItems.filter((item) => item.group === grp);
          if (groupItems.length === 0) return null;
          const isOpen = !railExpanded || Boolean(q) || openGroups[grp];
          return (
            <div key={grp} className="space-y-1">
              {railExpanded && (
                <button
                  type="button"
                  onClick={() => setOpenGroups((prev) => ({ ...prev, [grp]: !prev[grp] }))}
                  className="w-full min-h-[36px] flex items-center justify-between px-2.5 py-1 text-[0.625rem] font-black uppercase tracking-wider"
                  style={{ color: colors.muted }}
                >
                  <span>{NAV_GROUP_LABELS[grp]}</span>
                  {isOpen ? <ChevronUp className="w-3 h-3" /> : <ChevronDown className="w-3 h-3" />}
                </button>
              )}
              {isOpen &&
                groupItems.map((item) => {
                  const isActive = activeTab === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => onNavigateTab(item.id)}
                      title={item.label}
                      className={`w-full min-h-[44px] flex items-center text-xs font-bold transition ${
                        railExpanded
                          ? 'justify-between px-3 py-2 gap-2'
                          : 'justify-center px-2 py-2 relative'
                      }`}
                      style={
                        isActive
                          ? {
                              backgroundColor: colors.primaryButtonBg,
                              color: colors.primaryButtonText,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                              transitionDuration: `${tokens.motionMs(160)}ms`,
                            }
                          : {
                              color: colors.inkMuted,
                              backgroundColor: 'transparent',
                              borderRadius: `${tokens.controlRadiusPx}px`,
                              transitionDuration: `${tokens.motionMs(160)}ms`,
                            }
                      }
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        {item.icon}
                        {railExpanded && <span className="truncate">{item.label}</span>}
                      </div>
                      {railExpanded && item.badge && (
                        <span
                          className="text-[0.625rem] px-1.5 py-0.5 font-bold flex-shrink-0"
                          style={
                            isActive
                              ? {
                                  backgroundColor: 'rgba(255,255,255,0.22)',
                                  color: colors.primaryButtonText,
                                  borderRadius: `${tokens.pillRadiusPx}px`,
                                }
                              : {
                                  backgroundColor: colors.surfaceVariant,
                                  color: colors.ink,
                                  borderRadius: `${tokens.pillRadiusPx}px`,
                                }
                          }
                        >
                          {item.badge}
                        </span>
                      )}
                    </button>
                  );
                })}
            </div>
          );
        })}
      </div>
    </aside>
  );
};

interface MobileBottomNavProps {
  activeTab: ActiveTab;
  examMode?: ExamMode;
  mobileMenuOpen: boolean;
  onNavigateTab: (tab: ActiveTab) => void;
  onToggleMobileMenu: () => void;
}

export const MobileBottomNav: React.FC<MobileBottomNavProps> = ({
  activeTab,
  examMode = 'STANDARD',
  mobileMenuOpen,
  onNavigateTab,
  onToggleMobileMenu,
}) => {
  const { colors, tokens, appearance, adaptiveMetrics } = useTheme();
  const navPref = appearance.navigationLayout;

  if (navPref === 'NAVIGATION_RAIL') return null;

  const coreTabs = resolveCoreBottomNavTabs(examMode);
  const iconForTab = (label: CoreBottomNavTabSpec['label']) => {
    switch (label) {
      case 'Sets':
        return <Folder className="w-[18px] h-[18px]" />;
      case 'Review':
        return <Eye className="w-[18px] h-[18px]" />;
      case 'Test':
        return <CheckCircle2 className="w-[18px] h-[18px]" />;
      case 'Library':
        return <FileImage className="w-[18px] h-[18px]" />;
    }
  };
  const isCoreTabActive = coreTabs.some((t) => t.id === activeTab);
  const moreActive = mobileMenuOpen || !isCoreTabActive;
  const collapseRailOnTablet = navPref === 'AUTO' && adaptiveMetrics.shouldCollapseRail;

  return (
    <nav
      data-testid="mobile-bottom-nav"
      className={`${
        navPref === 'BOTTOM_BAR' || collapseRailOnTablet ? 'grid' : 'lg:hidden grid'
      } fixed bottom-0 inset-x-0 z-40 border-t grid-cols-5 backdrop-blur-md`}
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        paddingBottom: 'env(safe-area-inset-bottom, 0px)',
      }}
      aria-label="Primary navigation"
    >
      {coreTabs.map((item) => {
        const active = !mobileMenuOpen && activeTab === item.id;
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => onNavigateTab(item.id)}
            data-testid={`bottom-nav-${item.label.toLowerCase()}`}
            className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[10.5px] leading-none whitespace-nowrap transition es-landscape-bottom-nav-btn"
            style={{
              color: active ? colors.tealDark : colors.muted,
              fontWeight: active ? 700 : 500,
              transitionDuration: `${tokens.motionMs(160)}ms`,
            }}
          >
            <span
              className="w-10 h-6 flex items-center justify-center rounded-full transition-colors"
              style={{
                backgroundColor: active ? colors.tealLight : 'transparent',
              }}
            >
              {iconForTab(item.label)}
            </span>
            <span>{item.label}</span>
          </button>
        );
      })}
      <button
        type="button"
        onClick={onToggleMobileMenu}
        data-testid="bottom-nav-more"
        className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[10.5px] leading-none whitespace-nowrap transition es-landscape-bottom-nav-btn"
        style={{
          color: moreActive ? colors.tealDark : colors.muted,
          fontWeight: moreActive ? 700 : 500,
          transitionDuration: `${tokens.motionMs(160)}ms`,
        }}
      >
        <span
          className="w-10 h-6 flex items-center justify-center rounded-full transition-colors"
          style={{
            backgroundColor: moreActive ? colors.tealLight : 'transparent',
          }}
        >
          <Menu className="w-[18px] h-[18px]" />
        </span>
        <span>More</span>
      </button>
    </nav>
  );
};
