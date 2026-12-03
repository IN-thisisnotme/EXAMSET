import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  BookOpen,
  Check,
  CheckCircle2,
  Edit3,
  Eye,
  EyeOff,
  FilePlus2,
  FileWarning,
  Grid,
  Layers,
  Mic,
  MoreVertical,
  Palette,
  Plus,
  Printer,
  SlidersHorizontal,
  Star,
  Type,
} from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { AttemptRecord, FolderItem, QuestionPaper } from '../../types/exam';
import {
  DEFAULT_KNOWLEDGE_RULE,
  FlashcardSrsState,
  KNOWLEDGE_COLLECTION_META,
  KnowledgeCollectionType,
  KnowledgeCoursesMap,
  StudyNoteBlock,
  StudyNoteRecord,
} from '../../types/phase4';
import { StudyNoteParser } from '../../utils/studyNoteParser';
import { AppendKnowledgeModal } from '../AppendKnowledgeModal';
import { FlashcardDeckView } from '../FlashcardDeckView';
import {
  DEFAULT_UNCATEGORIZED_COURSE,
  KnowledgeCourseBrowser,
} from '../KnowledgeCourseBrowser';
import { KnowledgeNavigatorSheet } from '../KnowledgeNavigatorSheet';
import { LatexText } from '../LatexText';
import { MarkdownTableCard } from '../MarkdownTableCard';
import {
  HierarchyParagraph,
  RichStudyCardSections,
  SemanticCalloutBox,
} from '../RichStudyCardSections';
import { useRouteScrollMemory } from '../../hooks/useRouteScrollMemory';
import {
  captureAndSaveRouteScroll,
  markRouteBack,
  markRouteForward,
} from '../../utils/routeScrollMemory';

type ReaderMaskMode =
  | 'NONE'
  | 'HIDE_DETAIL'
  | 'HIDE_EXPLANATION'
  | 'HIDE_LEAD'
  | 'CLUE_TO_TARGET';

type ReaderUnitFilter = 'ALL' | 'UNMASTERED' | 'STARRED';

interface KnowledgeStudioTabProps {
  notes: StudyNoteRecord[];
  papers: QuestionPaper[];
  attempts: AttemptRecord[];
  folders: FolderItem[];
  registeredCoursesMap: KnowledgeCoursesMap;
  initialSelectedNoteId?: string | null;
  onClearInitialSelectedNoteId?: () => void;
  onSaveCoursesMap: (nextMap: KnowledgeCoursesMap) => void;
  onSaveNote: (note: StudyNoteRecord) => void;
  onSaveNotesBatch?: (nextNotes: StudyNoteRecord[], msg?: string) => void;
  onDeleteNote: (noteId: string) => void;
  onOpenEditor: (
    note?: StudyNoteRecord | null,
    prefill?: { course?: string; subject?: string }
  ) => void;
  onSendNoteToDictation: (noteId: string) => void;
  onNotify?: (msg: string) => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
  onOpenThemeModal?: () => void;
  onOpenFontModal?: () => void;
}

