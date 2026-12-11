import { useCallback, useEffect, useRef, useState } from 'react';
import { QuestionPaper } from '../types/exam';
import { ActiveTab } from '../types/navigation';
import { KnowledgeCollectionType, StudyNoteRecord, VocabularyDeck } from '../types/phase4';
import { GuideDestination } from '../types/phase5';
import { useRouteScrollMemory } from './useRouteScrollMemory';
import {
  markRouteBack,
  markRouteForward,
  markRouteTabRestore,
} from '../utils/routeScrollMemory';
import {
  DEFAULT_APP_TITLE,
  isOAuthOrRestrictedUrl,
  pushOrReplaceVocabHash,
} from '../components/tabs/vocab/VocabularyHubTypes';

export const SIMPLE_SCROLL_TABS = new Set<ActiveTab>([
  'upsc_workspace',
  'creator',
  'print',
  'dictation',
  'prompt_generator',
  'study_planner',
  'brain_lab',
  'backup_vault',
  'share',
]);

export interface StudyNotePrefill {
  collectionType?: KnowledgeCollectionType;
  course?: string;
  subject?: string;
  topic?: string;
}

function startsWithVocabHash(): boolean {
  if (typeof window === 'undefined' || isOAuthOrRestrictedUrl()) return false;
  return (window.location.hash || '').startsWith('#/vocab');
}

