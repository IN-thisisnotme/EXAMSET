import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import {
  ActiveExamSession,
  AttemptRecord,
  ExamInterfaceMode,
  ExamTimerMode,
  MsqScoringPolicy,
  QuestionItem,
  QuestionPaper,
} from '../../types/exam';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { ExamStore } from '../../data/examStore';
import { AnswerKeyMatcher } from '../../utils/answerKeyMatcher';
import { scorePaperExact, resolvePaperMarking } from '../../utils/rationalMath';
import { QuestionPacingAnalyzer } from '../../utils/psychometricEngine';
import { AttemptHistoryModal } from '../AttemptHistoryModal';
import { PsychometricAnalysisModal } from '../PsychometricAnalysisModal';
import { EmptyPaperPromptCard } from '../EmptyPaperPromptCard';
import { useRouteScrollMemory } from '../../hooks/useRouteScrollMemory';
import {
  captureAndSaveRouteScroll,
  markRouteBack,
  markRouteForward,
} from '../../utils/routeScrollMemory';
import {
  DisplayOption,
  getPortalRouteKey,
  PortalStage,
  ResultsSubTab,
  ReviewFilter,
  seededShuffle,
} from './student/StudentPortalTypes';
import { type ExamMode, type SecondThoughtEntry, type UpscProfileState } from '../../types/upsc';
import { type PendingPortalLaunchConfig } from '../../hooks/useWorkspacePersistence';
import { StudentOverviewScreen } from './student/StudentOverviewScreen';
import { StudentResultsScreen } from './student/StudentResultsScreen';
import { StudentActiveExamScreen } from './student/StudentActiveExamScreen';

interface StudentPortalTabProps {
  currentPaper: QuestionPaper | null;
  allPapers?: QuestionPaper[];
  attempts?: AttemptRecord[];
  examMode?: ExamMode;
  upscProfileState?: UpscProfileState;
  onToggleUpscBookmark?: (questionKey: string) => void;
  onToggleUpscMistakeResolved?: (questionKey: string) => void;
  onRecordSecondThoughts?: (attemptKey: string, entries: SecondThoughtEntry[]) => void;
  pendingPortalLaunch?: PendingPortalLaunchConfig | null;
  onConsumePendingPortalLaunch?: () => void;
  onSaveAttempt?: (record: AttemptRecord) => void;
  onDeleteAttempt?: (attemptId: string) => void;
  onOpenCreateModal?: () => void;
  onOpenBatchImportModal?: () => void;
  onNavigateToVault?: () => void;
  registerBackHandler?: (handler: (() => boolean) | null) => void;
  onActiveTestChange?: (active: boolean) => void;
}

