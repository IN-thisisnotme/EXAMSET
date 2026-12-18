import React, { Suspense, useCallback, useEffect, useLayoutEffect, useMemo, useState } from 'react';
import {
  Archive,
  Bell,
  BookMarked,
  Brain,
  CalendarCheck,
  CheckCircle2,
  Eye,
  FileImage,
  FileText,
  Folder,
  Globe,
  Mic,
  Printer,
  Share2,
  Sparkles,
} from 'lucide-react';
import { ThemeProvider, useTheme } from './theme/ThemeProvider';
import { resolveIsPdfReaderShellActive, resolvePdfReaderCssVars } from './theme/pdfReaderTheme';
import { ExamStore } from './data/examStore';
// [DEPRECATED 2026-12-14] Reason: McqParser was unused in App.tsx and unnecessarily inflated the initial entry chunk. Restore if: direct parsing logic is added to App.tsx.
// import { McqParser } from './utils/mcqParser';
// [DEPRECATED 2026-11-28] Reason: Web starts with a clean empty workspace matching Android without auto-seeding starter notes or vocab decks. Restore if: Starter seed packs are ever explicitly re-enabled.
// import { STARTER_STUDY_NOTES, STARTER_VOCAB_DECKS } from './data/phase4Seeds';
import { type ActiveTab, resolveIsGlobalWebChromeHidden } from './types/navigation';
import { useWorkspaceNavigation } from './hooks/useWorkspaceNavigation';
import { useWorkspacePersistence } from './hooks/useWorkspacePersistence';
import {
  AppTopHeader,
  DesktopNavigationRail,
  MobileBottomNav,
  type NavItemConfig,
} from './components/AppNavigationChrome';
import { AppModalsHost } from './components/AppModalsHost';
import { createRetryableLazy, LazyRetryEpochContext } from './components/LazyChunkErrorBoundary';

export type { ActiveTab } from './types/navigation';
// [DEPRECATED 2026-12-14] Reason: Re-exporting DEFAULT_PAPER from App.tsx pulled sample paper data into the entry chunk; consumers import directly from ./data/defaultPaper. Restore if: an external caller expects DEFAULT_PAPER from App.
// export { DEFAULT_PAPER } from './data/defaultPaper';

const CreatorTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/CreatorTab');
  } catch (err) {
    throw err;
  }
});
const MasterViewTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/MasterViewTab');
  } catch (err) {
    throw err;
  }
});
const PrintGeneratorTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/PrintGeneratorTab');
  } catch (err) {
    throw err;
  }
});
const StudentPortalTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/StudentPortalTab');
  } catch (err) {
    throw err;
  }
});
const FolderManagerTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/FolderManagerTab');
  } catch (err) {
    throw err;
  }
});
const KnowledgeStudioTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/KnowledgeStudioTab');
  } catch (err) {
    throw err;
  }
});
const NotebookDictationTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/NotebookDictationTab');
  } catch (err) {
    throw err;
  }
});
const VocabularyHubTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/VocabularyHubTab');
  } catch (err) {
    throw err;
  }
});
const PromptGeneratorTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/PromptGeneratorTab');
  } catch (err) {
    throw err;
  }
});
const ShareSystemTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/ShareSystemTab');
  } catch (err) {
    throw err;
  }
});
const StudyPlannerTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/StudyPlannerTab');
  } catch (err) {
    throw err;
  }
});
const BrainLabTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/BrainLabTab');
  } catch (err) {
    throw err;
  }
});
const BackupVaultTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/BackupVaultTab');
  } catch (err) {
    throw err;
  }
});
const PdfStudioTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/PdfStudioTab');
  } catch (err) {
    throw err;
  }
});
const UpscWorkspaceTab = createRetryableLazy(async () => {
  try {
    return await import('./components/tabs/upsc/UpscWorkspaceTab');
  } catch (err) {
    throw err;
  }
});

const TabMountNotifier: React.FC<{
  tab: ActiveTab;
  onMounted: (tab: ActiveTab) => void;
}> = ({ tab, onMounted }) => {
  useLayoutEffect(() => {
    onMounted(tab);
  }, [tab, onMounted]);
  return null;
};

interface WorkspaceErrorBoundaryProps {
  resetKey: string;
  onRecoverToVault: () => void;
  children: React.ReactNode;
}

interface WorkspaceErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
  retryEpoch: number;
}

class WorkspaceErrorBoundary extends React.Component<
  WorkspaceErrorBoundaryProps,
  WorkspaceErrorBoundaryState