export function useWorkspaceNavigation() {
  const [activeTab, setActiveTab] = useState<ActiveTab>(() =>
    startsWithVocabHash() ? 'vocabulary_hub' : 'creator'
  );
  const [tabHistory, setTabHistory] = useState<ActiveTab[]>([]);
  const [tabHasSubBack, setTabHasSubBack] = useState<boolean>(false);
  const tabBackHandlerRef = useRef<(() => boolean) | null>(null);
  const studyNoteRequestCloseRef = useRef<(() => void) | null>(null);
  const hasPushedTrapRef = useRef<boolean>(false);

  const [mobileMenuOpen, setMobileMenuOpen] = useState<boolean>(false);
  const [railExpanded, setRailExpanded] = useState<boolean>(true);

  const [requestedStudyNoteId, setRequestedStudyNoteId] = useState<string | null>(null);
  const [requestedStudyDocId, setRequestedStudyDocId] = useState<string | null>(null);
  const [dictationTargetNoteId, setDictationTargetNoteId] = useState<string | null>(null);

  // Modal States
  const [showThemeModal, setShowThemeModal] = useState<boolean>(false);
  const [themeModalInitialTab, setThemeModalInitialTab] = useState<'THEMES' | 'STYLE'>('THEMES');
  // [DEPRECATED 2026-12-03] Reason: Unified font scaling into ThemePaletteModal(initialTab='STYLE'). Restore if: standalone FontScaleModal is re-enabled.
  // const [showFontModal, setShowFontModal] = useState<boolean>(false);
  const [showCreateModal, setShowCreateModal] = useState<boolean>(false);
  const [createDefaultFolderId, setCreateDefaultFolderId] = useState<string>('default');
  const [createInitialText, setCreateInitialText] = useState<string>('');
  const [showBatchImportModal, setShowBatchImportModal] = useState<boolean>(false);
  const [editingMetadataPaper, setEditingMetadataPaper] = useState<QuestionPaper | null>(null);
  const [showAuditModal, setShowAuditModal] = useState<boolean>(false);
  const [showCountdownsModal, setShowCountdownsModal] = useState<boolean>(false);

  // Phase 4 Modal States
  const [showStudyNoteModal, setShowStudyNoteModal] = useState<boolean>(false);
  const [editingStudyNote, setEditingStudyNote] = useState<StudyNoteRecord | null>(null);
  const [studyNotePrefill, setStudyNotePrefill] = useState<StudyNotePrefill | null>(null);

  const [showAppGuideModal, setShowAppGuideModal] = useState<boolean>(false);
  const [showVocabImportModal, setShowVocabImportModal] = useState<boolean>(false);
  const [vocabImportDefaultLang, setVocabImportDefaultLang] = useState<string>('English');
  const [auditVocabDeck, setAuditVocabDeck] = useState<VocabularyDeck | null>(null);
  const [showHeadwordInboxModal, setShowHeadwordInboxModal] = useState<boolean>(false);
  const [showSearchModal, setShowSearchModal] = useState<boolean>(false);

  const registerTabBackHandler = useCallback((handler: (() => boolean) | null) => {
    tabBackHandlerRef.current = handler;
    setTabHasSubBack(Boolean(handler));
  }, []);

  const registerStudyNoteCloseRequest = useCallback((fn: (() => void) | null) => {
    studyNoteRequestCloseRef.current = fn;
  }, []);

  const [loadedTabs, setLoadedTabs] = useState<Set<ActiveTab>>(
    () => new Set([startsWithVocabHash() ? 'vocabulary_hub' : 'creator'])
  );
  const markTabLoaded = useCallback((tab: ActiveTab) => {
    setLoadedTabs((prev) => {
      if (prev.has(tab)) return prev;
      const next = new Set(prev);
      next.add(tab);
      return next;
    });
  }, []);

  useRouteScrollMemory({
    routeKey: `tab:${activeTab}`,
    enabled: SIMPLE_SCROLL_TABS.has(activeTab),
    contentReady: !SIMPLE_SCROLL_TABS.has(activeTab) || loadedTabs.has(activeTab),
  });

  const navigateTab = useCallback((nextTab: ActiveTab, pushHistory: boolean = true) => {
    setMobileMenuOpen(false);
    setActiveTab((prev) => {
      if (prev === nextTab) return prev;
      if (pushHistory) {
        setTabHistory((hist) => [...hist.slice(-19), prev]);
      }
      if (typeof window !== 'undefined' && !isOAuthOrRestrictedUrl()) {
        if (nextTab === 'vocabulary_hub' && !window.location.hash.startsWith('#/vocab')) {
          pushOrReplaceVocabHash('#/vocab', false);
        } else if (prev === 'vocabulary_hub' && nextTab !== 'vocabulary_hub') {
          if (window.location.hash.startsWith('#/vocab')) {
            try {
              window.history.pushState(
                { examsetTab: nextTab },
                '',
                window.location.pathname + window.location.search
              );
            } catch {
              // Ignore restricted history API contexts
            }
          }
          document.title = DEFAULT_APP_TITLE;
        }
      }
      if (SIMPLE_SCROLL_TABS.has(nextTab)) {
        markRouteTabRestore(`tab:${nextTab}`);
      }
      return nextTab;
    });
  }, []);

  const openKnowledgeNote = useCallback(
    (noteId: string) => {
      markRouteForward(`knowledge:NOTE:${noteId}:READER`);
      setRequestedStudyNoteId(noteId);
      navigateTab('knowledge_studio');
    },
    [navigateTab]
  );

  const openStudyDocument = useCallback(
    (docId: string) => {
      setRequestedStudyDocId(docId);
      navigateTab('pdf_studio');
    },
    [navigateTab]
  );

  const handleGuideNavigate = useCallback(
    (dest: GuideDestination) => {
      switch (dest) {
        case 'CREATOR':
          navigateTab('creator');
          break;
        case 'MASTER_VIEW':
          navigateTab('master');
          break;
        case 'PRINT_OMR':
          navigateTab('print');
          break;
        case 'STUDENT_TEST':
          navigateTab('student_portal');
          break;
        case 'FOLDERS':
          navigateTab('folders');
          break;
        case 'KNOWLEDGE_STUDIO':
          navigateTab('knowledge_studio');
          break;
        case 'PDF_STUDIO':
          navigateTab('pdf_studio');
          break;
        case 'DICTATION_LAB':
          navigateTab('dictation');
          break;
        case 'VOCABULARY_HUB':
          navigateTab('vocabulary_hub');
          break;
        case 'HEADWORD_INBOX':
          navigateTab('vocabulary_hub');
          setShowHeadwordInboxModal(true);
          break;
        case 'AI_PROMPT_STUDIO':
          navigateTab('prompt_generator');
          break;
        case 'STUDY_PLANNER':
          navigateTab('study_planner');
          break;
        case 'BRAIN_LAB':
          navigateTab('brain_lab');
          break;
        case 'BACKUP_VAULT':
          navigateTab('backup_vault');
          break;
        case 'COUNTDOWNS':
          setShowCountdownsModal(true);
          break;
      }
    },
    [navigateTab]
  );

  const hasOpenGlobalModal = Boolean(
    showSearchModal ||
      showAppGuideModal ||
      showHeadwordInboxModal ||
      auditVocabDeck ||
      showVocabImportModal ||
      showStudyNoteModal ||
      showCountdownsModal ||
      showAuditModal ||
      editingMetadataPaper ||
      showBatchImportModal ||
      showCreateModal ||
      showThemeModal ||
      mobileMenuOpen
  );

  const canGoBackInApp = hasOpenGlobalModal || tabHasSubBack || tabHistory.length > 0;

  const closeTopGlobalModal = useCallback((): boolean => {
    if (showSearchModal) {
      setShowSearchModal(false);
      return true;
    }
    if (showAppGuideModal) {
      setShowAppGuideModal(false);
      return true;
    }
    if (showHeadwordInboxModal) {
      setShowHeadwordInboxModal(false);
      return true;
    }
    if (auditVocabDeck) {
      setAuditVocabDeck(null);
      return true;
    }
    if (showVocabImportModal) {
      setShowVocabImportModal(false);
      return true;
    }
    if (showStudyNoteModal) {
      if (studyNoteRequestCloseRef.current) {
        studyNoteRequestCloseRef.current();
      } else {
        setShowStudyNoteModal(false);
        setEditingStudyNote(null);
        setStudyNotePrefill(null);
      }
      return true;
    }
    if (showCountdownsModal) {
      setShowCountdownsModal(false);
      return true;
    }
    if (showAuditModal) {
      setShowAuditModal(false);
      return true;
    }
    if (editingMetadataPaper) {
      setEditingMetadataPaper(null);
      return true;
    }
    if (showBatchImportModal) {
      setShowBatchImportModal(false);
      return true;
    }
    if (showCreateModal) {
      setShowCreateModal(false);
      setCreateInitialText('');
      return true;
    }
    if (showThemeModal) {
      setShowThemeModal(false);
      return true;
    }
    if (mobileMenuOpen) {
      setMobileMenuOpen(false);
      return true;
    }
    return false;
  }, [
    showSearchModal,
    showAppGuideModal,
    showHeadwordInboxModal,
    auditVocabDeck,
    showVocabImportModal,
    showStudyNoteModal,
    showCountdownsModal,
    showAuditModal,
    editingMetadataPaper,
    showBatchImportModal,
    showCreateModal,
    showThemeModal,
    mobileMenuOpen,
  ]);

  const handleBackStep = useCallback(
    (allowTabPop: boolean = true): boolean => {
      if (closeTopGlobalModal()) return true;
      if (tabBackHandlerRef.current && tabBackHandlerRef.current()) {
        return true;
      }
      if (allowTabPop && tabHistory.length > 0) {
        const prevTab = tabHistory[tabHistory.length - 1];
        if (SIMPLE_SCROLL_TABS.has(prevTab)) {
          markRouteBack(`tab:${prevTab}`);
        }
        setTabHistory((hist) => hist.slice(0, -1));
        setActiveTab(prevTab);
        return true;
      }
      return false;
    },
    [closeTopGlobalModal, tabHistory]
  );

  const handleBackStepRef = useRef(handleBackStep);
  handleBackStepRef.current = handleBackStep;
  const canGoBackRef = useRef(canGoBackInApp);
  canGoBackRef.current = canGoBackInApp;
  const activeTabRef = useRef(activeTab);
  activeTabRef.current = activeTab;
  const tabHistoryRef = useRef(tabHistory);
  tabHistoryRef.current = tabHistory;
  const hasOpenGlobalModalRef = useRef(hasOpenGlobalModal);
  hasOpenGlobalModalRef.current = hasOpenGlobalModal;
  const closeTopGlobalModalRef = useRef(closeTopGlobalModal);
  closeTopGlobalModalRef.current = closeTopGlobalModal;

  useEffect(() => {
    if (typeof window === 'undefined') return;
    // Let Vocabulary Hub own real pushState hash history entries when no global modal is open
    const vocabOwnsBrowserHistory = activeTab === 'vocabulary_hub' && !hasOpenGlobalModal;
    if (!vocabOwnsBrowserHistory && canGoBackInApp && !hasPushedTrapRef.current) {
      try {
        if (!isOAuthOrRestrictedUrl()) {
          window.history.pushState({ examsetTrap: true }, '');
          hasPushedTrapRef.current = true;
        }
      } catch {
        // Ignore restricted history API contexts
      }
    }
  }, [canGoBackInApp, activeTab, hasOpenGlobalModal]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const onPopState = () => {
      hasPushedTrapRef.current = false;
      if (hasOpenGlobalModalRef.current) {
        closeTopGlobalModalRef.current();
        return;
      }
      if (startsWithVocabHash()) {
        setActiveTab('vocabulary_hub');
        return;
      }
      if (activeTabRef.current === 'vocabulary_hub') {
        if (tabHistoryRef.current.length > 0) {
          const prevTab = tabHistoryRef.current[tabHistoryRef.current.length - 1];
          if (SIMPLE_SCROLL_TABS.has(prevTab)) {
            markRouteBack(`tab:${prevTab}`);
          }
          setTabHistory((hist) => hist.slice(0, -1));
          setActiveTab(prevTab);
        } else {
          setActiveTab('creator');
        }
        document.title = DEFAULT_APP_TITLE;
        return;
      }
      if (canGoBackRef.current) {
        handleBackStepRef.current(true);
      }
    };
    const onHashChange = () => {
      if (startsWithVocabHash()) {
        setActiveTab('vocabulary_hub');
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== 'Escape' || e.defaultPrevented) return;
      if (hasOpenGlobalModal || tabBackHandlerRef.current) {
        if (handleBackStepRef.current(false)) {
          e.preventDefault();
        }
      }
    };
    window.addEventListener('popstate', onPopState);
    window.addEventListener('hashchange', onHashChange);
    window.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('popstate', onPopState);
      window.removeEventListener('hashchange', onHashChange);
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [hasOpenGlobalModal]);

  return {
    activeTab,
    canGoBackInApp,
    railExpanded,
    setRailExpanded,
    mobileMenuOpen,
    setMobileMenuOpen,
    requestedStudyNoteId,
    setRequestedStudyNoteId,
    requestedStudyDocId,
    setRequestedStudyDocId,
    dictationTargetNoteId,
    setDictationTargetNoteId,
    showThemeModal,
    setShowThemeModal,
    themeModalInitialTab,
    setThemeModalInitialTab,
    showCreateModal,
    setShowCreateModal,
    createDefaultFolderId,
    setCreateDefaultFolderId,
    createInitialText,
    setCreateInitialText,
    showBatchImportModal,
    setShowBatchImportModal,
    editingMetadataPaper,
    setEditingMetadataPaper,
    showAuditModal,
    setShowAuditModal,
    showCountdownsModal,
    setShowCountdownsModal,
    showStudyNoteModal,
    setShowStudyNoteModal,
    editingStudyNote,
    setEditingStudyNote,
    studyNotePrefill,
    setStudyNotePrefill,
    showAppGuideModal,
    setShowAppGuideModal,
    showVocabImportModal,
    setShowVocabImportModal,
    vocabImportDefaultLang,
    setVocabImportDefaultLang,
    auditVocabDeck,
    setAuditVocabDeck,
    showHeadwordInboxModal,
    setShowHeadwordInboxModal,
    showSearchModal,
    setShowSearchModal,
    registerTabBackHandler,
    registerStudyNoteCloseRequest,
    markTabLoaded,
    navigateTab,
    openKnowledgeNote,
    openStudyDocument,
    handleGuideNavigate,
    handleBackStep,
  };
}
