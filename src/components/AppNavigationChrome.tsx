import React from 'react';
import {
  ArrowLeft,
  BookMarked,
  BookOpen,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Eye,
  Folder,
  HelpCircle,
  Menu,
  MoreHorizontal,
  Palette,
  Type,
  X,
} from 'lucide-react';
import { QuestionPaper } from '../types/exam';
import { ActiveTab } from '../types/navigation';
import { useTheme } from '../theme/ThemeProvider';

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
  onBackStep: () => void;
  onToggleRailExpanded: () => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenAppGuide: () => void;
  onOpenThemeModal: () => void;
  onOpenFontModal: () => void;
  onToggleMobileMenu: () => void;
}

export const AppTopHeader: React.FC<AppTopHeaderProps> = ({
  currentPaper,
  activeTab,
  navItems,
  canGoBackInApp,
  railExpanded,
  mobileMenuOpen,
  onBackStep,
  onToggleRailExpanded,
  onNavigateTab,
  onOpenAppGuide,
  onOpenThemeModal,
  onOpenFontModal,
  onToggleMobileMenu,
}) => {
  const { colors, isDark, tokens, appearance } = useTheme();
  const navPref = appearance.navigationLayout;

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
                className="min-h-[40px] px-2.5 py-1.5 flex items-center gap-1 rounded-xl border text-xs font-bold transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  color: colors.tealDark,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
                title="Step Back (or press browser Back / Esc)"
                aria-label="Go back to previous view"
              >
                <ArrowLeft className="w-4 h-4" />
                <span className="hidden sm:inline">Back</span>
              </button>
            )}
            {navPref !== 'BOTTOM_BAR' && (
              <button
                type="button"
                onClick={onToggleRailExpanded}
                className={`${navPref === 'NAVIGATION_RAIL' ? 'flex' : 'hidden lg:flex'} min-w-[40px] min-h-[40px] items-center justify-center rounded-xl border transition flex-shrink-0`}
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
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
              className="w-9 h-9 rounded-xl flex items-center justify-center font-black shadow-sm flex-shrink-0"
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
                    className="hidden sm:inline-block text-[0.625rem] px-2.5 py-0.5 rounded-full font-bold border truncate"
                    style={{
                      backgroundColor: colors.tealLight,
                      color: colors.tealDark,
                      borderColor: colors.border,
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
                ) : (
                  'Clean Workspace • Ready to Create, Import, or Restore'
                )}
              </p>
            </div>
          </div>

          {/* Theme / Typography / App Guide Controls + Mobile Toggle */}
          <div className="flex items-center gap-1.5 flex-shrink-0">
            <button
              type="button"
              onClick={onOpenAppGuide}
              className="min-h-[40px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border text-xs font-bold transition"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.border,
                color: colors.tealDark,
              }}
              title="App Guide & Feature Finder"
            >
              <HelpCircle className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
              <span className="hidden sm:inline">Guide</span>
            </button>

            <button
              type="button"
              onClick={onOpenThemeModal}
              className="min-h-[40px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border text-xs font-bold transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
              }}
              title="Color Scheme & Light/Dark Mode"
            >
              <Palette className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
              <span className="hidden md:inline">{isDark ? 'Dark' : 'Light'}</span>
            </button>

            <button
              type="button"
              onClick={onOpenFontModal}
              className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-lg border transition"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
              }}
              title="Typography & System Scaling"
              aria-label="Typography & System Scaling"
            >
              <Type className="w-4 h-4" style={{ color: colors.teal }} />
            </button>

            {navPref !== 'NAVIGATION_RAIL' && (
              <button
                type="button"
                onClick={onToggleMobileMenu}
                className={`${navPref === 'BOTTOM_BAR' ? 'flex' : 'lg:hidden flex'} min-w-[40px] min-h-[40px] items-center justify-center rounded-lg border`}
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                }}
                aria-label="Toggle Full Navigation"
              >
                {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
              </button>
            )}
          </div>
        </div>

        {/* Tablet Portrait (md only) Horizontal Scrollable Navigation Strip */}
        {navPref === 'AUTO' && (
          <nav
            className="hidden md:flex lg:hidden es-scroll-row min-w-0 max-w-full gap-1 pb-2 pt-1 border-t"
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
                    className="min-h-[38px] flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg text-xs font-bold whitespace-nowrap transition flex-shrink-0"
                    style={
                      isActive
                        ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                        : { color: colors.inkMuted, backgroundColor: 'transparent' }
                    }
                  >
                    {item.icon}
                    <span>{item.shortLabel}</span>
                    {item.badge && (
                      <span
                        className="ml-0.5 text-[0.625rem] px-1.5 py-0.2 rounded-full font-bold"
                        style={
                          isActive
                            ? {
                                backgroundColor: 'rgba(255,255,255,0.22)',
                                color: colors.primaryButtonText,
                              }
                            : { backgroundColor: colors.surfaceVariant, color: colors.ink }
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

      {/* Mobile / Compact Full Workspace Drawer Menu */}
      {mobileMenuOpen && navPref !== 'NAVIGATION_RAIL' && (
        <div
          className={`${navPref === 'BOTTOM_BAR' ? 'block' : 'lg:hidden'} border-t px-3 py-3 space-y-2 shadow-xl max-h-[70dvh] overflow-y-auto`}
          style={{ backgroundColor: colors.surface, borderColor: colors.border }}
        >
          {(['exam', 'study', 'focus'] as const).map((grp) => (
            <div key={grp} className="space-y-1">
              <div
                className="px-2 pt-1 text-[0.625rem] font-black uppercase tracking-wider"
                style={{ color: colors.muted }}
              >
                {NAV_GROUP_LABELS[grp]}
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5">
                {navItems
                  .filter((item) => item.group === grp)
                  .map((item) => {
                    const isActive = activeTab === item.id;
                    return (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => onNavigateTab(item.id)}
                        className="w-full min-h-[44px] flex items-center justify-between px-3 py-2 rounded-xl text-xs font-bold transition"
                        style={
                          isActive
                            ? {
                                backgroundColor: colors.primaryButtonBg,
                                color: colors.primaryButtonText,
                              }
                            : { color: colors.ink, backgroundColor: colors.surfaceVariant }
                        }
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          {item.icon}
                          <span className="truncate">{item.label}</span>
                        </div>
                        {item.badge && (
                          <span className="text-[0.6875rem] px-2 py-0.5 rounded-full bg-black/15 flex-shrink-0">
                            {item.badge}
                          </span>
                        )}
                      </button>
                    );
                  })}
              </div>
            </div>
          ))}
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
}

export const DesktopNavigationRail: React.FC<DesktopNavigationRailProps> = ({
  activeTab,
  navItems,
  railExpanded,
  onNavigateTab,
}) => {
  const { colors, tokens, appearance } = useTheme();
  const navPref = appearance.navigationLayout;

  if (navPref === 'BOTTOM_BAR') return null;

  return (
    <aside
      className={`${
        navPref === 'NAVIGATION_RAIL' ? 'flex' : 'hidden lg:flex'
      } flex-col flex-shrink-0 border p-2.5 self-start sticky top-[4.5rem] max-h-[calc(100dvh-5.5rem)] overflow-y-auto transition-all duration-200 ${
        railExpanded ? 'w-56 sm:w-60' : 'w-[62px] sm:w-[72px]'
      }`}
      style={{
        backgroundColor: tokens.cardStyle === 'TONAL' ? colors.surfaceVariant : colors.surface,
        borderColor: colors.border,
        borderWidth: `${tokens.cardBorderWidthPx}px`,
        borderRadius: `${tokens.cardRadiusPx}px`,
        boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
      }}
    >
      <div className="space-y-3">
        {(['exam', 'study', 'focus'] as const).map((grp) => (
          <div key={grp} className="space-y-1">
            {railExpanded && (
              <div
                className="px-2.5 pt-1 text-[0.625rem] font-black uppercase tracking-wider"
                style={{ color: colors.muted }}
              >
                {NAV_GROUP_LABELS[grp]}
              </div>
            )}
            {navItems
              .filter((item) => item.group === grp)
              .map((item) => {
                const isActive = activeTab === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => onNavigateTab(item.id)}
                    title={item.label}
                    className={`w-full min-h-[42px] flex items-center rounded-xl text-xs font-bold transition ${
                      railExpanded
                        ? 'justify-between px-3 py-2 gap-2'
                        : 'justify-center px-2 py-2 relative'
                    }`}
                    style={
                      isActive
                        ? {
                            backgroundColor: colors.primaryButtonBg,
                            color: colors.primaryButtonText,
                          }
                        : { color: colors.inkMuted, backgroundColor: 'transparent' }
                    }
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      {item.icon}
                      {railExpanded && <span className="truncate">{item.label}</span>}
                    </div>
                    {railExpanded && item.badge && (
                      <span
                        className="text-[0.625rem] px-1.5 py-0.5 rounded-full font-bold flex-shrink-0"
                        style={
                          isActive
                            ? {
                                backgroundColor: 'rgba(255,255,255,0.22)',
                                color: colors.primaryButtonText,
                              }
                            : { backgroundColor: colors.surfaceVariant, color: colors.ink }
                        }
                      >
                        {item.badge}
                      </span>
                    )}
                  </button>
                );
              })}
          </div>
        ))}
      </div>
    </aside>
  );
};

interface MobileBottomNavProps {
  activeTab: ActiveTab;
  mobileMenuOpen: boolean;
  onNavigateTab: (tab: ActiveTab) => void;
  onToggleMobileMenu: () => void;
}

export const MobileBottomNav: React.FC<MobileBottomNavProps> = ({
  activeTab,
  mobileMenuOpen,
  onNavigateTab,
  onToggleMobileMenu,
}) => {
  const { colors, appearance } = useTheme();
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
        { id: 'folders' as const, label: 'Library', icon: <Folder className="w-4 h-4" /> },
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
            className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[0.625rem] font-bold es-landscape-bottom-nav-btn"
            style={{
              color: active ? colors.teal : colors.muted,
              backgroundColor: active ? colors.tealLight : 'transparent',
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
        className="min-h-[54px] flex flex-col items-center justify-center gap-0.5 text-[0.625rem] font-bold es-landscape-bottom-nav-btn"
        style={{
          color: mobileMenuOpen ? colors.teal : colors.muted,
          backgroundColor: mobileMenuOpen ? colors.tealLight : 'transparent',
        }}
      >
        <MoreHorizontal className="w-4 h-4" />
        <span>More</span>
      </button>
    </nav>
  );
};