> {
  constructor(props: WorkspaceErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false, errorMessage: '', retryEpoch: 0 };
  }

  static getDerivedStateFromError(error: Error): Partial<WorkspaceErrorBoundaryState> {
    return {
      hasError: true,
      errorMessage: error?.message || 'Unexpected workspace rendering error',
    };
  }

  componentDidUpdate(prevProps: WorkspaceErrorBoundaryProps) {
    if (prevProps.resetKey !== this.props.resetKey && this.state.hasError) {
      this.setState((prev) => ({
        hasError: false,
        errorMessage: '',
        retryEpoch: prev.retryEpoch + 1,
      }));
    }
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="p-6 rounded-xl border border-red-300 bg-red-50/70 text-slate-900 space-y-3">
          <div className="text-sm font-black text-red-700">
            Workspace Module Recovery
          </div>
          <p className="text-xs text-slate-700 break-words">
            {this.state.errorMessage}
          </p>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() =>
                this.setState((prev) => ({
                  hasError: false,
                  errorMessage: '',
                  retryEpoch: prev.retryEpoch + 1,
                }))
              }
              className="min-h-[44px] px-4 py-2 rounded-lg bg-slate-900 text-white text-xs font-bold"
            >
              Retry View
            </button>
            <button
              type="button"
              onClick={() => {
                this.setState((prev) => ({
                  hasError: false,
                  errorMessage: '',
                  retryEpoch: prev.retryEpoch + 1,
                }));
                this.props.onRecoverToVault();
              }}
              className="min-h-[44px] px-4 py-2 rounded-lg border border-slate-300 bg-white text-slate-900 text-xs font-bold"
            >
              Open Backup Vault
            </button>
          </div>
        </div>
      );
    }
    return (
      <LazyRetryEpochContext.Provider value={this.state.retryEpoch}>
        {this.props.children}
      </LazyRetryEpochContext.Provider>
    );
  }
}