export const StudentPortalTab: React.FC<StudentPortalTabProps> = ({
  currentPaper,
  allPapers,
  attempts: externalAttempts,
  examMode = 'STANDARD',
  upscProfileState,
  onToggleUpscBookmark,
  onToggleUpscMistakeResolved,
  onRecordSecondThoughts,
  pendingPortalLaunch,
  onConsumePendingPortalLaunch,
  onSaveAttempt,
  onDeleteAttempt,
  onOpenCreateModal,
  onOpenBatchImportModal,
  onNavigateToVault,
  registerBackHandler,
  onActiveTestChange,
}) => {
  const { colors, tokens } = useTheme();

  const [localAttempts, setLocalAttempts] = useState<AttemptRecord[]>(() =>
    currentPaper ? ExamStore.loadAttempts(currentPaper.metadata.id) : []
  );
  const paperAttempts = useMemo(() => {
    if (!currentPaper) return [];
    if (externalAttempts) {
      return externalAttempts.filter((a) => a.paperId === currentPaper.metadata.id);
    }
    return localAttempts;
  }, [externalAttempts, localAttempts, currentPaper]);

  const [savedSession, setSavedSession] = useState<ActiveExamSession | null>(() =>
    currentPaper ? ExamStore.getActiveSession(currentPaper.metadata.id) : null
  );

  const [interfaceMode, setInterfaceMode] = useState<ExamInterfaceMode>('TCS_ION_CBT');
  const [timerMode, setTimerMode] = useState<ExamTimerMode>('COUNTDOWN');
  const [customMinutes, setCustomMinutes] = useState<number>(
    currentPaper
      ? currentPaper.metadata.durationMinutes || Math.max(15, currentPaper.questions.length * 2)
      : 30
  );
  const [shuffleOptions, setShuffleOptions] = useState<boolean>(false);
  const [shuffleSeed, setShuffleSeed] = useState<number>(() => Date.now() % 100000);

  const [stage, setStage] = useState<PortalStage>('OVERVIEW');
  const [activeSubsetNums, setActiveSubsetNums] = useState<number[] | null>(null);
  const [currentIndex, setCurrentIndex] = useState<number>(0);
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [initialAnswers, setInitialAnswers] = useState<Record<number, string>>({});
  const [markedForReview, setMarkedForReview] = useState<Record<number, boolean>>({});
  const [visited, setVisited] = useState<Record<number, boolean>>({});
  const [questionTimes, setQuestionTimes] = useState<Record<number, number>>({});
  const [timeLeftSeconds, setTimeLeftSeconds] = useState<number>(0);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);
  const [targetDurationSeconds, setTargetDurationSeconds] = useState<number>(0);
  const [startedAt, setStartedAt] = useState<number>(Date.now());
  const [countdownOverlay, setCountdownOverlay] = useState<number>(0);
  const [localFontBias, setLocalFontBias] = useState<number>(0);
  const [paletteOpen, setPaletteOpen] = useState<boolean>(false);
  const [showSubmitModal, setShowSubmitModal] = useState<boolean>(false);

  const [lastSubmittedRecord, setLastSubmittedRecord] = useState<AttemptRecord | null>(null);
  const [resultsSubTab, setResultsSubTab] = useState<ResultsSubTab>('solutions');
  const [reviewFilter, setReviewFilter] = useState<ReviewFilter>('all');

  const [showHistoryModal, setShowHistoryModal] = useState<boolean>(false);
  const [showPsychometricModal, setShowPsychometricModal] = useState<boolean>(false);

  const isActiveExamStage = Boolean(
    stage === 'ACTIVE' && currentPaper && currentPaper.questions.length > 0
  );
  useEffect(() => {
    onActiveTestChange?.(isActiveExamStage);
  }, [isActiveExamStage, onActiveTestChange]);
  useEffect(() => {
    return () => {
      onActiveTestChange?.(false);
    };
  }, [onActiveTestChange]);

  const portalRouteKey = getPortalRouteKey(
    currentPaper?.metadata.id,
    stage,
    interfaceMode,
    resultsSubTab
  );
  const portalFilterSignature =
    stage === 'RESULTS' && resultsSubTab === 'solutions' ? reviewFilter : '';

  useRouteScrollMemory({
    routeKey: portalRouteKey,
    filterSignature: portalFilterSignature,
  });

  const navigateStage = useCallback(
    (nextStage: PortalStage, isBack: boolean, overrideInterfaceMode?: ExamInterfaceMode) => {
      captureAndSaveRouteScroll(portalRouteKey, portalFilterSignature);
      const nextKey = getPortalRouteKey(
        currentPaper?.metadata.id,
        nextStage,
        overrideInterfaceMode ?? interfaceMode,
        resultsSubTab
      );
      if (isBack) {
        markRouteBack(nextKey);
      } else {
        markRouteForward(nextKey);
      }
      setStage(nextStage);
    },
    [portalRouteKey, portalFilterSignature, currentPaper?.metadata.id, interfaceMode, resultsSubTab]
  );

  useEffect(() => {
    setStage('OVERVIEW');
    setActiveSubsetNums(null);
    setLastSubmittedRecord(null);
    setShowSubmitModal(false);
    setPaletteOpen(false);
    if (!currentPaper) {
      setCustomMinutes(30);
      setSavedSession(null);
      setLocalAttempts([]);
      return;
    }
    setCustomMinutes(
      currentPaper.metadata.durationMinutes || Math.max(15, currentPaper.questions.length * 2)
    );
    setSavedSession(ExamStore.getActiveSession(currentPaper.metadata.id));
    setLocalAttempts(ExamStore.loadAttempts(currentPaper.metadata.id));
  }, [currentPaper?.metadata.id, currentPaper?.questions.length, currentPaper?.metadata.durationMinutes]);

  useEffect(() => {
    if (!pendingPortalLaunch || !currentPaper) return;
    if (currentPaper.metadata.id !== pendingPortalLaunch.paperId) return;
    if (currentPaper.questions.length === 0) {
      onConsumePendingPortalLaunch?.();
      return;
    }

    const nextTimerMode: ExamTimerMode = pendingPortalLaunch.timed ? 'COUNTDOWN' : 'OPEN_STOPWATCH';
    const nextDurationMins = Math.max(
      1,
      pendingPortalLaunch.durationMinutes || currentPaper.metadata.durationMinutes || 120
    );
    const totalSecs = nextDurationMins * 60;
    const newSeed = Date.now() % 100000;

    setTimerMode(nextTimerMode);
    setCustomMinutes(nextDurationMins);
    setShuffleOptions(pendingPortalLaunch.shuffleOptions);
    setActiveSubsetNums(null);
    setShuffleSeed(newSeed);
    setAnswers({});
    setInitialAnswers({});
    setMarkedForReview({});
    setVisited({ [currentPaper.questions[0].num]: true });
    setQuestionTimes({});
    setCurrentIndex(0);
    setTargetDurationSeconds(totalSecs);
    setTimeLeftSeconds(totalSecs);
    setElapsedSeconds(0);
    setStartedAt(Date.now());
    setCountdownOverlay(3);
    setStage('ACTIVE');
    onConsumePendingPortalLaunch?.();
  }, [pendingPortalLaunch, currentPaper, onConsumePendingPortalLaunch]);

  useEffect(() => {
    if (!registerBackHandler) return;
    const hasSubBack = Boolean(
      showHistoryModal || showPsychometricModal || showSubmitModal || paletteOpen || stage !== 'OVERVIEW'
    );
    if (!hasSubBack) {
      registerBackHandler(null);
      return;
    }
    registerBackHandler(() => {
      if (showHistoryModal) {
        setShowHistoryModal(false);
        return true;
      }
      if (showPsychometricModal) {
        setShowPsychometricModal(false);
        return true;
      }
      if (showSubmitModal) {
        setShowSubmitModal(false);
        return true;
      }
      if (paletteOpen) {
        setPaletteOpen(false);
        return true;
      }
      if (stage === 'ACTIVE') {
        if (window.confirm('Pause this active test and return to the Test Overview? Your answers are saved.')) {
          navigateStage('OVERVIEW', true);
        }
        return true;
      }
      if (stage === 'RESULTS') {
        navigateStage('OVERVIEW', true);
        return true;
      }
      return false;
    });
    return () => registerBackHandler(null);
  }, [
    registerBackHandler,
    showHistoryModal,
    showPsychometricModal,
    showSubmitModal,
    paletteOpen,
    stage,
    navigateStage,
  ]);

  const activeQuestions: QuestionItem[] = useMemo(() => {
    const qs = currentPaper?.questions || [];
    if (!activeSubsetNums || activeSubsetNums.length === 0) return qs;
    const set = new Set(activeSubsetNums);
    return qs.filter((q) => set.has(q.num));
  }, [currentPaper, activeSubsetNums]);

  const currentQuestion = activeQuestions[currentIndex];

  const posMarks =
    currentPaper &&
    typeof currentPaper.metadata.positiveMarks === 'number' &&
    currentPaper.metadata.positiveMarks > 0
      ? currentPaper.metadata.positiveMarks
      : 2.0;
  // [DEPRECATED 2026-12-03] Reason: `(currentPaper?.metadata.negativeMarks ?? 0) >= 0` evaluated `0 >= 0` when currentPaper was null and threw TypeError on currentPaper!.metadata. Restore if: strictly non-null paper prop is ever guaranteed before mount.
  const negMarks =
    currentPaper &&
    typeof currentPaper.metadata.negativeMarks === 'number' &&
    currentPaper.metadata.negativeMarks >= 0
      ? currentPaper.metadata.negativeMarks
      : 0.66;
  const unkMarks =
    currentPaper &&
    typeof currentPaper.metadata.unattendedMarks === 'number' &&
    currentPaper.metadata.unattendedMarks >= 0
      ? currentPaper.metadata.unattendedMarks
      : 0.0;
  const msqPolicy: MsqScoringPolicy = currentPaper?.metadata.msqScoringPolicy || 'ALL_OR_NOTHING';

  const getDisplayOptionOrder = useCallback(
    (q: QuestionItem): DisplayOption[] => {
      const baseKeys = ['A', 'B', 'C', 'D'];
      if (q.options.e && q.options.e.trim().length > 0) baseKeys.push('E');
      const orderedOrig = shuffleOptions ? seededShuffle(baseKeys, shuffleSeed + q.num * 97) : baseKeys;
      return orderedOrig.map((orig, idx) => {
        const displayLabel = ['A', 'B', 'C', 'D', 'E'][idx];
        const lower = orig.toLowerCase() as 'a' | 'b' | 'c' | 'd' | 'e';
        return {
          displayLabel,
          originalKey: orig,
          text: q.options[lower] || '',
        };
      });
    },
    [shuffleOptions, shuffleSeed]
  );

  useEffect(() => {
    if (stage !== 'ACTIVE' || !currentPaper) return;
    const session: ActiveExamSession = {
      paperId: currentPaper.metadata.id,
      interfaceMode,
      timerMode,
      shuffleOptions,
      shuffleSeed,
      currentIndex,
      answers,
      initialAnswers,
      markedForReview,
      visited,
      questionTimes,
      timeLeftSeconds,
      elapsedSeconds,
      targetDurationSeconds,
      startedAt,
    };
    ExamStore.saveActiveSession(currentPaper.metadata.id, session);
    setSavedSession(session);
  }, [
    stage,
    currentPaper,
    interfaceMode,
    timerMode,
    shuffleOptions,
    shuffleSeed,
    currentIndex,
    answers,
    initialAnswers,
    markedForReview,
    visited,
    questionTimes,
    timeLeftSeconds,
    elapsedSeconds,
    targetDurationSeconds,
    startedAt,
  ]);

  useEffect(() => {
    if (stage !== 'ACTIVE' || countdownOverlay <= 0) return;
    const t = setTimeout(() => {
      setCountdownOverlay((prev) => Math.max(0, prev - 1));
    }, 1000);
    return () => clearTimeout(t);
  }, [stage, countdownOverlay]);

  const handleFinalSubmit = useCallback(() => {
    if (!currentPaper) return;
    setShowSubmitModal(false);
    setPaletteOpen(false);

    const exact = scorePaperExact(
      activeQuestions,
      answers,
      currentPaper.metadata.markingScheme,
      posMarks,
      negMarks,
      unkMarks,
      msqPolicy
    );
    const resolved = resolvePaperMarking(
      currentPaper.metadata.markingScheme,
      posMarks,
      negMarks,
      unkMarks
    );

    const roundedScore = exact.score;
    const maxScore = exact.maxScore;
    const attempted = exact.correctCount + exact.partialCount + exact.incorrectCount;
    const accuracyPercent = attempted > 0 ? Math.round((exact.correctCount / attempted) * 100) : 0;

    const submittedAt = Date.now();
    const secondThoughts: SecondThoughtEntry[] = activeQuestions.flatMap((q) => {
      if (q.isNeutralized || !q.correctAnswer || !q.correctAnswer.trim()) return [];
      const initAns = (initialAnswers[q.num] || '').trim();
      const finalAns = (answers[q.num] || '').trim();
      if (!initAns || !finalAns) return [];
      if (AnswerKeyMatcher.areKeysEquivalent(initAns, finalAns)) return [];
      return [
        {
          questionNum: q.num,
          initialAnswer: initAns,
          finalAnswer: finalAns,
          initialWasCorrect: AnswerKeyMatcher.areKeysEquivalent(initAns, q.correctAnswer),
          finalIsCorrect: AnswerKeyMatcher.areKeysEquivalent(finalAns, q.correctAnswer),
          changedAt: submittedAt,
        },
      ];
    });

    const record: AttemptRecord = {
      id: `att-${submittedAt}-${Math.random().toString(36).slice(2, 6)}`,
      paperId: currentPaper.metadata.id,
      paperTitle: currentPaper.metadata.title,
      subject: currentPaper.metadata.subject,
      rollNumber: currentPaper.metadata.rollNumber || '0000000001',
      bookletNumber: currentPaper.metadata.bookletNumber || '0000001',
      bookletCode: currentPaper.metadata.setNumber || '01',
      score: roundedScore,
      maxScore,
      correctCount: exact.correctCount,
      partialCount: exact.partialCount,
      incorrectCount: exact.incorrectCount,
      unansweredCount: exact.unansweredCount,
      accuracyPercent,
      timeSpentSeconds: elapsedSeconds,
      positiveMarks: resolved.positive.toNumber(),
      negativeMarks: resolved.negative.toNumber(),
      unattendedMarks: resolved.unattended.toNumber(),
      markingScheme: resolved.scheme,
      msqScoringPolicy: msqPolicy,
      submittedAnswers: { ...answers },
      initialAnswers: { ...initialAnswers },
      secondThoughts,
      questionTimes: { ...questionTimes },
      submittedAt,
    };

    if (!activeSubsetNums) {
      if (onSaveAttempt) {
        onSaveAttempt(record);
      } else {
        ExamStore.saveAttempt(record);
        setLocalAttempts(ExamStore.loadAttempts(currentPaper.metadata.id));
      }
    }
    if (secondThoughts.length > 0 && onRecordSecondThoughts) {
      onRecordSecondThoughts(`att_${currentPaper.metadata.id}_${record.id}`, secondThoughts);
    }

    ExamStore.saveActiveSession(currentPaper.metadata.id, null);
    setSavedSession(null);
    setLastSubmittedRecord(record);
    setResultsSubTab('solutions');
    setReviewFilter('all');
    navigateStage('RESULTS', false);
  }, [
    activeQuestions,
    activeSubsetNums,
    answers,
    currentPaper,
    elapsedSeconds,
    initialAnswers,
    msqPolicy,
    navigateStage,
    negMarks,
    onRecordSecondThoughts,
    onSaveAttempt,
    posMarks,
    questionTimes,
    unkMarks,
  ]);

  useEffect(() => {
    if (stage !== 'ACTIVE' || countdownOverlay > 0 || showSubmitModal) return;

    const timer = setInterval(() => {
      if (typeof document !== 'undefined' && document.visibilityState !== 'visible') {
        return;
      }

      setElapsedSeconds((prev) => prev + 1);

      if (currentQuestion) {
        setQuestionTimes((prev) => ({
          ...prev,
          [currentQuestion.num]: (prev[currentQuestion.num] ?? 0) + 1,
        }));
      }

      if (timerMode === 'COUNTDOWN') {
        setTimeLeftSeconds((prev) => {
          if (prev <= 1) {
            handleFinalSubmit();
            return 0;
          }
          return prev - 1;
        });
      }
    }, 1000);

    return () => clearInterval(timer);
  }, [stage, countdownOverlay, showSubmitModal, timerMode, currentQuestion, handleFinalSubmit]);

  useEffect(() => {
    if (stage === 'ACTIVE' && currentQuestion) {
      setVisited((prev) =>
        prev[currentQuestion.num] ? prev : { ...prev, [currentQuestion.num]: true }
      );
    }
  }, [stage, currentQuestion]);

  const handleSelectChoice = useCallback((q: QuestionItem, originalKey: string) => {
    const isMsq = AnswerKeyMatcher.isMultiSelect(q);
    setVisited((prev) => ({ ...prev, [q.num]: true }));
    setInitialAnswers((prev) => {
      if (prev[q.num]) return prev;
      return { ...prev, [q.num]: originalKey };
    });
    setAnswers((prev) => {
      if (isMsq) {
        const updated = AnswerKeyMatcher.toggleSelection(prev[q.num], originalKey);
        if (!updated) {
          const next = { ...prev };
          delete next[q.num];
          return next;
        }
        return { ...prev, [q.num]: updated };
      }
      return { ...prev, [q.num]: originalKey };
    });
  }, []);

  useEffect(() => {
    if (
      stage !== 'ACTIVE' ||
      countdownOverlay > 0 ||
      showSubmitModal ||
      interfaceMode !== 'TCS_ION_CBT'
    ) {
      return;
    }
    const handleKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target && ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName)) return;
      if (!currentQuestion) return;

      const opts = getDisplayOptionOrder(currentQuestion);
      const upper = e.key.toUpperCase();
      const idxFromDigit = ['1', '2', '3', '4', '5'].indexOf(e.key);
      const idxFromLetter = ['A', 'B', 'C', 'D', 'E'].indexOf(upper);
      const optIdx = idxFromDigit >= 0 ? idxFromDigit : idxFromLetter;

      if (optIdx >= 0 && optIdx < opts.length) {
        e.preventDefault();
        handleSelectChoice(currentQuestion, opts[optIdx].originalKey);
      } else if (e.key === 'ArrowRight') {
        e.preventDefault();
        setCurrentIndex((i) => Math.min(activeQuestions.length - 1, i + 1));
      } else if (e.key === 'ArrowLeft') {
        e.preventDefault();
        setCurrentIndex((i) => Math.max(0, i - 1));
      } else if (upper === 'M') {
        e.preventDefault();
        setMarkedForReview((prev) => ({
          ...prev,
          [currentQuestion.num]: !prev[currentQuestion.num],
        }));
      } else if (e.key === 'Backspace') {
        e.preventDefault();
        setAnswers((prev) => {
          const next = { ...prev };
          delete next[currentQuestion.num];
          return next;
        });
      }
    };

    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [
    stage,
    countdownOverlay,
    showSubmitModal,
    interfaceMode,
    currentQuestion,
    activeQuestions.length,
    getDisplayOptionOrder,
    handleSelectChoice,
  ]);

  const handleStartNewTest = (subsetNums: number[] | null = null) => {
    if (!currentPaper) return;
    const qList =
      subsetNums && subsetNums.length > 0
        ? currentPaper.questions.filter((q) => subsetNums.includes(q.num))
        : currentPaper.questions;
    if (qList.length === 0) return;

    const targetMins = subsetNums ? Math.max(5, qList.length * 2) : Math.max(1, customMinutes);
    const totalSecs = targetMins * 60;
    const newSeed = Date.now() % 100000;

    setActiveSubsetNums(subsetNums);
    setShuffleSeed(newSeed);
    setAnswers({});
    setInitialAnswers({});
    setMarkedForReview({});
    setVisited({ [qList[0].num]: true });
    setQuestionTimes({});
    setCurrentIndex(0);
    setTargetDurationSeconds(totalSecs);
    setTimeLeftSeconds(totalSecs);
    setElapsedSeconds(0);
    setStartedAt(Date.now());
    setCountdownOverlay(3);
    navigateStage('ACTIVE', false);
  };

  const handleResumeSession = () => {
    if (!savedSession || !currentPaper) return;
    setActiveSubsetNums(null);
    setInterfaceMode(savedSession.interfaceMode);
    setTimerMode(savedSession.timerMode);
    setShuffleOptions(savedSession.shuffleOptions);
    setShuffleSeed(savedSession.shuffleSeed);
    setCurrentIndex(
      Math.min(savedSession.currentIndex, Math.max(0, currentPaper.questions.length - 1))
    );
    setAnswers(savedSession.answers || {});
    setInitialAnswers(savedSession.initialAnswers || {});
    setMarkedForReview(savedSession.markedForReview || {});
    setVisited(savedSession.visited || {});
    setQuestionTimes(savedSession.questionTimes || {});
    setTimeLeftSeconds(savedSession.timeLeftSeconds);
    setElapsedSeconds(savedSession.elapsedSeconds);
    setTargetDurationSeconds(savedSession.targetDurationSeconds);
    setStartedAt(savedSession.startedAt);
    setCountdownOverlay(0);
    navigateStage('ACTIVE', false, savedSession.interfaceMode);
  };

  const handleClearResponse = (qNum: number) => {
    setAnswers((prev) => {
      const next = { ...prev };
      delete next[qNum];
      return next;
    });
  };

  const handleSaveAndNext = () => {
    if (currentIndex < activeQuestions.length - 1) {
      setCurrentIndex((i) => i + 1);
    } else {
      setShowSubmitModal(true);
    }
  };

  const handleMarkAndNext = () => {
    if (!currentQuestion) return;
    setMarkedForReview((prev) => ({ ...prev, [currentQuestion.num]: true }));
    if (currentIndex < activeQuestions.length - 1) {
      setCurrentIndex((i) => i + 1);
    }
  };

  const pacingSummary = useMemo(() => {
    if (!currentPaper) {
      return QuestionPacingAnalyzer.analyzePacing(
        {
          metadata: {
            id: '',
            title: '',
            subject: '',
            topic: '',
            setNumber: '01',
            targetExam: '',
            rollNumber: '0000000001',
            bookletNumber: '0000001',
            durationMinutes: 30,
            positiveMarks: 2,
            negativeMarks: 0.66,
            unattendedMarks: 0,
            msqScoringPolicy: 'ALL_OR_NOTHING',
            createdAt: 0,
            folderId: 'default',
          },
          questions: [],
        },
        {},
        {},
        posMarks,
        negMarks,
        unkMarks,
        msqPolicy
      );
    }
    return QuestionPacingAnalyzer.analyzePacing(
      { ...currentPaper, questions: activeQuestions },
      questionTimes,
      answers,
      posMarks,
      negMarks,
      unkMarks,
      msqPolicy
    );
  }, [currentPaper, activeQuestions, questionTimes, answers, posMarks, negMarks, unkMarks, msqPolicy]);

  const latestAttempt = paperAttempts[0] || null;
  const wrongOrPartialNumsFromLatest = useMemo(() => {
    if (!latestAttempt || !currentPaper) return [];
    return currentPaper.questions
      .filter((q) => {
        const res = AnswerKeyMatcher.scoreQuestion(
          q,
          latestAttempt.submittedAnswers[q.num],
          posMarks,
          negMarks,
          unkMarks,
          msqPolicy
        );
        return res.status === 'INCORRECT' || res.status === 'PARTIAL';
      })
      .map((q) => q.num);
  }, [latestAttempt, currentPaper, posMarks, negMarks, unkMarks, msqPolicy]);

  const unattemptedNumsFromLatest = useMemo(() => {
    if (!latestAttempt || !currentPaper) return [];
    return currentPaper.questions
      .filter((q) => !latestAttempt.submittedAnswers[q.num])
      .map((q) => q.num);
  }, [latestAttempt, currentPaper]);

  if (!currentPaper) {
    return (
      <EmptyPaperPromptCard
        title="Student Test Portal — No Question Set Loaded"
        description="Create your first Question Set, batch-import papers, or restore an .examset.zip / .examset.json backup to launch timed CBT exams & OMR evaluation."
        onCreateSet={onOpenCreateModal}
        onBatchImport={onOpenBatchImportModal}
        onOpenVault={onNavigateToVault}
      />
    );
  }

  if (currentPaper.questions.length === 0) {
    return (
      <div
        className="text-center py-16"
        style={resolveCardSurfaceCss(colors, tokens)}
      >
        <AlertTriangle className="w-10 h-10 mx-auto mb-3" style={{ color: colors.amber }} />
        <h3 className="text-base font-bold" style={{ color: colors.inkBold }}>
          No Questions Available for Assessment
        </h3>
        <p className="text-xs mt-1 max-w-sm mx-auto" style={{ color: colors.muted }}>
          Parse or import questions in Exam Workbench or Library &amp; Folders first to launch the Test Portal.
        </p>
      </div>
    );
  }

  const renderModals = () => (
    <>
      <AttemptHistoryModal
        isOpen={showHistoryModal}
        onClose={() => setShowHistoryModal(false)}
        paper={currentPaper}
        attempts={paperAttempts}
        onDeleteAttempt={(id) => {
          if (onDeleteAttempt) {
            onDeleteAttempt(id);
          } else {
            ExamStore.deleteAttempt(id);
            setLocalAttempts(ExamStore.loadAttempts(currentPaper.metadata.id));
          }
        }}
      />
      <PsychometricAnalysisModal
        isOpen={showPsychometricModal}
        onClose={() => setShowPsychometricModal(false)}
        paper={currentPaper}
        realAttempts={paperAttempts}
      />
    </>
  );

  if (stage === 'OVERVIEW') {
    return (
      <div className="space-y-6">
        {renderModals()}
        <StudentOverviewScreen
          currentPaper={currentPaper}
          paperAttempts={paperAttempts}
          savedSession={savedSession}
          posMarks={posMarks}
          negMarks={negMarks}
          unkMarks={unkMarks}
          msqPolicy={msqPolicy}
          interfaceMode={interfaceMode}
          onChangeInterfaceMode={setInterfaceMode}
          timerMode={timerMode}
          onChangeTimerMode={setTimerMode}
          customMinutes={customMinutes}
          onChangeCustomMinutes={setCustomMinutes}
          shuffleOptions={shuffleOptions}
          onChangeShuffleOptions={setShuffleOptions}
          latestAttempt={latestAttempt}
          wrongOrPartialNumsFromLatest={wrongOrPartialNumsFromLatest}
          unattemptedNumsFromLatest={unattemptedNumsFromLatest}
          onOpenHistoryModal={() => setShowHistoryModal(true)}
          onOpenPsychometricModal={() => setShowPsychometricModal(true)}
          onDiscardSavedSession={() => {
            ExamStore.saveActiveSession(currentPaper.metadata.id, null);
            setSavedSession(null);
          }}
          onResumeSession={handleResumeSession}
          onStartNewTest={handleStartNewTest}
        />
      </div>
    );
  }

  if (stage === 'RESULTS' && lastSubmittedRecord) {
    return (
      <>
        {renderModals()}
        <StudentResultsScreen
          currentPaper={currentPaper}
          allPapers={allPapers || [currentPaper]}
          examMode={examMode}
          upscProfileState={upscProfileState}
          onToggleUpscBookmark={onToggleUpscBookmark}
          onToggleUpscMistakeResolved={onToggleUpscMistakeResolved}
          lastSubmittedRecord={lastSubmittedRecord}
          activeSubsetNums={activeSubsetNums}
          activeQuestions={activeQuestions}
          answers={answers}
          markedForReview={markedForReview}
          questionTimes={questionTimes}
          posMarks={posMarks}
          negMarks={negMarks}
          unkMarks={unkMarks}
          msqPolicy={msqPolicy}
          pacingSummary={pacingSummary}
          paperAttemptsCount={paperAttempts.length}
          resultsSubTab={resultsSubTab}
          onChangeResultsSubTab={setResultsSubTab}
          reviewFilter={reviewFilter}
          onChangeReviewFilter={setReviewFilter}
          getDisplayOptionOrder={getDisplayOptionOrder}
          onStartNewTest={handleStartNewTest}
          onReturnToOverview={() => navigateStage('OVERVIEW', true)}
          onOpenHistoryModal={() => setShowHistoryModal(true)}
          onOpenPsychometricModal={() => setShowPsychometricModal(true)}
        />
      </>
    );
  }

  return (
    <StudentActiveExamScreen
      currentPaper={currentPaper}
      activeQuestions={activeQuestions}
      currentIndex={currentIndex}
      currentQuestion={currentQuestion}
      answers={answers}
      markedForReview={markedForReview}
      visited={visited}
      interfaceMode={interfaceMode}
      timerMode={timerMode}
      timeLeftSeconds={timeLeftSeconds}
      elapsedSeconds={elapsedSeconds}
      targetDurationSeconds={targetDurationSeconds}
      countdownOverlay={countdownOverlay}
      localFontBias={localFontBias}
      paletteOpen={paletteOpen}
      showSubmitModal={showSubmitModal}
      posMarks={posMarks}
      negMarks={negMarks}
      bookmarkedQuestionKeys={upscProfileState?.bookmarkedQuestionKeys}
      onToggleUpscBookmark={onToggleUpscBookmark}
      getDisplayOptionOrder={getDisplayOptionOrder}
      onSkipCountdown={() => setCountdownOverlay(0)}
      onChangeLocalFontBias={setLocalFontBias}
      onToggleInterfaceMode={() =>
        setInterfaceMode((m) => (m === 'TCS_ION_CBT' ? 'SCROLLABLE_PAPER' : 'TCS_ION_CBT'))
      }
      onTogglePaletteOpen={(open) => setPaletteOpen((o) => (open !== undefined ? open : !o))}
      onPauseToOverview={() => navigateStage('OVERVIEW', true)}
      onOpenSubmitModal={() => setShowSubmitModal(true)}
      onCloseSubmitModal={() => setShowSubmitModal(false)}
      onSelectIndex={setCurrentIndex}
      onToggleMarkForReview={(qNum) =>
        setMarkedForReview((prev) => ({ ...prev, [qNum]: !prev[qNum] }))
      }
      onSelectChoice={handleSelectChoice}
      onClearResponse={handleClearResponse}
      onMarkAndNext={handleMarkAndNext}
      onSaveAndNext={handleSaveAndNext}
      onFinalSubmit={handleFinalSubmit}
    />
  );
};

export default StudentPortalTab;
