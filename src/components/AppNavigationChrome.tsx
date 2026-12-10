import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  BookMarked,
  BookOpen,
  CalendarClock,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Eye,
  Folder,
  Globe,
  HelpCircle,
  Menu,
  MoreHorizontal,
  Palette,
  Search,
  Type,
  X,
} from 'lucide-react';
import { QuestionPaper } from '../types/exam';
import { ActiveTab } from '../types/navigation';
import { type ExamMode } from '../types/upsc';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';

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
  currentPaper: QuestionPaper | null;
  activeTab: ActiveTab;
  navItems: NavItemConfig[];
  canGoBackInApp: boolean;
  railExpanded: boolean;
  mobileMenuOpen: boolean;
  examMode?: ExamMode;
  upscTargetYear?: number;
  onToggleExamMode?: () => void;
  onBackStep: () => void;
  onToggleRailExpanded: () => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenAppGuide: () => void;
  onOpenThemeModal: () => void;
  onOpenFontModal: () => void;
  onOpenCountdowns: () => void;
  onToggleMobileMenu: () => void;
}

export const AppTopHeader: React.FC<AppTopHeaderProps> = ({
  currentPaper,
  activeTab,
  navItems,
  canGoBackInApp,
  railExpanded,
  mobileMenuOpen,
  examMode = 'STANDARD',
  upscTargetYear = 2026,
  onToggleExamMode,
  onBackStep,
  onToggleRailExpanded,
  onNavigateTab,
  onOpenAppGuide,
  onOpenThemeModal,
  onOpenFontModal,
  onOpenCountdowns,
  onToggleMobileMenu,
}) => {
  const { colors, isDark, tokens, appearance, adaptiveMetrics } = useTheme();
  const navPref = appearance.navigationLayout;
  const effectiveRailMode =
    navPref === 'NAVIGATION_RAIL' ||
    (navPref === 'AUTO' && !adaptiveMetrics.shouldCollapseRail);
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

  return (
    <header
      data-sticky-header="app"
      className="sticky top-0 z-40 border-b backdrop-blur-md pt-[env(safe-area-inset-top,0px)]"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
      }}
    >
      <div className="max-w-[1600px] mx-auto px-3 sm:px-5 lg:px-6">
        <div className="flex items-center justify-between min-h-[3.5rem] py-1.5 gap-2 sm:gap-3 es-landscape-app-header-row">
          {/* Brand + Active Set Summary */}
          <div className="flex items-center gap-2 sm:gap-3 min-w-0 flex-1">
            {canGoBackInApp && (
              <button
                type="button"
                onClick={onBackStep}
                className="min-h-[44px] px-2.5 py-1.5 flex items-center gap-1 border text-xs font-bold transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
                title="Step Back (or press browser Back / Esc)"
                aria-label="Go back to previous view"
              >
                <ArrowLeft className="w-4 h-4" />
                <span className="hidden sm:inline">Back</span>
              </button>
            )}
            {navPref !== 'BOTTOM_BAR' && effectiveRailMode && (
              <button
                type="button"
                onClick={onToggleRailExpanded}
                className={`${navPref === 'NAVIGATION_RAIL' ? 'flex' : 'hidden lg:flex'} min-w-[44px] min-h-[44px] items-center justify-center border transition flex-shrink-0`}
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
                title={railExpanded ? 'Collapse Sidebar Rail' : 'Expand Sidebar Rail'}
                aria-label="Toggle workspace navigation rail"
              >
                {railExpanded ? (
                  <ChevronLeft className="w-4 h-4" />
                ) : (
                  <ChevronRight className="w-4 h-4" />
                )}
              </button>
            )}
            <div
              className="w-9 h-9 flex items-center justify-center font-black shadow-sm flex-shrink-0"
              style={{
                backgroundColor: colors.navyBanner,
                color: colors.navyBannerText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <BookOpen className="w-5 h-5" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2 min-w-0">
                <h1
                  className="text-base sm:text-lg font-black tracking-tight flex-shrink-0"
                  style={{ color: colors.inkBold }}
                >
                  ExamSet
                </h1>
                {!tokens.distractionFreeReading && (
                  <span
                    className="hidden sm:inline-block text-[0.625rem] px-2.5 py-0.5 font-bold border truncate"
                    style={{
                      backgroundColor: colors.tealLight,
                      color: colors.tealDark,
                      borderColor: colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    Set {currentPaper ? currentPaper.metadata.setNumber || '01' : '--'} • A4 OMR • SM-2
                  </span>
                )}
              </div>
              <p
                className="es-scroll-x text-[0.6875rem] font-medium"
                style={{ color: colors.muted }}
                title={
                  currentPaper
                    ? `${currentPaper.metadata.title} (${currentPaper.questions.length} Qs)`
                    : 'Clean workspace — Create or Import a Question Set or Restore Vault'
                }
              >
                {currentPaper ? (
                  <>
                    {currentPaper.metadata.title}{' '}
                    <span className="tabular-nums opacity-85">
                      ({currentPaper.questions.length} Qs)
                    </span>
                  </>
                ) : examMode === 'UPSC_CSE' ? (
                  `UPSC CSE Prelims ${upscTargetYear} • GS I (+2, −2/3) & CSAT II (+2.5, −5/6)`
                ) : (
                  'Clean Workspace • Ready to Create, Import, or Restore'
                )}
              </p>
            </div>
          </div>

          {/* Theme / Typography / Countdowns / App Guide Controls + Mobile Toggle */}
          <div className="flex items-center gap-1.5 flex-shrink-0">
            {onToggleExamMode && (
              <button
                type="button"
                onClick={onToggleExamMode}
                className="min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 border text-xs font-extrabold transition"
                style={{
                  backgroundColor: examMode === 'UPSC_CSE' ? colors.teal : colors.surfaceVariant,
                  borderColor: examMode === 'UPSC_CSE' ? colors.teal : colors.border,
                  color: examMode === 'UPSC_CSE' ? colors.onAccentText : colors.inkBold,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
                title="Switch Workspace Mode (Standard ExamSet ⇄ UPSC CSE Mode)"
                aria-label="Toggle Standard and UPSC CSE Mode"
              >
                <span>{examMode === 'UPSC_CSE' ? 'UPSC' : 'Std'}</span>
              </button>
            )}
            <button
              type="button"
              onClick={onOpenCountdowns}
              className="hidden sm:flex min-h-[44px] items-center gap-1.5 px-2.5 py-1.5 border text-xs font-bold transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              title="Exam Countdowns & Targets"
            >
              <CalendarClock className="w-4 h-4 flex-shrink-0" style={{ color: colors.amber }} />
              <span className="hidden lg:inline">Countdowns</span>
            </button>

            <button
              type="button"
              onClick={onOpenAppGuide}
              className="min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 border text-xs font-bold transition"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.border,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              title="App Guide & Feature Finder"
            >
              <HelpCircle className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
              <span className="hidden sm:inline">Guide</span>
            </button>

            <button
              type="button"
              onClick={onOpenThemeModal}
              className="min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 border text-xs font-bold transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              title="Appearance Studio & Themes"
            >
              <Palette className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
              <span className="hidden md:inline">{isDark ? 'Dark' : 'Light'}</span>
            </button>

            <button
              type="button"
              onClick={onOpenFontModal}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center border transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(160)}ms`,
              }}
              title="Appearance Studio — Typography & Layout"
              aria-label="Appearance Studio — Typography & Layout"
            >
              <Type className="w-4 h-4" style={{ color: colors.teal }} />
            </button>

            {/* [DEPRECATED 2026-12-03] Reason: navPref === 'BOTTOM_BAR' fallback was unreachable when !effectiveRailMode was false, triggering TS2367. Restore if: effectiveRailMode definition changes. */}
            {/* {(navPref !== 'NAVIGATION_RAIL' && (!effectiveRailMode || navPref === 'BOTTOM_BAR')) && ( */}
            {!effectiveRailMode && (
              <button
                type="button"
                onClick={onToggleMobileMenu}
                className="flex min-w-[44px] min-h-[44px] items-center justify-center border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
                aria-label="Toggle Full Navigation"
              >
                {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
              </button>
            )}
          </div>
        </div>

        {/* Tablet / Split-Window Horizontal Scrollable Navigation Strip */}
        {navPref === 'AUTO' && adaptiveMetrics.shouldCollapseRail && !adaptiveMetrics.isMiniWindow && (
          <nav
            className="hidden md:flex es-scroll-row min-w-0 max-w-full gap-1 pb-2 pt-1 border-t"
            style={{ borderColor: colors.borderLight }}
          >
            {navItems.map((item, idx) => {
              const isActive = activeTab === item.id;
              const prevGroup = idx > 0 ? navItems[idx - 1].group : item.group;
              return (
                <React.Fragment key={item.id}>
                  {idx > 0 && item.group !== prevGroup && (
                    <span
                      className="h-5 w-px mx-1 flex-shrink-0"
                      style={{ backgroundColor: colors.border }}
                    />
                  )}
                  <button
                    type="button"
                    onClick={() => onNavigateTab(item.id)}
                    className="min-h-[44px] flex items-center gap-1.5 px-2.5 py-1.5 text-xs font-bold whitespace-nowrap transition flex-shrink-0"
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
                    {item.icon}
                    <span>{item.shortLabel}</span>
                    {item.badge && (
                      <span
                        className="ml-0.5 text-[0.625rem] px-1.5 py-0.2 font-bold"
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
                </React.Fragment>
              );
            })}
          </nav>
        )}
      </div>

      {/* Mobile / Compact Full Workspace Drawer Menu with Filter, Pinned Shortcuts & Collapsible Groups */}
      {mobileMenuOpen && navPref !== 'NAVIGATION_RAIL' && (
        <div
          className={`${navPref === 'BOTTOM_BAR' || adaptiveMetrics.shouldCollapseRail ? 'block' : 'lg:hidden'} border-t px-3 pt-3 pb-8 space-y-2.5 shadow-xl max-h-[75dvh] overflow-y-auto overscroll-contain`}
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            scrollbarWidth: 'thin',
          }}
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

          {/* Quick UPSC Mode Toggle inside Drawer */}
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
                  {examMode === 'UPSC_CSE' ? `UPSC CSE Mode (Prelims ${upscTargetYear})` : 'Standard ExamSet Mode'}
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

          {/* Pinned Shortcuts */}
          {!normalizedMenuQuery && (
            <div
              className={`grid gap-1.5 ${
                adaptiveMetrics.isMiniWindow || adaptiveMetrics.isHighTextScale
                  ? 'grid-cols-1'
                  : 'grid-cols-3'
              }`}
            >
              <button
                type="button"
                onClick={() => {
                  onToggleMobileMenu();
                  onOpenCountdowns();
                }}
                className="min-h-[44px] flex items-center justify-center gap-1.5 px-2 py-2 text-xs font-bold border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                <CalendarClock className="w-3.5 h-3.5" style={{ color: colors.amber }} />
                <span>Countdowns</span>
              </button>
              <button
                type="button"
                onClick={() => onNavigateTab('knowledge_studio')}
                className="min-h-[44px] flex items-center justify-center gap-1.5 px-2 py-2 text-xs font-bold border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                <BookMarked className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                <span>Knowledge</span>
              </button>
              <button
                type="button"
                onClick={() => onNavigateTab('vocabulary_hub')}
                className="min-h-[44px] flex items-center justify-center gap-1.5 px-2 py-2 text-xs font-bold border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                <Globe className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
                <span>Vocab</span>
              </button>
            </div>
          )}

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
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5">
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
      )}
    </header>
  );
};

interface DesktopNavigationRailProps {
  activeTab: ActiveTab;
  navItems: NavItemConfig[];
  railExpanded: boolean;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenCountdowns?: () => void;
}

export const DesktopNavigationRail: React.FC<DesktopNavigationRailProps> = ({
  activeTab,
  navItems,
  railExpanded,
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
      } flex-col flex-shrink-0 p-2.5 self-start sticky top-[4.5rem] max-h-[calc(100dvh-5.5rem)] overflow-y-auto overscroll-contain transition-all ${
        railExpanded ? 'w-56 xl:w-60' : 'w-[62px] sm:w-[72px]'
      }`}
      style={{
        ...resolveCardSurfaceCss(colors, tokens),
        transitionDuration: `${tokens.motionMs(200)}ms`,
        scrollbarWidth: 'thin',
      }}
    >
      <div className="space-y-2.5">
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
  const { colors, tokens, appearance } = useTheme();
  const navPref = appearance.navigationLayout;

  if (navPref === 'NAVIGATION_RAIL') return null;

  return (
    <nav
      className={`${
        navPref === 'BOTTOM_BAR' ? 'grid' : 'md:hidden grid'
      } fixed bottom-0 inset-x-0 z-40 border-t grid-cols-5 backdrop-blur-md`}
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.border,
        paddingBottom: 'env(safe-area-inset-bottom, 0px)',
      }}
      aria-label="Mobile quick navigation"
    >
      {[
        examMode === 'UPSC_CSE'
          ? { id: 'upsc_workspace' as const, label: 'UPSC', icon: <Folder className="w-4 h-4" /> }
          : { id: 'folders' as const, label: 'Library', icon: <Folder className="w-4 h-4" /> },
        { id: 'master' as const, label: 'Master', icon: <Eye className="w-4 h-4" /> },
        {
          id: 'student_portal' as const,
          label: 'Test',
          icon: <CheckCircle2 className="w-4 h-4" />,
        },
        {
          id: 'knowledge_studio' as const,
          label: 'Study',
          icon: <BookMarked className="w-4 h-4" />,
        },
      ].map((item) => {
        const active = activeTab === item.id;
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => onNavigateTab(item.id)}
            className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[0.625rem] font-bold transition es-landscape-bottom-nav-btn"
            style={{
              color: active ? colors.tealDark : colors.muted,
              backgroundColor: active ? colors.tealLight : 'transparent',
              transitionDuration: `${tokens.motionMs(160)}ms`,
            }}
          >
            {item.icon}
            <span>{item.label}</span>
          </button>
        );
      })}
      <button
        type="button"
        onClick={onToggleMobileMenu}
        className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[0.625rem] font-bold transition es-landscape-bottom-nav-btn"
        style={{
          color: mobileMenuOpen ? colors.tealDark : colors.muted,
          backgroundColor: mobileMenuOpen ? colors.tealLight : 'transparent',
          transitionDuration: `${tokens.motionMs(160)}ms`,
        }}
      >
        <MoreHorizontal className="w-4 h-4" />
        <span>More</span>
      </button>
    </nav>
  );
};