export const KnowledgeStudioTab: React.FC<KnowledgeStudioTabProps> = ({
  notes,
  papers,
  attempts,
  folders,
  registeredCoursesMap,
  initialSelectedNoteId,
  onClearInitialSelectedNoteId,
  onSaveCoursesMap,
  onSaveNote,
  onSaveNotesBatch,
  onDeleteNote,
  onOpenEditor,
  onSendNoteToDictation,
  onNotify,
  registerBackHandler,
  onOpenThemeModal,
  onOpenFontModal,
}) => {
  const { colors, tokens, isDark, scalePx } = useTheme();
  const readableAccent = isDark ? colors.inkBold : colors.tealDark;
  const readingLineHeight = tokens.distractionFreeReading ? 1.72 : 1.56;
  const [selectedNoteId, setSelectedNoteId] = useState<string | null>(null);
  const [selectedCourse, setSelectedCourse] = useState<string | null>(null);
  const [selectedSubject, setSelectedSubject] = useState<string | null>(null);
  const [viewMode, setViewMode] = useState<'READER' | 'FLASHCARDS'>('READER');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [filterType, setFilterType] = useState<KnowledgeCollectionType | 'ALL'>('ALL');
  const [maskMode, setMaskMode] = useState<ReaderMaskMode>('NONE');
  const [revealedIndices, setRevealedIndices] = useState<Record<number, boolean>>({});
  const [unitFilter, setUnitFilter] = useState<ReaderUnitFilter>('ALL');
  const [showFilterTray, setShowFilterTray] = useState<boolean>(false);
  const [showReaderOverflowMenu, setShowReaderOverflowMenu] = useState<boolean>(false);
  const [isHeaderCondensed, setIsHeaderCondensed] = useState<boolean>(false);
  const [showWeakCompiler, setShowWeakCompiler] = useState<boolean>(false);
  const [showNavigator, setShowNavigator] = useState<boolean>(false);
  const [appendTargetNote, setAppendTargetNote] = useState<StudyNoteRecord | null>(null);
  const [highlightedBlockIndex, setHighlightedBlockIndex] = useState<number | null>(null);
  const [deckActiveRecall, setDeckActiveRecall] = useState<boolean>(false);
  const readerTopRef = useRef<HTMLDivElement | null>(null);
  const indexStripRef = useRef<HTMLDivElement | null>(null);
  const readerOverflowRef = useRef<HTMLDivElement | null>(null);
  const lastScrollYRef = useRef<number>(0);
  const programmaticScrollRef = useRef<boolean>(false);
  const scrollGuardTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (initialSelectedNoteId) {
      const target = notes.find((n) => n.id === initialSelectedNoteId);
      if (target) {
        setSelectedNoteId(target.id);
        setViewMode('READER');
        setDeckActiveRecall(false);
        setSelectedCourse((target.course || '').trim() || DEFAULT_UNCATEGORIZED_COURSE);
        setSelectedSubject((target.subject || '').trim() || 'General Studies');
      }
      onClearInitialSelectedNoteId?.();
    }
  }, [initialSelectedNoteId, notes, onClearInitialSelectedNoteId]);

  const selectedNote = useMemo(
    () => notes.find((n) => n.id === selectedNoteId) || null,
    [notes, selectedNoteId]
  );

  const knowledgeRouteKey = useMemo(() => {
    if (selectedNote) return `knowledge:NOTE:${selectedNote.id}:${viewMode}`;
    if (selectedCourse && selectedSubject) return `knowledge:SUBJECT:${selectedCourse}:${selectedSubject}`;
    if (selectedCourse) return `knowledge:COURSE:${selectedCourse}`;
    return 'knowledge:COURSES';
  }, [selectedNote, viewMode, selectedCourse, selectedSubject]);

  const knowledgeFilterSignature = useMemo(() => {
    if (selectedNote) return `${unitFilter}`;
    return `${searchQuery.trim()}|${filterType}`;
  }, [selectedNote, unitFilter, searchQuery, filterType]);

  useRouteScrollMemory({
    routeKey: knowledgeRouteKey,
    filterSignature: knowledgeFilterSignature,
    onBeforeProgrammaticScroll: (targetY) => {
      programmaticScrollRef.current = true;
      lastScrollYRef.current = targetY;
      setIsHeaderCondensed(false);
      if (scrollGuardTimerRef.current !== null) {
        window.clearTimeout(scrollGuardTimerRef.current);
      }
      scrollGuardTimerRef.current = window.setTimeout(() => {
        programmaticScrollRef.current = false;
      }, 300);
    },
  });

  const handleSelectCourseRoute = (nextCourse: string | null) => {
    captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
    if (nextCourse === null) {
      markRouteBack('knowledge:COURSES');
      setSelectedSubject(null);
      setSelectedCourse(null);
    } else {
      markRouteForward(`knowledge:COURSE:${nextCourse}`);
      setSelectedCourse(nextCourse);
      setSelectedSubject(null);
    }
  };

  const handleSelectSubjectRoute = (nextSubject: string | null) => {
    captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
    if (nextSubject === null) {
      const parentKey = selectedCourse ? `knowledge:COURSE:${selectedCourse}` : 'knowledge:COURSES';
      markRouteBack(parentKey);
      setSelectedSubject(null);
    } else {
      const cKey = selectedCourse || DEFAULT_UNCATEGORIZED_COURSE;
      markRouteForward(`knowledge:SUBJECT:${cKey}:${nextSubject}`);
      setSelectedSubject(nextSubject);
    }
  };

  const handleOpenStudyNoteRoute = (note: StudyNoteRecord, mode: 'READER' | 'FLASHCARDS') => {
    captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
    markRouteForward(`knowledge:NOTE:${note.id}:${mode}`);
    setSelectedNoteId(note.id);
    setViewMode(mode);
    setDeckActiveRecall(false);
  };

  const handleBackFromNoteOrDeck = () => {
    captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
    if (viewMode === 'FLASHCARDS' && selectedNote) {
      markRouteBack(`knowledge:NOTE:${selectedNote.id}:READER`);
      setViewMode('READER');
      setDeckActiveRecall(false);
      return;
    }
    const parentKey =
      selectedCourse && selectedSubject
        ? `knowledge:SUBJECT:${selectedCourse}:${selectedSubject}`
        : selectedCourse
        ? `knowledge:COURSE:${selectedCourse}`
        : 'knowledge:COURSES';
    markRouteBack(parentKey);
    setSelectedNoteId(null);
    setRevealedIndices({});
    setHighlightedBlockIndex(null);
  };

  // Register hierarchical Back Handler with App shell
  useEffect(() => {
    if (!registerBackHandler) return;
    const hasSubBack = Boolean(
      showNavigator ||
        appendTargetNote ||
        selectedNote ||
        showWeakCompiler ||
        searchQuery.trim() ||
        selectedSubject ||
        selectedCourse
    );
    if (!hasSubBack) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (showNavigator) {
        setShowNavigator(false);
        return true;
      }
      if (appendTargetNote) {
        setAppendTargetNote(null);
        return true;
      }
      if (selectedNote) {
        handleBackFromNoteOrDeck();
        return true;
      }
      if (showWeakCompiler) {
        setShowWeakCompiler(false);
        return true;
      }
      if (searchQuery.trim()) {
        setSearchQuery('');
        return true;
      }
      if (selectedSubject) {
        handleSelectSubjectRoute(null);
        return true;
      }
      if (selectedCourse) {
        handleSelectCourseRoute(null);
        return true;
      }
      return false;
    });
    return () => registerBackHandler(null);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    registerBackHandler,
    showNavigator,
    appendTargetNote,
    selectedNote,
    viewMode,
    showWeakCompiler,
    searchQuery,
    selectedSubject,
    selectedCourse,
    knowledgeRouteKey,
    knowledgeFilterSignature,
  ]);

  const parsedBlocks = useMemo<StudyNoteBlock[]>(() => {
    if (!selectedNote) return [];
    return StudyNoteParser.parseBlocks(selectedNote.rawContent, selectedNote.formatRule);
  }, [selectedNote]);

  const studyUnits = useMemo(
    () =>
      parsedBlocks.filter(
        (b): b is Extract<StudyNoteBlock, { kind: 'one_liner' | 'multi_liner_card' }> =>
          b.kind === 'one_liner' || b.kind === 'multi_liner_card'
      ),
    [parsedBlocks]
  );

  // Sync horizontal index chip strip to keep active chip centered without page vertical jump
  useEffect(() => {
    if (highlightedBlockIndex === null || !indexStripRef.current) return;
    const chip = indexStripRef.current.querySelector<HTMLElement>(
      `[data-index-block="${highlightedBlockIndex}"]`
    );
    if (chip) {
      chip.scrollIntoView({ behavior: 'smooth', inline: 'center', block: 'nearest' });
    }
  }, [highlightedBlockIndex, viewMode, deckActiveRecall]);

  // Reader scroll -> Horizontal Index Strip live tracking (paused briefly during programmatic jumps)
  useEffect(() => {
    if (!selectedNote || viewMode !== 'READER' || typeof IntersectionObserver === 'undefined') return;
    const targets = Array.from(document.querySelectorAll<HTMLElement>('[data-study-unit="true"]'));
    if (targets.length === 0) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (programmaticScrollRef.current) return;
        const visible = entries
          .filter((e) => e.isIntersecting)
          .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top);
        const first = visible[0];
        if (!first) return;
        const rawIdx = first.target.getAttribute('data-block-index');
        if (rawIdx !== null) {
          const parsedIdx = Number(rawIdx);
          if (Number.isFinite(parsedIdx)) {
            setHighlightedBlockIndex((prev) => (prev === parsedIdx ? prev : parsedIdx));
          }
        }
      },
      {
        root: null,
        rootMargin: '-20% 0px -62% 0px',
        threshold: 0.05,
      }
    );

    for (const el of targets) observer.observe(el);
    return () => observer.disconnect();
  }, [selectedNote, viewMode, parsedBlocks.length, unitFilter]);

  useEffect(() => {
    return () => {
      if (scrollGuardTimerRef.current !== null) {
        window.clearTimeout(scrollGuardTimerRef.current);
      }
    };
  }, []);

  // Scroll-aware header condensation on Reader mode to maximize portrait/landscape reading height
  useEffect(() => {
    if (!selectedNoteId || viewMode !== 'READER') {
      setIsHeaderCondensed(false);
      return;
    }
    const onScroll = () => {
      const y = window.scrollY || 0;
      const delta = y - lastScrollYRef.current;
      if (y > 140 && delta > 8) {
        setIsHeaderCondensed(true);
      } else if (y < 80 || delta < -12) {
        setIsHeaderCondensed(false);
      }
      lastScrollYRef.current = y;
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, [selectedNoteId, viewMode]);

  // Close Reader ⋮ overflow menu on outside pointer click or Escape
  useEffect(() => {
    if (!showReaderOverflowMenu) return;
    const onPointerDown = (e: MouseEvent) => {
      if (readerOverflowRef.current && !readerOverflowRef.current.contains(e.target as Node)) {
        setShowReaderOverflowMenu(false);
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setShowReaderOverflowMenu(false);
    };
    document.addEventListener('mousedown', onPointerDown);
    window.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('mousedown', onPointerDown);
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [showReaderOverflowMenu]);

  const handleToggleBookmark = (note: StudyNoteRecord, blockIndex: number) => {
    const cur = new Set(note.bookmarkedIndices || []);
    if (cur.has(blockIndex)) cur.delete(blockIndex);
    else cur.add(blockIndex);
    onSaveNote({
      ...note,
      bookmarkedIndices: Array.from(cur),
      updatedAt: Date.now(),
    });
  };

  const handleToggleMastered = (note: StudyNoteRecord, blockIndex: number) => {
    const cur = new Set(note.masteredIndices || []);
    if (cur.has(blockIndex)) cur.delete(blockIndex);
    else cur.add(blockIndex);
    onSaveNote({
      ...note,
      masteredIndices: Array.from(cur),
      updatedAt: Date.now(),
    });
  };

  const handleUpdateSrs = (note: StudyNoteRecord, nextStates: Record<number, FlashcardSrsState>) => {
    onSaveNote({
      ...note,
      srsStates: nextStates,
      updatedAt: Date.now(),
    });
  };

  const handleCreateCourse = (courseName: string) => {
    const trimmed = courseName.trim();
    if (!trimmed) return;
    const exists = Object.keys(registeredCoursesMap).some(
      (k) => k.toLowerCase() === trimmed.toLowerCase()
    );
    if (!exists) {
      onSaveCoursesMap({ ...registeredCoursesMap, [trimmed]: [] });
      onNotify?.(`Created course "${trimmed}"`);
    }
  };

  const handleAddSubjectToCourse = (courseName: string, subjectName: string) => {
    const cTrim = courseName.trim();
    const sTrim = subjectName.trim();
    if (!cTrim || !sTrim) return;
    const existingKey =
      Object.keys(registeredCoursesMap).find((k) => k.toLowerCase() === cTrim.toLowerCase()) || cTrim;
    const curSubs = registeredCoursesMap[existingKey] || [];
    if (!curSubs.some((s) => s.toLowerCase() === sTrim.toLowerCase())) {
      onSaveCoursesMap({
        ...registeredCoursesMap,
        [existingKey]: [...curSubs, sTrim],
      });
      onNotify?.(`Added subject "${sTrim}" to "${existingKey}"`);
    }
  };

  const handleRenameCourse = (oldCourse: string, newCourse: string) => {
    const oldTrim = oldCourse.trim();
    const newTrim = newCourse.trim();
    if (!oldTrim || !newTrim || oldTrim.toLowerCase() === newTrim.toLowerCase()) return;

    const nextMap: KnowledgeCoursesMap = {};
    const movedSubjects: string[] = [];
    for (const [k, subs] of Object.entries(registeredCoursesMap)) {
      if (k.toLowerCase() === oldTrim.toLowerCase()) {
        movedSubjects.push(...subs);
      } else {
        nextMap[k] = subs;
      }
    }
    const existingTarget = nextMap[newTrim] || [];
    nextMap[newTrim] = Array.from(new Set([...existingTarget, ...movedSubjects]));
    onSaveCoursesMap(nextMap);

    const updatedNotes = notes.map((n) =>
      ((n.course || '').trim() || DEFAULT_UNCATEGORIZED_COURSE).toLowerCase() === oldTrim.toLowerCase()
        ? { ...n, course: newTrim, updatedAt: Date.now() }
        : n
    );
    if (onSaveNotesBatch) {
      onSaveNotesBatch(updatedNotes, `Renamed course "${oldTrim}" to "${newTrim}"`);
    } else {
      updatedNotes.forEach((n) => onSaveNote(n));
    }
    if (selectedCourse?.toLowerCase() === oldTrim.toLowerCase()) {
      setSelectedCourse(newTrim);
    }
  };

  const handleRenameSubject = (courseName: string, oldSubject: string, newSubject: string) => {
    const cTrim = courseName.trim();
    const oldTrim = oldSubject.trim();
    const newTrim = newSubject.trim();
    if (!oldTrim || !newTrim || oldTrim.toLowerCase() === newTrim.toLowerCase()) return;

    const nextMap: KnowledgeCoursesMap = { ...registeredCoursesMap };
    const existingCourseKey = Object.keys(nextMap).find(
      (k) => k.toLowerCase() === cTrim.toLowerCase()
    );
    if (existingCourseKey) {
      const updatedSubs = (nextMap[existingCourseKey] || []).map((s) =>
        s.toLowerCase() === oldTrim.toLowerCase() ? newTrim : s
      );
      if (!updatedSubs.some((s) => s.toLowerCase() === newTrim.toLowerCase())) {
        updatedSubs.push(newTrim);
      }
      nextMap[existingCourseKey] = Array.from(new Set(updatedSubs));
      onSaveCoursesMap(nextMap);
    }

    const updatedNotes = notes.map((n) => {
      const noteCourse = (n.course || '').trim() || DEFAULT_UNCATEGORIZED_COURSE;
      const noteSub = (n.subject || '').trim() || 'General Studies';
      return noteCourse.toLowerCase() === cTrim.toLowerCase() &&
        noteSub.toLowerCase() === oldTrim.toLowerCase()
        ? { ...n, subject: newTrim, updatedAt: Date.now() }
        : n;
    });
    if (onSaveNotesBatch) {
      onSaveNotesBatch(updatedNotes, `Renamed subject "${oldTrim}" to "${newTrim}"`);
    } else {
      updatedNotes.forEach((n) => onSaveNote(n));
    }
    if (selectedSubject?.toLowerCase() === oldTrim.toLowerCase()) {
      setSelectedSubject(newTrim);
    }
  };

  const handleAssignNoteCourseSubject = (noteId: string, courseName: string, subjectName: string) => {
    const target = notes.find((n) => n.id === noteId);
    if (!target) return;
    const cleanCourse = courseName === DEFAULT_UNCATEGORIZED_COURSE ? '' : courseName.trim();
    const cleanSubject = subjectName.trim() || 'General Studies';
    if (cleanCourse) {
      handleAddSubjectToCourse(cleanCourse, cleanSubject);
    }
    onSaveNote({
      ...target,
      course: cleanCourse,
      subject: cleanSubject,
      updatedAt: Date.now(),
    });
    onNotify?.(`Moved "${target.title}" to ${cleanCourse || DEFAULT_UNCATEGORIZED_COURSE} → ${cleanSubject}`);
  };

  const handleCompileWeakAreas = (paper: QuestionPaper) => {
    const paperAttempts = attempts.filter((a) => a.paperId === paper.metadata.id);
    const latest = paperAttempts[0];
    const submittedAnswers = latest?.submittedAnswers || {};
    const compiled = StudyNoteParser.compileWeakAreasFromPaper(paper, submittedAnswers);
    const now = Date.now();
    const newNote: StudyNoteRecord = {
      id: `note-weak-${now}-${Math.random().toString(36).slice(2, 6)}`,
      title: compiled.title,
      course: selectedCourse && selectedCourse !== DEFAULT_UNCATEGORIZED_COURSE ? selectedCourse : '',
      subject: paper.metadata.subject || 'Weak-Area Review',
      sourceAi: latest ? 'Compiled from Latest Exam Attempt' : 'Compiled from Exam Paper Questions',
      rawContent: compiled.rawContent,
      folderId: paper.metadata.folderId || 'default',
      collectionType: 'WEAK_AREA_REVIEW',
      customLabel: '',
      linkedPaperId: paper.metadata.id,
      formatRule: {
        ...DEFAULT_KNOWLEDGE_RULE,
        collectionType: 'WEAK_AREA_REVIEW',
      },
      bookmarkedIndices: [],
      masteredIndices: [],
      srsStates: {},
      createdAt: now,
      updatedAt: now,
    };
    onSaveNote(newNote);
    setShowWeakCompiler(false);
    handleOpenStudyNoteRoute(newNote, 'READER');
  };

  const handlePrintNote = (note: StudyNoteRecord) => {
    const html = StudyNoteParser.generatePrintableHtml(note);
    const popup = window.open('', '_blank', 'width=900,height=750');
    if (!popup) return;
    popup.document.open();
    popup.document.write(html);
    popup.document.close();
    popup.focus();
    setTimeout(() => popup.print(), 250);
  };

  const jumpToBlock = (blockIndex: number) => {
    setHighlightedBlockIndex(blockIndex);
    if (viewMode === 'READER') {
      programmaticScrollRef.current = true;
      if (scrollGuardTimerRef.current !== null) {
        window.clearTimeout(scrollGuardTimerRef.current);
      }
      scrollGuardTimerRef.current = window.setTimeout(() => {
        programmaticScrollRef.current = false;
      }, 550);
      setTimeout(() => {
        const el = document.getElementById(`knowledge-block-${blockIndex}`);
        if (el) {
          el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
      }, 30);
    }
  };

  // --- READER / DECK SUB-VIEW ---
  if (selectedNote) {
    const bookmarkedSet = new Set(selectedNote.bookmarkedIndices || []);
    const masteredSet = new Set(selectedNote.masteredIndices || []);
    const masteredUnitsCount = studyUnits.filter((u) => masteredSet.has(u.blockIndex)).length;
    const masteryPct = studyUnits.length > 0 ? Math.round((masteredUnitsCount / studyUnits.length) * 100) : 0;

    const visibleBlocks = parsedBlocks.filter((b) => {
      if (unitFilter === 'ALL') return true;
      if (b.kind === 'heading') return true;
      if (unitFilter === 'STARRED') return bookmarkedSet.has(b.blockIndex);
      if (unitFilter === 'UNMASTERED') {
        return (b.kind === 'one_liner' || b.kind === 'multi_liner_card') && !masteredSet.has(b.blockIndex);
      }
      return true;
    });

    const meta = KNOWLEDGE_COLLECTION_META[selectedNote.collectionType];
    const badgeLabel =
      selectedNote.collectionType === 'CUSTOM' && selectedNote.customLabel
        ? selectedNote.customLabel
        : meta.shortBadge;

    const activePosIdx =
      highlightedBlockIndex !== null
        ? studyUnits.findIndex((u) => u.blockIndex === highlightedBlockIndex)
        : 0;
    const activePosDisplay = studyUnits.length > 0 ? (activePosIdx >= 0 ? activePosIdx + 1 : 1) : 0;

    const activeFilterCount = (maskMode !== 'NONE' ? 1 : 0) + (unitFilter !== 'ALL' ? 1 : 0);

    const renderCompactIndexStrip = () => {
      if (studyUnits.length <= 1) return null;
      return (
        <div
          ref={indexStripRef}
          className="px-2.5 py-1.5 es-scroll-row min-w-0 max-w-full gap-1.5 items-center"
          style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
        >
          <button
            type="button"
            onClick={() => setShowNavigator(true)}
            className="min-h-[44px] px-2.5 py-1 border text-[0.6875rem] font-black font-mono tabular-nums flex items-center gap-1 flex-shrink-0"
            style={{
              backgroundColor: colors.navyBanner,
              borderColor: colors.navyBanner,
              color: colors.navyBannerText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            title="Open Study Navigator"
          >
            <Grid className="w-3 h-3" />
            Index ({activePosDisplay}/{studyUnits.length})
          </button>
          {studyUnits.map((unit, idx) => {
            const isMastered = masteredSet.has(unit.blockIndex);
            const isStarred = bookmarkedSet.has(unit.blockIndex);
            const isActive =
              highlightedBlockIndex === unit.blockIndex ||
              (highlightedBlockIndex === null && idx === 0);
            return (
              <button
                key={unit.blockIndex}
                type="button"
                data-index-block={unit.blockIndex}
                onClick={() => jumpToBlock(unit.blockIndex)}
                aria-label={`Jump to study unit ${idx + 1}`}
                aria-current={isActive ? 'true' : undefined}
                className="min-w-[44px] min-h-[44px] px-2 border text-xs font-extrabold font-mono tabular-nums flex-shrink-0 transition flex items-center justify-center"
                style={{
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(150)}ms`,
                  backgroundColor: isActive
                    ? colors.teal
                    : isMastered
                    ? colors.greenLight
                    : colors.surface,
                  color: isActive
                    ? colors.onAccentText
                    : isMastered
                    ? colors.greenDark
                    : colors.inkBold,
                  borderColor: isActive ? colors.teal : isStarred ? colors.amber : colors.border,
                }}
              >
                {idx + 1}
              </button>
            );
          })}
        </div>
      );
    };

    return (
      <div className="space-y-3" ref={readerTopRef}>
        {/* Unified Adaptive Reader Action Bar (uniform pills, scroll-collapsible secondary row, ⋮ settings) */}
        <div
          className="p-3 sm:p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-2.5 es-landscape-reader-bar"
          style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <button
              type="button"
              onClick={handleBackFromNoteOrDeck}
              className="min-h-[44px] flex items-center gap-1 px-2.5 py-1.5 border text-xs font-bold flex-shrink-0"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ArrowLeft className="w-4 h-4" />
              {viewMode === 'FLASHCARDS' ? 'Reader' : 'Back'}
            </button>
            <div className="min-w-0 flex-1">
              <div className="es-scroll-row min-w-0 max-w-full gap-1.5 es-landscape-hide">
                <span
                  className="px-2 py-0.5 rounded-md text-[0.625rem] font-black border"
                  style={{ backgroundColor: colors.tealLight, color: readableAccent, borderColor: colors.teal }}
                >
                  {badgeLabel}
                </span>
                <span className="text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
                  {(selectedNote.course || '').trim() || DEFAULT_UNCATEGORIZED_COURSE} → {selectedNote.subject}
                </span>
              </div>
              <h3 className="text-sm sm:text-base font-black mt-0.5 truncate" style={{ color: colors.inkBold }}>
                {selectedNote.title}
              </h3>
            </div>
          </div>

          <div
            className={`flex items-center gap-1.5 text-xs flex-wrap sm:flex-nowrap justify-between lg:justify-end ${
              isHeaderCondensed ? 'hidden sm:flex' : 'flex'
            }`}
          >
            <div className="es-scroll-row min-w-0 flex-1 sm:flex-initial gap-1.5">
              {/* List vs Deck Segmented Switcher (uniform 36px height) */}
              <div
                className="min-h-[36px] flex items-center rounded-lg border p-0.5 flex-shrink-0"
                style={{ backgroundColor: colors.surface, borderColor: colors.border }}
              >
                <button
                  type="button"
                  onClick={() => {
                    if (viewMode !== 'READER') {
                      handleBackFromNoteOrDeck();
                    } else {
                      setDeckActiveRecall(false);
                    }
                  }}
                  className="min-h-[30px] px-2.5 py-1 rounded-md font-bold transition whitespace-nowrap flex items-center gap-1"
                  style={
                    viewMode === 'READER'
                      ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                      : { color: colors.ink }
                  }
                >
                  List
                </button>
                <button
                  type="button"
                  onClick={() => {
                    if (selectedNote && viewMode !== 'FLASHCARDS') {
                      captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
                      markRouteForward(`knowledge:NOTE:${selectedNote.id}:FLASHCARDS`);
                    }
                    setViewMode('FLASHCARDS');
                    setDeckActiveRecall(false);
                  }}
                  className="min-h-[30px] flex items-center gap-1 px-2.5 py-1 rounded-md font-bold transition whitespace-nowrap"
                  style={
                    viewMode === 'FLASHCARDS'
                      ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                      : { color: colors.ink }
                  }
                >
                  <Layers className="w-3.5 h-3.5" />
                  Deck
                </button>
              </div>

              {viewMode === 'READER' && (
                <button
                  type="button"
                  onClick={() => setShowFilterTray((v) => !v)}
                  className="min-h-[36px] flex items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                  style={
                    showFilterTray || activeFilterCount > 0
                      ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: readableAccent }
                      : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }
                  }
                >
                  <SlidersHorizontal className="w-3.5 h-3.5" />
                  Filters{activeFilterCount > 0 ? ` (${activeFilterCount})` : ''}
                </button>
              )}

              {(viewMode === 'READER' || !deckActiveRecall) && (
                <button
                  type="button"
                  onClick={() => setShowNavigator(true)}
                  className="min-h-[36px] flex items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                  style={{ backgroundColor: colors.surface, borderColor: colors.teal, color: readableAccent }}
                >
                  <Grid className="w-3.5 h-3.5" />
                  Navigator
                </button>
              )}

              {/* Desktop Quick Actions (tucked into ⋮ on narrow mobile / short landscape) */}
              <button
                type="button"
                onClick={() => setAppendTargetNote(selectedNote)}
                className="hidden md:flex min-h-[36px] items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                style={{ backgroundColor: colors.tealLight, borderColor: colors.teal, color: readableAccent }}
              >
                <FilePlus2 className="w-3.5 h-3.5" />
                + Append
              </button>

              <button
                type="button"
                onClick={() => onSendNoteToDictation(selectedNote.id)}
                className="hidden xl:flex min-h-[36px] items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: readableAccent }}
              >
                <Mic className="w-3.5 h-3.5" />
                Dictation
              </button>

              <button
                type="button"
                onClick={() => handlePrintNote(selectedNote)}
                className="hidden xl:flex min-h-[36px] items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                <Printer className="w-3.5 h-3.5" />
                Print
              </button>

              <button
                type="button"
                onClick={() => onOpenEditor(selectedNote)}
                className="hidden md:flex min-h-[36px] items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap flex-shrink-0"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
              >
                <Edit3 className="w-3.5 h-3.5" />
                Edit
              </button>
            </div>

            {/* Reader ⋮ Overflow Menu (Font Size, Theme/Dark Mode, Append, Dictate, Print, Edit) */}
            <div className="relative flex-shrink-0" ref={readerOverflowRef}>
              <button
                type="button"
                onClick={() => setShowReaderOverflowMenu((v) => !v)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-lg border transition"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
                aria-label="Reader Tools & Display Settings"
                aria-expanded={showReaderOverflowMenu}
              >
                <MoreVertical className="w-4 h-4" />
              </button>

              {showReaderOverflowMenu && (
                <div
                  className="absolute right-0 mt-1.5 w-56 rounded-xl border shadow-2xl py-1.5 z-50 text-xs"
                  style={{ backgroundColor: colors.surface, borderColor: colors.border }}
                >
                  {onOpenFontModal && (
                    <button
                      type="button"
                      onClick={() => {
                        setShowReaderOverflowMenu(false);
                        onOpenFontModal();
                      }}
                      className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                      style={{ color: colors.inkBold }}
                    >
                      <Type className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
                      Typography &amp; Font Size
                    </button>
                  )}
                  {onOpenThemeModal && (
                    <button
                      type="button"
                      onClick={() => {
                        setShowReaderOverflowMenu(false);
                        onOpenThemeModal();
                      }}
                      className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                      style={{ color: colors.inkBold }}
                    >
                      <Palette className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
                      Theme &amp; {isDark ? 'Light Mode' : 'Dark Mode'}
                    </button>
                  )}
                  {(onOpenFontModal || onOpenThemeModal) && (
                    <div className="my-1 border-t" style={{ borderColor: colors.borderLight }} />
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      setShowReaderOverflowMenu(false);
                      setAppendTargetNote(selectedNote);
                    }}
                    className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                    style={{ color: readableAccent }}
                  >
                    <FilePlus2 className="w-4 h-4 flex-shrink-0" />
                    + Append Study Items
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setShowReaderOverflowMenu(false);
                      onSendNoteToDictation(selectedNote.id);
                    }}
                    className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                    style={{ color: readableAccent }}
                  >
                    <Mic className="w-4 h-4 flex-shrink-0" />
                    Notebook Dictation
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setShowReaderOverflowMenu(false);
                      handlePrintNote(selectedNote);
                    }}
                    className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                    style={{ color: colors.inkBold }}
                  >
                    <Printer className="w-4 h-4 flex-shrink-0" />
                    Print Study Sheet
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setShowReaderOverflowMenu(false);
                      onOpenEditor(selectedNote);
                    }}
                    className="w-full min-h-[38px] px-3 py-2 flex items-center gap-2.5 font-bold hover:opacity-85 text-left"
                    style={{ color: colors.inkBold }}
                  >
                    <Edit3 className="w-4 h-4 flex-shrink-0" />
                    Edit Knowledge Set
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Mode Body */}
        {viewMode === 'FLASHCARDS' ? (
          <div className="space-y-3.5">
            {!deckActiveRecall && renderCompactIndexStrip()}
            <FlashcardDeckView
              note={selectedNote}
              blocks={parsedBlocks}
              activeRecall={deckActiveRecall}
              onActiveRecallChange={setDeckActiveRecall}
              selectedBlockIndex={highlightedBlockIndex}
              onFocusBlockIndex={setHighlightedBlockIndex}
              onUpdateSrsStates={(nextStates) => handleUpdateSrs(selectedNote, nextStates)}
              onToggleBookmark={(idx) => handleToggleBookmark(selectedNote, idx)}
              onToggleMastered={(idx) => handleToggleMastered(selectedNote, idx)}
            />
          </div>
        ) : (
          <div className="space-y-3">
            {/* Study-First Mastery & Recall Transition Banner (hidden on compact landscape to save space) */}
            {studyUnits.length > 0 && (
              <div
                className="p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 es-landscape-hide"
                style={resolveCardSurfaceCss(colors, tokens)}
              >
                <div className="flex-1 space-y-1.5">
                  <div className="flex items-center justify-between text-xs font-bold">
                    <span className="font-mono tabular-nums" style={{ color: colors.inkBold }}>
                      Study Progress: {masteredUnitsCount} / {studyUnits.length} Mastered ({masteryPct}%)
                    </span>
                    <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                      Browse cards in Deck or toggle Active Recall
                    </span>
                  </div>
                  <div className="w-full h-2 rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
                    <div
                      className="h-full transition-all"
                      style={{
                        width: `${masteryPct}%`,
                        backgroundColor: colors.green,
                        transitionDuration: `${tokens.motionMs(200)}ms`,
                      }}
                    />
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    if (selectedNote) {
                      captureAndSaveRouteScroll(knowledgeRouteKey, knowledgeFilterSignature);
                      markRouteForward(`knowledge:NOTE:${selectedNote.id}:FLASHCARDS`);
                    }
                    setViewMode('FLASHCARDS');
                    setDeckActiveRecall(false);
                  }}
                  className="min-h-[44px] px-3.5 py-1.5 text-xs font-black flex items-center gap-1.5 flex-shrink-0"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Layers className="w-3.5 h-3.5" />
                  Open Deck →
                </button>
              </div>
            )}

            {/* Quick Compact Horizontal Jump Strip */}
            {renderCompactIndexStrip()}

            {/* Collapsible Active Recall Mask & Unit Filter Controls (saves ~44px by default) */}
            {showFilterTray && (
              <div
                className="p-2.5 rounded-xl border es-scroll-row min-w-0 max-w-full justify-between gap-2 text-xs"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
              >
                <div className="es-scroll-row min-w-0 gap-1.5">
                  <span className="font-bold mr-1 flex items-center gap-1 flex-shrink-0" style={{ color: colors.inkBold }}>
                    {maskMode === 'NONE' ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
                    Mask:
                  </span>
                  {(
                    [
                      { id: 'NONE' as ReaderMaskMode, label: 'Show All' },
                      { id: 'HIDE_DETAIL' as ReaderMaskMode, label: 'Hide Detail / Answer' },
                      { id: 'HIDE_EXPLANATION' as ReaderMaskMode, label: 'Hide Takeaway / Sub-Points' },
                      { id: 'HIDE_LEAD' as ReaderMaskMode, label: 'Reverse (Hide Lead)' },
                    ]
                  ).map((m) => (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => {
                        setMaskMode(m.id);
                        setRevealedIndices({});
                      }}
                      className="min-h-[34px] px-2.5 py-1 rounded-lg border font-bold text-[0.6875rem] whitespace-nowrap flex-shrink-0"
                      style={
                        maskMode === m.id
                          ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                          : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }
                      }
                    >
                      {m.label}
                    </button>
                  ))}
                </div>

                <div className="es-scroll-row min-w-0 gap-1.5">
                  {(
                    [
                      { id: 'ALL' as ReaderUnitFilter, label: 'All' },
                      { id: 'UNMASTERED' as ReaderUnitFilter, label: `Remaining (${Math.max(0, studyUnits.length - masteredUnitsCount)})` },
                      { id: 'STARRED' as ReaderUnitFilter, label: `Starred (${bookmarkedSet.size})` },
                    ]
                  ).map((f) => (
                    <button
                      key={f.id}
                      type="button"
                      onClick={() => setUnitFilter(f.id)}
                      className="min-h-[34px] px-2.5 py-1 rounded-lg border font-bold text-[0.6875rem] whitespace-nowrap flex-shrink-0"
                      style={
                        unitFilter === f.id
                          ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText, borderColor: colors.primaryButtonBg }
                          : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }
                      }
                    >
                      {f.label}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Rendered Knowledge Blocks */}
            <div className="space-y-3">
              {visibleBlocks.map((block) => {
                const isStarred = bookmarkedSet.has(block.blockIndex);
                const isMastered = masteredSet.has(block.blockIndex);
                const isHighlighted = highlightedBlockIndex === block.blockIndex;
                const isPeeked = Boolean(revealedIndices[block.blockIndex]);
                const effectiveMask = isPeeked ? 'NONE' : maskMode;

                const togglePeek = () =>
                  setRevealedIndices((prev) => ({
                    ...prev,
                    [block.blockIndex]: !prev[block.blockIndex],
                  }));

                if (block.kind === 'heading') {
                  const trimmedHeading = block.text.trim();
                  const hasTrailingColon = trimmedHeading.endsWith(':');
                  return (
                    <div
                      key={block.blockIndex}
                      id={`knowledge-block-${block.blockIndex}`}
                      data-scroll-anchor={`k-block-${block.blockIndex}`}
                      className={`pt-2 pb-1 ${block.level <= 2 ? 'border-b' : ''}`}
                      style={
                        block.level <= 2
                          ? { borderColor: isDark ? colors.border : 'rgba(23, 126, 137, 0.35)' }
                          : undefined
                      }
                    >
                      <h4
                        className={`font-extrabold leading-snug ${hasTrailingColon ? 'underline decoration-2 underline-offset-2' : ''}`}
                        style={{
                          fontFamily: "'Plus Jakarta Sans', 'Inter', sans-serif",
                          color: colors.inkBold,
                          fontSize: scalePx(block.level <= 2 ? 17 : 15.5),
                        }}
                      >
                        <LatexText text={trimmedHeading} />
                      </h4>
                    </div>
                  );
                }

                if (block.kind === 'table') {
                  return (
                    <div
                      key={block.blockIndex}
                      id={`knowledge-block-${block.blockIndex}`}
                      data-scroll-anchor={`k-block-${block.blockIndex}`}
                    >
                      <MarkdownTableCard table={{ headers: block.headers, rows: block.rows }} />
                    </div>
                  );
                }

                if (block.kind === 'callout') {
                  return (
                    <div
                      key={block.blockIndex}
                      id={`knowledge-block-${block.blockIndex}`}
                      data-scroll-anchor={`k-block-${block.blockIndex}`}
                    >
                      <SemanticCalloutBox label={block.label} body={block.body} />
                    </div>
                  );
                }

                if (block.kind === 'paragraph') {
                  return (
                    <div
                      key={block.blockIndex}
                      id={`knowledge-block-${block.blockIndex}`}
                      data-scroll-anchor={`k-block-${block.blockIndex}`}
                      className="p-3.5"
                      style={resolveCardSurfaceCss(colors, tokens)}
                    >
                      <HierarchyParagraph text={block.text} />
                    </div>
                  );
                }

                if (block.kind === 'one_liner') {
                  const hideLead = effectiveMask === 'HIDE_LEAD' && Boolean(block.leadTerm);
                  const hideDetail = effectiveMask === 'HIDE_DETAIL' && block.hasRecallTarget;
                  return (
                    <div
                      key={block.blockIndex}
                      id={`knowledge-block-${block.blockIndex}`}
                      data-scroll-anchor={`k-block-${block.blockIndex}`}
                      data-study-unit="true"
                      data-block-index={block.blockIndex}
                      className="p-3.5 flex items-start justify-between gap-3 transition"
                      style={{
                        ...resolveCardSurfaceCss(colors, tokens, {
                          selected: isHighlighted || isMastered || isStarred,
                          highlightColor: isHighlighted ? colors.teal : isMastered ? colors.green : colors.amber,
                        }),
                        backgroundColor: isMastered
                          ? colors.greenLight
                          : isStarred
                          ? colors.amberLight
                          : colors.surfaceVariant,
                        transitionDuration: `${tokens.motionMs(150)}ms`,
                      }}
                    >
                      <div className="flex-1 min-w-0 flex items-start gap-2">
                        <span
                          className="px-1.5 py-0.5 font-mono font-bold tabular-nums flex-shrink-0 mt-0.5"
                          style={{
                            fontSize: scalePx(11),
                            backgroundColor: isDark ? colors.surfaceVariant : colors.tealLight,
                            color: isDark ? colors.inkBold : colors.navyBanner,
                            border: `1px solid ${colors.border}`,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {block.displayIndex}
                        </span>
                        <div
                          className="flex-1 min-w-0"
                          style={{ color: colors.ink, fontSize: scalePx(13.5), lineHeight: readingLineHeight }}
                        >
                          {block.leadTerm && (
                            <div className="font-bold mb-0.5" style={{ color: colors.inkBold, fontSize: scalePx(14.5) }}>
                              {hideLead ? '[ • • • Hidden Term • • • ]' : <LatexText text={block.leadTerm} />}
                            </div>
                          )}
                          {hideDetail ? (
                            <button
                              type="button"
                              onClick={togglePeek}
                              className="inline-flex items-center gap-1 px-3 py-1.5 min-h-[44px] border text-xs font-bold mt-0.5"
                              style={{
                                backgroundColor: colors.surface,
                                borderColor: colors.teal,
                                color: readableAccent,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              <Eye className="w-3 h-3" />
                              Tap to Reveal Answer
                            </button>
                          ) : (
                            <div>
                              <LatexText text={block.detail} />
                            </div>
                          )}
                        </div>
                      </div>

                      <div className="flex items-center gap-1 flex-shrink-0">
                        <button
                          type="button"
                          onClick={() => handleToggleMastered(selectedNote, block.blockIndex)}
                          className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                          style={{
                            backgroundColor: isMastered ? colors.green : colors.surface,
                            borderColor: isMastered ? colors.green : colors.border,
                            color: isMastered ? '#ffffff' : colors.muted,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                          title={isMastered ? 'Marked Mastered' : 'Mark Understood / Mastered'}
                          aria-label={isMastered ? 'Marked Mastered' : 'Mark Understood / Mastered'}
                        >
                          <Check className="w-3.5 h-3.5" />
                        </button>
                        {maskMode !== 'NONE' && (
                          <button
                            type="button"
                            onClick={togglePeek}
                            className="min-w-[44px] min-h-[44px] flex items-center justify-center border text-[0.6875rem]"
                            style={{
                              backgroundColor: colors.surface,
                              borderColor: colors.border,
                              color: colors.ink,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                            }}
                            title="Toggle Peek"
                            aria-label="Toggle Peek"
                          >
                            {isPeeked ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => handleToggleBookmark(selectedNote, block.blockIndex)}
                          className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                          style={{
                            backgroundColor: colors.surface,
                            borderColor: colors.border,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                          title="Star Item"
                          aria-label="Star Item"
                        >
                          <Star
                            className="w-3.5 h-3.5"
                            style={{
                              color: isStarred ? colors.amber : colors.muted,
                              fill: isStarred ? colors.amber : 'none',
                            }}
                          />
                        </button>
                      </div>
                    </div>
                  );
                }

                // Multi-liner / Q&A / Question remediation card
                const hideDetail = effectiveMask === 'HIDE_DETAIL';
                const hideExpl = effectiveMask === 'HIDE_EXPLANATION' || hideDetail;
                const hideLead = effectiveMask === 'HIDE_LEAD';

                const hasExtraSections = Boolean(
                  block.formula ||
                    block.keyTakeaway ||
                    block.nestedBullets.length > 0 ||
                    block.richSections?.some(
                      (s) => s.kind === 'formula' || s.kind === 'callout' || s.kind === 'bullet'
                    )
                );

                const answerWordCount = StudyNoteParser.countAnswerWords(block);
                const isQaStyleCard =
                  block.badge === 'Q & A' ||
                  block.badge === 'Long Q&A' ||
                  block.questionType === 'Long-Form Q&A' ||
                  block.questionType === 'Q & A';
                const showWordCountPill =
                  (isQaStyleCard && answerWordCount >= 1) ||
                  (!block.isQuestionCard && block.optionsList.length === 0 && answerWordCount >= 25);

                return (
                  <div
                    key={block.blockIndex}
                    id={`knowledge-block-${block.blockIndex}`}
                    data-scroll-anchor={`k-block-${block.blockIndex}`}
                    data-study-unit="true"
                    data-block-index={block.blockIndex}
                    className="p-4 space-y-2.5 transition"
                    style={{
                      ...resolveCardSurfaceCss(colors, tokens, {
                        selected: isHighlighted || isMastered || isStarred,
                        highlightColor: isHighlighted ? colors.teal : isMastered ? colors.green : colors.amber,
                      }),
                      backgroundColor: isMastered
                        ? colors.greenLight
                        : isStarred
                        ? colors.amberLight
                        : colors.surface,
                      transitionDuration: `${tokens.motionMs(150)}ms`,
                    }}
                  >
                    <div className="space-y-2">
                      <div className="flex items-center justify-between gap-2">
                        <div className="es-scroll-row flex-1 min-w-0 max-w-full gap-1.5">
                          <span
                            className="px-2 py-0.5 font-extrabold font-mono tabular-nums flex-shrink-0"
                            style={{
                              fontSize: scalePx(11.5),
                              backgroundColor: block.isQuestionCard ? colors.navyBanner : colors.surfaceVariant,
                              color: block.isQuestionCard ? colors.navyBannerText : colors.inkBold,
                              border: block.isQuestionCard ? 'none' : `1px solid ${colors.border}`,
                              borderRadius: `${tokens.pillRadiusPx}px`,
                            }}
                          >
                            {block.displayIndex}
                          </span>
                          {(block.badge || block.questionType) && (
                            <span
                              className="px-2 py-0.5 text-[0.625rem] font-bold border whitespace-nowrap flex-shrink-0"
                              style={{
                                backgroundColor: colors.blueLight,
                                color: readableAccent,
                                borderColor: colors.border,
                                borderRadius: `${tokens.pillRadiusPx}px`,
                              }}
                            >
                              {block.badge || block.questionType}
                            </span>
                          )}
                          {block.statusTag && (
                            <span
                              className="px-2 py-0.5 text-[0.625rem] font-bold whitespace-nowrap flex-shrink-0"
                              style={{
                                backgroundColor: colors.redLight,
                                color: colors.red,
                                borderRadius: `${tokens.pillRadiusPx}px`,
                              }}
                            >
                              {block.statusTag}
                            </span>
                          )}
                          {!block.isQuestionCard && block.nestedBullets.length > 0 && (
                            <span
                              className="px-2 py-0.5 text-[0.625rem] font-medium font-mono tabular-nums whitespace-nowrap flex-shrink-0"
                              style={{
                                backgroundColor: colors.surfaceVariant,
                                color: colors.inkMuted,
                                borderRadius: `${tokens.pillRadiusPx}px`,
                              }}
                            >
                              {block.nestedBullets.length} sub-points
                            </span>
                          )}
                          {showWordCountPill && (
                            <span
                              className="px-2 py-0.5 text-[0.625rem] font-medium font-mono tabular-nums whitespace-nowrap flex-shrink-0"
                              style={{
                                backgroundColor: colors.surfaceVariant,
                                color: colors.inkMuted,
                                borderRadius: `${tokens.pillRadiusPx}px`,
                              }}
                            >
                              ~{answerWordCount} words
                            </span>
                          )}
                        </div>

                        <div className="flex items-center gap-1 flex-shrink-0">
                          <button
                            type="button"
                            onClick={() => handleToggleMastered(selectedNote, block.blockIndex)}
                            className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                            style={{
                              backgroundColor: isMastered ? colors.green : colors.surfaceVariant,
                              borderColor: isMastered ? colors.green : colors.border,
                              color: isMastered ? '#ffffff' : colors.muted,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                            }}
                            title={isMastered ? 'Marked Mastered' : 'Mark Understood / Mastered'}
                            aria-label={isMastered ? 'Marked Mastered' : 'Mark Understood / Mastered'}
                          >
                            <CheckCircle2 className="w-3.5 h-3.5" />
                          </button>
                          {maskMode !== 'NONE' && (
                            <button
                              type="button"
                              onClick={togglePeek}
                              className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                              style={{
                                backgroundColor: colors.surfaceVariant,
                                borderColor: colors.border,
                                color: colors.ink,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                              title="Toggle Peek"
                              aria-label="Toggle Peek"
                            >
                              {isPeeked ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => handleToggleBookmark(selectedNote, block.blockIndex)}
                            className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                            style={{
                              backgroundColor: colors.surfaceVariant,
                              borderColor: colors.border,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                            }}
                            title="Star Item"
                            aria-label="Star Item"
                          >
                            <Star
                              className="w-3.5 h-3.5"
                              style={{
                                color: isStarred ? colors.amber : colors.muted,
                                fill: isStarred ? colors.amber : 'none',
                              }}
                            />
                          </button>
                        </div>
                      </div>

                      <div
                        className="w-full font-bold leading-snug"
                        style={{
                          fontFamily: "'Plus Jakarta Sans', 'Inter', sans-serif",
                          fontSize: scalePx(15.5),
                          color: colors.inkBold,
                        }}
                      >
                        {hideLead ? '[ • • • Recall Title/Concept • • • ]' : <LatexText text={block.title} />}
                      </div>
                    </div>

                    {block.optionsList.length > 0 && (
                      <div className="space-y-1 text-xs pl-2" style={{ color: colors.ink }}>
                        {block.optionsList.map((o) => (
                          <div key={o.label}>
                            <strong>({o.label})</strong> <LatexText text={o.text} />
                          </div>
                        ))}
                      </div>
                    )}

                    {hideDetail ? (
                      <button
                        type="button"
                        onClick={togglePeek}
                        className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-bold"
                        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.teal, color: readableAccent }}
                      >
                        <Eye className="w-3.5 h-3.5" />
                        Tap to Reveal Card Body &amp; Answer
                      </button>
                    ) : (
                      <>
                        {block.correctAnswer && (
                          <div
                            className="px-3 py-1.5 rounded-lg border text-xs font-bold"
                            style={{ backgroundColor: colors.greenLight, borderColor: colors.green, color: colors.greenDark }}
                          >
                            Correct Answer: <LatexText text={block.correctAnswer} />
                          </div>
                        )}
                        <RichStudyCardSections block={block} hideExtras={hideExpl} />
                        {hideExpl && hasExtraSections && (
                          <button
                            type="button"
                            onClick={togglePeek}
                            className="text-xs font-bold underline"
                            style={{ color: readableAccent }}
                          >
                            Show Formula, Bullets &amp; Key Takeaway
                          </button>
                        )}
                      </>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        )}

        <KnowledgeNavigatorSheet
          isOpen={showNavigator}
          noteTitle={selectedNote.title}
          badgeLabel={badgeLabel}
          allBlocks={parsedBlocks}
          bookmarkedSet={bookmarkedSet}
          masteredSet={masteredSet}
          srsStates={selectedNote.srsStates || {}}
          currentBlockIndex={highlightedBlockIndex}
          onJumpToBlock={jumpToBlock}
          onScrollToTop={() => readerTopRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })}
          onClose={() => setShowNavigator(false)}
        />

        <AppendKnowledgeModal
          isOpen={Boolean(appendTargetNote)}
          note={appendTargetNote}
          onApplyAppend={(updated, addedCount, skippedCount) => {
            onSaveNote(updated);
            setAppendTargetNote(null);
            onNotify?.(
              `Appended +${addedCount} item(s)${skippedCount > 0 ? ` (${skippedCount} duplicates skipped)` : ''}`
            );
          }}
          onClose={() => setAppendTargetNote(null)}
        />
      </div>
    );
  }

  // --- COURSE -> SUBJECT -> NOTES LIBRARY VIEW ---
  return (
    <div className="space-y-5">
      {/* Header */}
      <div
        className="p-4 sm:p-5 border flex flex-col sm:flex-row sm:items-center justify-between gap-4"
        style={{
          background: colors.heroGradient,
          borderColor: colors.border,
          boxShadow: colors.cardShadow,
          borderRadius: `${tokens.cardRadiusPx}px`,
        }}
      >
        <div className="min-w-0">
          <h3 className="text-base font-black flex items-center gap-2 tracking-tight" style={{ color: colors.inkBold }}>
            <BookOpen className="w-5 h-5 flex-shrink-0" style={{ color: colors.teal }} />
            <span className="es-clamp-2">Knowledge Studio &amp; SM-2 Spaced Repetition ({notes.length})</span>
          </h3>
          <p className="text-xs mt-1 es-scroll-x" style={{ color: colors.muted }}>
            Organize Courses → Subjects → Study Sets, master concepts in Reader mode, then practice with SM-2 Flashcards.
          </p>
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          <button
            type="button"
            onClick={() => setShowWeakCompiler((v) => !v)}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold flex-shrink-0 whitespace-nowrap"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.amber,
              color: colors.amber,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FileWarning className="w-4 h-4" />
            Compile Weak Areas
          </button>

          <button
            type="button"
            onClick={() =>
              onOpenEditor(null, {
                course:
                  selectedCourse && selectedCourse !== DEFAULT_UNCATEGORIZED_COURSE
                    ? selectedCourse
                    : undefined,
                subject: selectedSubject || undefined,
              })
            }
            className="flex items-center gap-1.5 px-4 py-2 min-h-[44px] text-xs font-bold shadow-sm flex-shrink-0 whitespace-nowrap"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Plus className="w-4 h-4" />
            New Study Note
          </button>
        </div>
      </div>

      {/* Compile Weak Areas Picker */}
      {showWeakCompiler && (
        <div
          className="p-4 rounded-xl border space-y-3"
          style={{ backgroundColor: colors.amberLight, borderColor: colors.amber }}
        >
          <div className="flex items-center justify-between">
            <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
              Select an Exam Paper to compile missed/wrong/skipped questions into a Weak-Area Study Log:
            </div>
            <button
              type="button"
              onClick={() => setShowWeakCompiler(false)}
              className="text-xs font-bold underline"
              style={{ color: colors.ink }}
            >
              Close
            </button>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2">
            {papers.map((p) => {
              const latest = attempts.find((a) => a.paperId === p.metadata.id);
              return (
                <button
                  key={p.metadata.id}
                  type="button"
                  onClick={() => handleCompileWeakAreas(p)}
                  className="p-3 rounded-xl border text-left transition"
                  style={{ backgroundColor: colors.surface, borderColor: colors.border }}
                >
                  <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                    {p.metadata.title}
                  </div>
                  <div className="text-[0.6875rem] mt-0.5" style={{ color: colors.muted }}>
                    {p.questions.length} Qs • {latest ? `Latest score: ${latest.score.toFixed(1)}` : 'Full paper review'}
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Course -> Subject -> Notes Hierarchy Browser */}
      <KnowledgeCourseBrowser
        notes={notes}
        folders={folders}
        registeredCoursesMap={registeredCoursesMap}
        selectedCourse={selectedCourse}
        selectedSubject={selectedSubject}
        searchQuery={searchQuery}
        filterType={filterType}
        onSelectCourse={handleSelectCourseRoute}
        onSelectSubject={handleSelectSubjectRoute}
        onSearchQueryChange={setSearchQuery}
        onFilterTypeChange={setFilterType}
        onCreateCourse={handleCreateCourse}
        onAddSubjectToCourse={handleAddSubjectToCourse}
        onRenameCourse={handleRenameCourse}
        onRenameSubject={handleRenameSubject}
        onAssignNoteCourseSubject={handleAssignNoteCourseSubject}
        onOpenStudy={(note) => handleOpenStudyNoteRoute(note, 'READER')}
        onOpenSm2={(note) => handleOpenStudyNoteRoute(note, 'FLASHCARDS')}
        onOpenAppend={(note) => setAppendTargetNote(note)}
        onOpenEditor={(note, prefill) => onOpenEditor(note, prefill)}
        onSendNoteToDictation={onSendNoteToDictation}
        onDeleteNote={onDeleteNote}
      />

      <AppendKnowledgeModal
        isOpen={Boolean(appendTargetNote)}
        note={appendTargetNote}
        onApplyAppend={(updated, addedCount, skippedCount) => {
          onSaveNote(updated);
          setAppendTargetNote(null);
          onNotify?.(
            `Appended +${addedCount} item(s)${skippedCount > 0 ? ` (${skippedCount} duplicates skipped)` : ''}`
          );
        }}
        onClose={() => setAppendTargetNote(null)}
      />
    </div>
  );
};

export default KnowledgeStudioTab;