const ExamSetWorkspace: React.FC = () => {
  const { colors, tokens, appearance } = useTheme();
  const [notification, setNotification] = useState<string | null>(null);
  const [activePdfReaderDocId, setActivePdfReaderDocId] = useState<string | null>(null);
  const [isActiveTestShell, setIsActiveTestShell] = useState<boolean>(false);

  const showToast = useCallback((message: string) => {
    setNotification(message);
    setTimeout(() => {
      setNotification((cur) => (cur === message ? null : cur));
    }, 3200);
  }, []);

  const nav = useWorkspaceNavigation();

  const isPdfReaderShellActive = resolveIsPdfReaderShellActive(nav.activeTab, activePdfReaderDocId);
  const { isFullScreenTestActive, isChromeHidden } = resolveIsGlobalWebChromeHidden(
    isPdfReaderShellActive,
    nav.activeTab,
    isActiveTestShell
  );

  useEffect(() => {
    if (nav.activeTab !== 'pdf_studio' && activePdfReaderDocId !== null) {
      setActivePdfReaderDocId(null);
    }
    if (nav.activeTab !== 'student_portal' && isActiveTestShell) {
      setIsActiveTestShell(false);
    }
  }, [nav.activeTab, activePdfReaderDocId, isActiveTestShell]);

  const onCreatedPaperClose = useCallback(() => {
    nav.setShowCreateModal(false);
    nav.setCreateInitialText('');
  }, [nav.setShowCreateModal, nav.setCreateInitialText]);

  const onBatchImportedClose = useCallback(() => {
    nav.setShowBatchImportModal(false);
  }, [nav.setShowBatchImportModal]);

  const onSavedStudyNoteClose = useCallback(() => {
    nav.setShowStudyNoteModal(false);
    nav.setEditingStudyNote(null);
    nav.setStudyNotePrefill(null);
  }, [nav.setShowStudyNoteModal, nav.setEditingStudyNote, nav.setStudyNotePrefill]);

  const onOpenHeadwordInboxModal = useCallback(() => {
    nav.setShowHeadwordInboxModal(true);
  }, [nav.setShowHeadwordInboxModal]);

  const wp = useWorkspacePersistence({
    showToast,
    navigateTab: nav.navigateTab,
    onCreatedPaperClose,
    onBatchImportedClose,
    onSavedStudyNoteClose,
    onOpenKnowledgeNote: nav.openKnowledgeNote,
    onOpenHeadwordInboxModal,
    onUpdateAuditedVocabDeckModal: nav.setAuditVocabDeck,
  });

  const navItems: NavItemConfig[] = useMemo(() => {
    const base: NavItemConfig[] = [
      { id: 'creator', label: 'Exam Workbench', shortLabel: 'Workbench', icon: <FileText className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'master', label: 'Master View', shortLabel: 'Master', icon: <Eye className="w-4 h-4 flex-shrink-0" />, badge: wp.currentPaper ? `${wp.currentPaper.questions.length}` : undefined, group: 'exam' },
      { id: 'print', label: 'Print & OMR Studio', shortLabel: 'Print/OMR', icon: <Printer className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'student_portal', label: 'Student Test Portal', shortLabel: 'Test', icon: <CheckCircle2 className="w-4 h-4 flex-shrink-0" />, group: 'exam' },
      { id: 'folders', label: 'Library & Folders', shortLabel: 'Library', icon: <Folder className="w-4 h-4 flex-shrink-0" />, badge: wp.papers.length > 0 ? `${wp.papers.length}` : undefined, group: 'exam' },
      { id: 'knowledge_studio', label: 'Knowledge Studio', shortLabel: 'Knowledge', icon: <BookMarked className="w-4 h-4 flex-shrink-0" />, badge: wp.studyNotes.length > 0 ? `${wp.studyNotes.length}` : undefined, group: 'study' },
      { id: 'pdf_studio', label: 'PDF & Image Studio', shortLabel: 'PDF Studio', icon: <FileImage className="w-4 h-4 flex-shrink-0" />, badge: wp.studyDocuments.length > 0 ? `${wp.studyDocuments.length}` : undefined, group: 'study' },
      { id: 'dictation', label: 'Dictation Lab', shortLabel: 'Dictation', icon: <Mic className="w-4 h-4 flex-shrink-0" />, group: 'study' },
      { id: 'vocabulary_hub', label: 'Vocabulary Hub', shortLabel: 'Vocab', icon: <Globe className="w-4 h-4 flex-shrink-0" />, badge: wp.totalVocabWords > 0 ? `${wp.totalVocabWords}` : undefined, group: 'study' },
      { id: 'prompt_generator', label: 'AI Prompt Studio', shortLabel: 'Prompts', icon: <Sparkles className="w-4 h-4 flex-shrink-0" />, group: 'study' },
      { id: 'study_planner', label: 'Study Planner', shortLabel: 'Planner', icon: <CalendarCheck className="w-4 h-4 flex-shrink-0" />, badge: wp.openTodoCount > 0 ? `${wp.openTodoCount}` : undefined, group: 'focus' },
      { id: 'brain_lab', label: 'Brain & Calm Lab', shortLabel: 'Brain Lab', icon: <Brain className="w-4 h-4 flex-shrink-0" />, group: 'focus' },
      { id: 'backup_vault', label: 'Backup Vault', shortLabel: 'Vault', icon: <Archive className="w-4 h-4 flex-shrink-0" />, badge: wp.vaultSnapshots.length > 0 ? `${wp.vaultSnapshots.length}` : undefined, group: 'focus' },
      { id: 'share', label: 'Share & Export', shortLabel: 'Share', icon: <Share2 className="w-4 h-4 flex-shrink-0" />, group: 'focus' },
    ];
    if (wp.examMode === 'UPSC_CSE') {
      base.unshift({
        id: 'upsc_workspace',
        label: 'UPSC CSE Studio',
        shortLabel: 'UPSC',
        icon: <Sparkles className="w-4 h-4 flex-shrink-0" />,
        badge: `${wp.upscProfileState.targetYear}`,
        group: 'exam',
      });
    }
    return base;
  }, [
    wp.examMode,
    wp.upscProfileState.targetYear,
    wp.currentPaper,
    wp.papers.length,
    wp.studyNotes.length,
    wp.studyDocuments.length,
    wp.totalVocabWords,
    wp.openTodoCount,
    wp.vaultSnapshots.length,
  ]);

  // [DEPRECATED 2026-12-09] Reason: Stage 4A hides global Web navigation header/rail/bottom bar/footer and removes constrained card framing while PdfStudioTab renders an active document; Chunk 4B-2a extends isChromeHidden full-bleed lock to Active Exam Test Screen. Restore if: full-bleed independent shell is ever disabled.
  return (
    <div
      data-pdf-reader-shell={isPdfReaderShellActive ? 'true' : undefined}
      data-fullscreen-test-shell={isFullScreenTestActive ? 'true' : undefined}
      className={
        isChromeHidden
          ? 'h-[100dvh] w-full flex flex-col font-sans overflow-hidden'
          : 'min-h-[100dvh] flex flex-col font-sans transition-colors duration-200 overflow-x-hidden'
      }
      style={
        isPdfReaderShellActive
          ? resolvePdfReaderCssVars()
          : { backgroundColor: colors.bg, color: colors.ink }
      }
    >
      {notification && (
        <div
          className={`fixed z-50 flex items-center gap-2 px-4 py-2.5 rounded-xl shadow-2xl border max-w-md ${
            isChromeHidden
              ? 'top-[calc(env(safe-area-inset-top,0px)+0.75rem)] right-3 sm:right-5 left-3 sm:left-auto'
              : 'bottom-20 lg:bottom-5 right-3 sm:right-5 left-3 sm:left-auto'
          }`}
          style={{
            backgroundColor: isPdfReaderShellActive ? '#1B1F26' : colors.navyBanner,
            color: isPdfReaderShellActive ? '#F3F5F8' : colors.navyBannerText,
            borderColor: isPdfReaderShellActive ? '#F59E0B' : colors.teal,
          }}
        >
          <Bell className="w-4 h-4 flex-shrink-0" style={{ color: isPdfReaderShellActive ? '#FBBF24' : '#6EE7B7' }} />
          <span className="text-sm font-semibold truncate">{notification}</span>
        </div>
      )}

      {!isChromeHidden && (
        <AppTopHeader
          currentPaper={wp.currentPaper}
          activeTab={nav.activeTab}
          navItems={navItems}
          canGoBackInApp={nav.canGoBackInApp}
          railExpanded={nav.railExpanded}
          mobileMenuOpen={nav.mobileMenuOpen}
          examMode={wp.examMode}
          upscTargetYear={wp.upscProfileState.targetYear}
          onToggleExamMode={() => {
            const nextMode = wp.examMode === 'UPSC_CSE' ? 'STANDARD' : 'UPSC_CSE';
            wp.handleChangeExamMode(nextMode);
            if (nextMode === 'UPSC_CSE') {
              nav.navigateTab('upsc_workspace');
            } else if (nav.activeTab === 'upsc_workspace') {
              nav.navigateTab('folders');
            }
          }}
          onBackStep={() => nav.handleBackStep(true)}
          onToggleRailExpanded={() => nav.setRailExpanded((v) => !v)}
          onNavigateTab={nav.navigateTab}
          onOpenSearchModal={() => nav.setShowSearchModal(true)}
          onOpenAppGuide={() => nav.setShowAppGuideModal(true)}
          onOpenThemeModal={() => {
            nav.setThemeModalInitialTab('THEMES');
            nav.setShowThemeModal(true);
          }}
          onOpenFontModal={() => {
            nav.setThemeModalInitialTab('STYLE');
            nav.setShowThemeModal(true);
          }}
          onOpenCountdowns={() => nav.setShowCountdownsModal(true)}
          onToggleMobileMenu={() => nav.setMobileMenuOpen((o) => !o)}
        />
      )}

      <div
        className={
          isChromeHidden
            ? 'flex-1 min-h-0 w-full flex overflow-hidden'
            : `flex-1 max-w-[1600px] w-full mx-auto flex gap-4 lg:gap-5 px-2.5 sm:px-5 lg:px-6 pt-3 sm:pt-5 ${
                appearance.navigationLayout === 'BOTTOM_BAR'
                  ? 'pb-24'
                  : appearance.navigationLayout === 'NAVIGATION_RAIL'
                  ? 'pb-6'
                  : 'pb-24 lg:pb-6'
              }`
        }
      >
        {!isChromeHidden && (
          <DesktopNavigationRail
            activeTab={nav.activeTab}
            navItems={navItems}
            railExpanded={nav.railExpanded}
            onToggleRailExpanded={() => nav.setRailExpanded((v) => !v)}
            onNavigateTab={nav.navigateTab}
            onOpenCountdowns={() => nav.setShowCountdownsModal(true)}
          />
        )}

        <main
          className={
            isChromeHidden
              ? 'flex-1 min-w-0 min-h-0 flex flex-col overflow-hidden'
              : 'flex-1 min-w-0 es-main-container'
          }
        >
          <section
            className={
              isChromeHidden
                ? 'flex-1 min-h-0 min-w-0 flex flex-col overflow-hidden'
                : 'min-h-[calc(100dvh-10rem)] transition-colors min-w-0'
            }
            style={
              isPdfReaderShellActive
                ? { backgroundColor: '#14161A', color: '#F3F5F8' }
                : isFullScreenTestActive
                ? { backgroundColor: colors.bg, color: colors.ink }
                : {
                    backgroundColor:
                      tokens.cardStyle === 'TONAL' ? colors.surfaceVariant : colors.surface,
                    borderColor: colors.border,
                    borderStyle: 'solid',
                    borderWidth: `${tokens.cardBorderWidthPx}px`,
                    borderRadius: `${tokens.cardRadiusPx}px`,
                    padding: 'var(--es-card-pad-y) var(--es-card-pad-x)',
                    boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
                  }
            }
          >
            <WorkspaceErrorBoundary
              resetKey={`${nav.activeTab}:${wp.currentPaper?.metadata.id || 'none'}`}
              onRecoverToVault={() => nav.navigateTab('backup_vault')}
            >
              <div
                key={nav.activeTab}
                className={
                  isChromeHidden
                    ? 'flex-1 min-h-0 flex flex-col es-stage-fade-in'
                    : 'es-stage-fade-in'
                }
              >
              <Suspense
                fallback={
                  <div className="py-12 text-center text-xs font-semibold" style={{ color: colors.muted }}>
                    Loading workspace module...
                  </div>
                }
              >
                {nav.activeTab === 'upsc_workspace' && (
                  <UpscWorkspaceTab
                    papers={wp.papers}
                    currentPaper={wp.currentPaper}
                    attempts={wp.attempts}
                    studyNotes={wp.studyNotes}
                    studyDocuments={wp.studyDocuments}
                    upscProfileState={wp.upscProfileState}
                    onToggleBookmark={wp.handleToggleUpscBookmark}
                    onToggleMistakeResolved={wp.handleToggleUpscMistakeResolved}
                    onSelectPaper={wp.handleSelectPaper}
                    onLaunchCustomTest={wp.handleLaunchUpscCustomPaper}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId('default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onNavigateTab={nav.navigateTab}
                    onOpenKnowledgeNote={nav.openKnowledgeNote}
                    onOpenStudyDocument={nav.openStudyDocument}
                    onOpenAppearanceSettings={() => {
                      nav.setThemeModalInitialTab('THEMES');
                      nav.setShowThemeModal(true);
                    }}
                    registerBackHandler={nav.registerTabBackHandler}
                  />
                )}

                {nav.activeTab === 'creator' && (
                  <CreatorTab
                    currentPaper={wp.currentPaper}
                    onSavePaper={wp.handleSavePaper}
                    onNavigateToMaster={() => nav.navigateTab('master')}
                    onNavigateToStudentPortal={() => nav.navigateTab('student_portal')}
                    onNavigateToPrint={() => nav.navigateTab('print')}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId(wp.currentPaper?.metadata.folderId || 'default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onNavigateToVault={() => nav.navigateTab('backup_vault')}
                    onOpenEditMetadata={() => wp.currentPaper && nav.setEditingMetadataPaper(wp.currentPaper)}
                    onOpenAuditModal={() => wp.currentPaper && nav.setShowAuditModal(true)}
                  />
                )}

                {nav.activeTab === 'master' && (
                  <MasterViewTab
                    currentPaper={wp.currentPaper}
                    onUpdatePaper={wp.handleSavePaper}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId('default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onNavigateToVault={() => nav.navigateTab('backup_vault')}
                    onOpenEditMetadata={() => wp.currentPaper && nav.setEditingMetadataPaper(wp.currentPaper)}
                    onOpenAuditModal={() => wp.currentPaper && nav.setShowAuditModal(true)}
                    registerBackHandler={nav.registerTabBackHandler}
                  />
                )}

                {nav.activeTab === 'print' && (
                  <PrintGeneratorTab
                    currentPaper={wp.currentPaper}
                    allPapers={wp.papers}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId('default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onNavigateToVault={() => nav.navigateTab('backup_vault')}
                  />
                )}

                {nav.activeTab === 'student_portal' && (
                  <StudentPortalTab
                    currentPaper={wp.currentPaper}
                    allPapers={wp.papers}
                    attempts={wp.attempts}
                    examMode={wp.examMode}
                    upscProfileState={wp.upscProfileState}
                    onToggleUpscBookmark={wp.handleToggleUpscBookmark}
                    onToggleUpscMistakeResolved={wp.handleToggleUpscMistakeResolved}
                    onRecordSecondThoughts={wp.handleRecordUpscSecondThoughts}
                    pendingPortalLaunch={wp.pendingPortalLaunch}
                    onConsumePendingPortalLaunch={wp.consumePendingPortalLaunch}
                    onSaveAttempt={wp.handleSaveAttempt}
                    onDeleteAttempt={wp.handleDeleteAttempt}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId('default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onNavigateToVault={() => nav.navigateTab('backup_vault')}
                    registerBackHandler={nav.registerTabBackHandler}
                    onActiveTestChange={setIsActiveTestShell}
                  />
                )}

                {nav.activeTab === 'folders' && (
                  <FolderManagerTab
                    currentPaper={wp.currentPaper}
                    papers={wp.papers}
                    folders={wp.folders}
                    countdowns={wp.countdowns}
                    onSelectPaper={wp.handleSelectPaper}
                    onNavigateToMaster={() => nav.navigateTab('master')}
                    onNavigateToStudentPortal={() => nav.navigateTab('student_portal')}
                    onOpenCreateModal={(folderId) => {
                      nav.setCreateDefaultFolderId(folderId || 'default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                    onOpenBatchImportModal={() => nav.setShowBatchImportModal(true)}
                    onOpenEditMetadata={(paper) => nav.setEditingMetadataPaper(paper)}
                    onOpenCountdownsModal={() => nav.setShowCountdownsModal(true)}
                    onCreateFolder={wp.handleCreateFolder}
                    onDeleteFolder={wp.handleDeleteFolder}
                    onMovePapersToFolder={wp.handleMovePapersToFolder}
                    onDeletePapers={wp.handleDeletePapers}
                    onTogglePaperCompleted={wp.handleTogglePaperCompleted}
                    studyNotes={wp.studyNotes}
                    attempts={wp.attempts}
                    dailyAnalytics={wp.dailyAnalytics}
                    pomodoroConfig={wp.pomodoroConfig}
                    totalVocabWords={wp.totalVocabWords}
                    dashboardPrefs={wp.dashboardPrefs}
                    onSaveDashboardPrefs={wp.handleSaveDashboardPrefs}
                    onResetDashboardPrefs={wp.handleResetDashboardPrefs}
                    onNavigateTab={nav.navigateTab}
                    onOpenKnowledgeNote={nav.openKnowledgeNote}
                    registerBackHandler={nav.registerTabBackHandler}
                    examMode={wp.examMode}
                    upscTargetYear={wp.upscProfileState.targetYear}
                    onOpenUpscStudio={() => nav.navigateTab('upsc_workspace')}
                  />
                )}

                {nav.activeTab === 'knowledge_studio' && (
                  <KnowledgeStudioTab
                    notes={wp.studyNotes}
                    papers={wp.papers}
                    attempts={wp.attempts}
                    folders={wp.folders}
                    registeredCoursesMap={wp.knowledgeCourses}
                    initialSelectedNoteId={nav.requestedStudyNoteId}
                    onClearInitialSelectedNoteId={() => nav.setRequestedStudyNoteId(null)}
                    onSaveCoursesMap={wp.handleSaveKnowledgeCourses}
                    onSaveNote={wp.handleSaveStudyNote}
                    onSaveNotesBatch={wp.handleSaveStudyNotesBatch}
                    onDeleteNote={wp.handleDeleteStudyNote}
                    onOpenEditor={(note, prefill) => {
                      nav.setEditingStudyNote(note || null);
                      nav.setStudyNotePrefill(prefill || null);
                      nav.setShowStudyNoteModal(true);
                    }}
                    onSendNoteToDictation={(noteId) => {
                      nav.setDictationTargetNoteId(noteId);
                      nav.navigateTab('dictation');
                    }}
                    onNotify={showToast}
                    registerBackHandler={nav.registerTabBackHandler}
                    onOpenThemeModal={() => {
                      nav.setThemeModalInitialTab('STYLE');
                      nav.setShowThemeModal(true);
                    }}
                    onOpenFontModal={() => {
                      nav.setThemeModalInitialTab('STYLE');
                      nav.setShowThemeModal(true);
                    }}
                  />
                )}

                {nav.activeTab === 'pdf_studio' && (
                  <PdfStudioTab
                    documents={wp.studyDocuments}
                    requestedDocId={nav.requestedStudyDocId}
                    currentPaper={wp.currentPaper}
                    onClearRequestedDocId={() => nav.setRequestedStudyDocId(null)}
                    onRefreshDocuments={wp.refreshStudyDocuments}
                    onNotify={showToast}
                    registerBackHandler={nav.registerTabBackHandler}
                    onActiveDocumentChange={setActivePdfReaderDocId}
                  />
                )}

                {nav.activeTab === 'dictation' && (
                  <NotebookDictationTab
                    studyNotes={wp.studyNotes}
                    initialNoteId={nav.dictationTargetNoteId}
                    dictationConfig={wp.dictationConfig}
                    onSaveConfig={wp.handleSaveDictationConfig}
                  />
                )}

                {nav.activeTab === 'vocabulary_hub' && (
                  <VocabularyHubTab
                    decks={wp.vocabDecks}
                    srsByDeck={wp.vocabSrs}
                    vocabFolders={wp.vocabFolders}
                    vocabEntryFolderLinks={wp.vocabEntryFolderLinks}
                    categorizationExclusions={wp.vocabCategorizationExclusions}
                    approvedRecheckEntryIds={wp.approvedCategorizationRecheckIds}
                    englishVariant={wp.englishVariant}
                    vocabMeaningModes={wp.vocabMeaningModes}
                    headwordInbox={wp.headwordInbox}
                    wotdStates={wp.wotdStates}
                    recentVocabLookups={wp.recentVocabLookups}
                    onChangeEnglishVariant={wp.handleChangeEnglishVariant}
                    onChangeVocabMeaningMode={wp.handleChangeVocabMeaningMode}
                    onUpdateDecks={wp.vocabActions.handleUpdateVocabDecks}
                    onUpdateSrs={wp.vocabActions.handleUpdateVocabSrs}
                    onUpsertFolderPath={wp.vocabActions.handleUpsertVocabFolderPath}
                    onRenameFolder={wp.vocabActions.handleRenameVocabFolder}
                    onDeleteFolder={wp.vocabActions.handleDeleteVocabFolder}
                    onUnlinkEntryFromFolder={wp.vocabActions.handleUnlinkEntryFromVocabFolder}
                    onAssignEntryToFolder={wp.vocabActions.handleAssignEntryToFolder}
                    onUnlockCategorizationRecheck={wp.vocabActions.handleUnlockCategorizationRecheck}
                    onConsumeCategorizationRecheck={wp.vocabActions.handleConsumeCategorizationRecheck}
                    onApplyCategorizationPlan={wp.vocabActions.handleApplyVocabCategorizationPlan}
                    onConsolidateSmallSubfolders={wp.vocabActions.handleConsolidateSmallVocabSubfolders}
                    onRemoveEntryTag={wp.vocabActions.handleRemoveVocabEntryTag}
                    onRemoveCategorizationExclusion={wp.vocabActions.handleRemoveCategorizationExclusion}
                    onClearLanguageCategorizationExclusions={wp.vocabActions.handleClearLanguageCategorizationExclusions}
                    onSaveWotdStates={wp.handleSaveWotdStates}
                    onSaveRecentVocabLookups={wp.handleSaveRecentVocabLookups}
                    onOpenImportModal={(lang) => {
                      nav.setVocabImportDefaultLang(lang || 'English');
                      nav.setShowVocabImportModal(true);
                    }}
                    onOpenHeadwordInbox={() => nav.setShowHeadwordInboxModal(true)}
                    onOpenAuditModal={(deck) => nav.setAuditVocabDeck(deck)}
                    registerBackHandler={nav.registerTabBackHandler}
                  />
                )}

                {nav.activeTab === 'prompt_generator' && (
                  <PromptGeneratorTab
                    presets={wp.promptPresets}
                    onSavePresets={wp.handleSavePromptPresets}
                    vocabDecks={wp.vocabDecks}
                    folders={wp.folders}
                    defaultEnglishVariant={wp.englishVariant}
                    onNavigateToCreator={() => nav.navigateTab('creator')}
                    onNavigateToKnowledge={() => nav.navigateTab('knowledge_studio')}
                    onSendToCreator={(promptText) => {
                      nav.setCreateDefaultFolderId(wp.currentPaper?.metadata.folderId || 'default');
                      nav.setCreateInitialText(promptText);
                      nav.setShowCreateModal(true);
                    }}
                    onCreateStudyNoteFromPrompt={(collectionType, subject, topic) => {
                      nav.setEditingStudyNote(null);
                      nav.setStudyNotePrefill({ collectionType, subject, topic });
                      nav.navigateTab('knowledge_studio');
                      nav.setShowStudyNoteModal(true);
                    }}
                    onOpenVocabImport={() => {
                      nav.navigateTab('vocabulary_hub');
                      nav.setShowVocabImportModal(true);
                    }}
                    onOpenHeadwordInbox={() => {
                      nav.navigateTab('vocabulary_hub');
                      nav.setShowHeadwordInboxModal(true);
                    }}
                  />
                )}

                {nav.activeTab === 'study_planner' && (
                  <StudyPlannerTab
                    papers={wp.papers}
                    studyNotes={wp.studyNotes}
                    vocabDecks={wp.vocabDecks}
                    vocabSrs={wp.vocabSrs}
                    headwordInbox={wp.headwordInbox}
                    activeSessions={ExamStore.getAllActiveSessions()}
                    countdowns={wp.countdowns}
                    todos={wp.studyTodos}
                    pomodoroConfig={wp.pomodoroConfig}
                    dailyAnalytics={wp.dailyAnalytics}
                    onSaveTodos={wp.handleSaveTodos}
                    onSavePomodoroConfig={wp.handleSavePomodoroConfig}
                    onRecordFocusSeconds={wp.handleRecordStudySeconds}
                    onOpenCountdownsModal={() => nav.setShowCountdownsModal(true)}
                    onJumpToSuggestion={wp.handleJumpToSuggestion}
                    onJumpToTodoLink={wp.handleJumpToTodoLink}
                    onNotify={showToast}
                  />
                )}

                {nav.activeTab === 'brain_lab' && (
                  <BrainLabTab
                    stats={wp.brainLabStats}
                    settings={wp.brainLabSettings}
                    onSaveStats={wp.handleSaveBrainLabStats}
                    onSaveSettings={wp.handleSaveBrainLabSettings}
                    onRecordStudySeconds={wp.handleRecordStudySeconds}
                    onNotify={showToast}
                  />
                )}

                {nav.activeTab === 'backup_vault' && (
                  <BackupVaultTab
                    workspaceState={wp.workspaceBackupState}
                    snapshots={wp.vaultSnapshots}
                    autoBackupSchedule={wp.autoBackupSchedule}
                    lastAutoBackupAt={wp.lastAutoBackupAt}
                    onChangeAutoBackupSchedule={wp.handleChangeAutoBackupSchedule}
                    onCreateSnapshot={wp.handleCreateSnapshot}
                    onDeleteSnapshot={wp.handleDeleteSnapshot}
                    onExecuteRestore={wp.handleExecuteRestore}
                    onImportPromptPresets={wp.handleSavePromptPresets}
                    onNotify={showToast}
                  />
                )}

                {nav.activeTab === 'share' && (
                  <ShareSystemTab
                    currentPaper={wp.currentPaper}
                    allPapers={wp.papers}
                    onImportPaper={(paper) => {
                      wp.handleSavePaper(paper);
                      nav.navigateTab('master');
                    }}
                    onImportPapers={wp.handleBatchImport}
                    onOpenBatchImport={() => nav.setShowBatchImportModal(true)}
                    onOpenCreateModal={() => {
                      nav.setCreateDefaultFolderId('default');
                      nav.setCreateInitialText('');
                      nav.setShowCreateModal(true);
                    }}
                  />
                )}
                <TabMountNotifier tab={nav.activeTab} onMounted={nav.markTabLoaded} />
              </Suspense>
              </div>
            </WorkspaceErrorBoundary>
          </section>
        </main>
      </div>

      {!isChromeHidden && (
        <MobileBottomNav
          activeTab={nav.activeTab}
          examMode={wp.examMode}
          mobileMenuOpen={nav.mobileMenuOpen}
          onNavigateTab={nav.navigateTab}
          onToggleMobileMenu={() => nav.setMobileMenuOpen((o) => !o)}
        />
      )}

      {!isChromeHidden &&
        !tokens.distractionFreeReading &&
        appearance.navigationLayout !== 'BOTTOM_BAR' && (
          <footer
            className="hidden md:block border-t py-3 px-4 text-center text-xs"
            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.muted }}
          >
            ExamSet Suite • A4 OMR • SM-2 &amp; Dictation • Vocabulary Hub • Study Planner &amp; Focus • Brain Lab • Cloud &amp; Disk Backup Vault
          </footer>
        )}

      <AppModalsHost
        papers={wp.papers}
        currentPaper={wp.currentPaper}
        folders={wp.folders}
        countdowns={wp.countdowns}
        defaultCountdownLeadMinutes={wp.defaultCountdownLeadMinutes}
        activeCountdownAlert={wp.activeCountdownAlert}
        studyNotes={wp.studyNotes}
        studyDocuments={wp.studyDocuments}
        knowledgeCourses={wp.knowledgeCourses}
        vocabDecks={wp.vocabDecks}
        englishVariant={wp.englishVariant}
        headwordInbox={wp.headwordInbox}
        dismissedHeadwords={wp.dismissedHeadwords}
        showThemeModal={nav.showThemeModal}
        themeModalInitialTab={nav.themeModalInitialTab}
        examMode={wp.examMode}
        upscProfileState={wp.upscProfileState}
        onSaveWorkspaceModeSettings={wp.handleSaveWorkspaceModeSettings}
        onCloseThemeModal={() => nav.setShowThemeModal(false)}
        showCreateModal={nav.showCreateModal}
        createDefaultFolderId={nav.createDefaultFolderId}
        createInitialText={nav.createInitialText}
        onCreatePaper={wp.handleCreatePaper}
        onCloseCreateModal={() => {
          nav.setShowCreateModal(false);
          nav.setCreateInitialText('');
        }}
        showBatchImportModal={nav.showBatchImportModal}
        onImportBatch={wp.handleBatchImport}
        onCloseBatchImportModal={() => nav.setShowBatchImportModal(false)}
        editingMetadataPaper={nav.editingMetadataPaper}
        onSaveMetadata={(updated) => {
          wp.handleSavePaper(updated);
          nav.setEditingMetadataPaper(null);
        }}
        onCloseEditMetadata={() => nav.setEditingMetadataPaper(null)}
        showAuditModal={nav.showAuditModal}
        onUpdateAuditedPaper={(updated) => wp.handleSavePaper(updated)}
        onCloseAuditModal={() => nav.setShowAuditModal(false)}
        showCountdownsModal={nav.showCountdownsModal}
        onSaveDefaultLeadMinutes={wp.handleSaveDefaultCountdownLeadMinutes}
        onSaveCountdowns={wp.handleSaveCountdowns}
        onCloseCountdownsModal={() => nav.setShowCountdownsModal(false)}
        onSnoozeCountdownAlert={wp.handleSnoozeCountdownAlert}
        onDismissCountdownAlert={wp.dismissCountdownAlert}
        showStudyNoteModal={nav.showStudyNoteModal}
        editingStudyNote={nav.editingStudyNote}
        studyNotePrefill={nav.studyNotePrefill}
        onSaveStudyNote={wp.handleSaveStudyNote}
        onRegisterStudyNoteCloseRequest={nav.registerStudyNoteCloseRequest}
        onCloseStudyNoteModal={() => {
          nav.setShowStudyNoteModal(false);
          nav.setEditingStudyNote(null);
          nav.setStudyNotePrefill(null);
        }}
        showVocabImportModal={nav.showVocabImportModal}
        vocabImportDefaultLang={nav.vocabImportDefaultLang}
        onCompleteVocabImport={(updatedDecks, msg) => {
          wp.vocabActions.handleUpdateVocabDecks(updatedDecks);
          nav.setShowVocabImportModal(false);
          showToast(msg);
        }}
        onCloseVocabImportModal={() => nav.setShowVocabImportModal(false)}
        auditVocabDeck={nav.auditVocabDeck}
        onUpdateAuditedVocabDeck={wp.handleUpdateAuditedVocabDeck}
        onCloseVocabAuditModal={() => nav.setAuditVocabDeck(null)}
        showHeadwordInboxModal={nav.showHeadwordInboxModal}
        onSaveHeadwordInbox={wp.handleSaveHeadwordInbox}
        onDismissHeadwordKey={wp.handleDismissHeadwordKey}
        onCloseHeadwordInboxModal={() => nav.setShowHeadwordInboxModal(false)}
        showAppGuideModal={nav.showAppGuideModal}
        onCloseAppGuideModal={() => nav.setShowAppGuideModal(false)}
        onNavigateDestination={nav.handleGuideNavigate}
        showSearchModal={nav.showSearchModal}
        onCloseSearchModal={() => nav.setShowSearchModal(false)}
        onSelectPaperFromSearch={(paper) => {
          wp.handleSelectPaper(paper);
          nav.navigateTab('master');
        }}
        onOpenStudyDocFromSearch={(docId) => nav.openStudyDocument(docId)}
        onOpenStudyNoteFromSearch={(noteId) => nav.openKnowledgeNote(noteId)}
      />
    </div>
  );
};

export const App: React.FC = () => (
  <ThemeProvider>
    <ExamSetWorkspace />
  </ThemeProvider>
);

export default App;
