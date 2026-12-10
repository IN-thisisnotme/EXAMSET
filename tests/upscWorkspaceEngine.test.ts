import test from 'node:test';
import assert from 'node:assert/strict';

import {
  assembleCustomUpscPaper,
  assembleDueAgainUpscPaper,
  buildCustomUpscCandidatePool,
  buildDueAgainQueue,
  buildSyllabusModuleSummaries,
  buildUpscQuestionKey,
  classifyPaperTarget,
  classifyUpscSubject,
  computePrelimsAnalytics,
  computePrelimsCountdown,
  computeSecondThoughtSummary,
  extractPyqItems,
  findRelatedSameConceptQuestions,
  parseStructuredSolution,
} from '../src/utils/upscWorkspaceEngine';
import { parseStatementQuestion } from '../src/utils/questionFormatter';
import {
  createDefaultUpscProfileState,
  getSecondThoughtOutcome,
  UPSC_PRELIMS_SUBJECTS,
  type SecondThoughtEntry,
  type UpscProfileState,
} from '../src/types/upsc';
import type { AttemptRecord, QuestionItem, QuestionPaper } from '../src/types/exam';
import type { StudyNoteRecord } from '../src/types/phase4';
import {
  createDefaultDocumentViewerPrefs,
  type StudyDocumentRecord,
} from '../src/types/studyDocs';

function makeQ(num: number, text: string, correctAnswer = 'A', explanation = ''): QuestionItem {
  return {
    id: `q-${num}`,
    num,
    question: text,
    options: { a: '1 only', b: '2 only', c: 'Both 1 and 2', d: 'Neither 1 nor 2' },
    correctAnswer,
    explanation,
  };
}

function makePaper(
  id: string,
  title: string,
  subject: string,
  questions: QuestionItem[],
  markingScheme: 'CUSTOM' | 'UPSC_GS_I' | 'UPSC_CSAT_II' = 'UPSC_GS_I'
): QuestionPaper {
  return {
    metadata: {
      id,
      title,
      subject,
      topic: subject,
      setNumber: '01',
      targetExam: 'UPSC CSE',
      markingScheme,
      positiveMarks: markingScheme === 'UPSC_CSAT_II' ? 2.5 : 2,
      negativeMarks: markingScheme === 'UPSC_CSAT_II' ? 5 / 6 : 2 / 3,
      unattendedMarks: 0,
      durationMinutes: 120,
      createdAt: 1_700_000_000_000,
    },
    questions,
  };
}

test('UPSC Prelims countdown resolves last Sunday of May accurately', () => {
  // May 2026: May 31, 2026 is Sunday
  const may2026 = computePrelimsCountdown(2026, new Date(2026, 4, 1, 9, 30, 0).getTime());
  assert.equal(may2026.targetYear, 2026);
  assert.equal(may2026.daysRemaining, 30);
  assert.equal(may2026.isPast, false);

  // Past target clamps remaining days to 0 and marks isPast=true
  const after2026 = computePrelimsCountdown(2026, new Date(2026, 5, 10, 9, 30, 0).getTime());
  assert.equal(after2026.daysRemaining, 0);
  assert.equal(after2026.isPast, true);
});

test('11 UPSC Prelims subjects classify GS I and CSAT II domains cleanly', () => {
  assert.equal(UPSC_PRELIMS_SUBJECTS.length, 11);
  assert.equal(classifyPaperTarget('CSAT Paper II Comprehension Set', '', '', '', '').trim(), 'CSAT_PAPER_II');
  assert.equal(classifyPaperTarget('GS Mock 1', '', '', '', 'UPSC_GS_I'), 'GS_PAPER_I');

  const polity = classifyUpscSubject('Parliament Fundamental Rights Article 21 DPSP', 'GS_PAPER_I');
  assert.equal(polity.id, 'polity');

  const quant = classifyUpscSubject('Number System remainder permutation probability', 'CSAT_PAPER_II');
  assert.equal(quant.id, 'csat_quant');
});

test('extractPyqItems, findRelatedSameConceptQuestions and buildCustomUpscCandidatePool respect user state', () => {
  const q1 = makeQ(
    1,
    'Consider the following statements regarding Fundamental Rights and Constitutional Remedies:\n1. Article 32 guarantees writ jurisdiction.\n2. Article 226 empowers High Courts.\nWhich of the statements given above is/are correct?',
    'C',
    'Concept: Fundamental Rights writ jurisdiction protects constitutional remedies.\nOption-by-Option:\n(A) Incomplete.\n(C) Both statements are accurate.\nRemember: Article 32 is the heart and soul.'
  );
  const q2 = makeQ(
    2,
    'With reference to RBI Monetary Policy Committee and repo rate, consider inflation targets.',
    'A',
    'RBI sets repo rate under flexible inflation framework.'
  );
  const qRelated = makeQ(
    1,
    'Which of the following Constitutional Remedies and Writ Jurisdiction provisions apply to High Courts under Article 226?',
    'B',
    'Fundamental Rights remedies include habeas corpus under Article 32 and Article 226.'
  );

  const p1 = makePaper('pyq-2023', 'UPSC Prelims PYQ 2023', 'Indian Polity & Governance', [q1, q2]);
  const p2 = makePaper('mock-polity', 'Polity Topical Set', 'Indian Polity & Governance', [qRelated]);

  const q1Key = buildUpscQuestionKey(q1.question);
  const q2Key = buildUpscQuestionKey(q2.question);

  const profile: UpscProfileState = {
    ...createDefaultUpscProfileState(),
    bookmarkedQuestionKeys: [q1Key],
    resolvedMistakeKeys: [],
  };

  const pyqItems = extractPyqItems([p1, p2], profile, true);
  assert.equal(pyqItems.length, 2);
  assert.equal(pyqItems[0].year, 2023);
  assert.equal(pyqItems[0].isBookmarked, true);

  const related = findRelatedSameConceptQuestions(q1, [p1, p2], 6);
  assert.equal(related.length, 1);
  assert.equal(related[0].paperId, 'mock-polity');

  const attempt: AttemptRecord = {
    id: 'att-1',
    paperId: 'pyq-2023',
    paperTitle: p1.metadata.title,
    subject: p1.metadata.subject,
    rollNumber: '001',
    bookletNumber: '001',
    bookletCode: '01',
    score: 0,
    maxScore: 4,
    correctCount: 0,
    partialCount: 0,
    incorrectCount: 1,
    unansweredCount: 1,
    accuracyPercent: 0,
    timeSpentSeconds: 60,
    positiveMarks: 2,
    negativeMarks: 2 / 3,
    unattendedMarks: 0,
    markingScheme: 'UPSC_GS_I',
    msqScoringPolicy: 'ALL_OR_NOTHING',
    submittedAnswers: { 1: 'A' }, // wrong on q1; q2 skipped
    questionTimes: {},
    submittedAt: 1_700_000_010_000,
  };

  const mistakePool = buildCustomUpscCandidatePool([p1, p2], [attempt], profile, {
    paperTarget: 'GS_PAPER_I',
    goal: 'REVISE_MISTAKES',
    subjectId: 'ALL',
    topic: 'ALL',
    questionCount: 15,
    timed: true,
    durationMinutes: 20,
    shuffleOptions: false,
  });
  assert.equal(mistakePool.length, 1);
  assert.equal(buildUpscQuestionKey(mistakePool[0].question), q1Key);

  // Marking q1 as resolved ("I understand this now") removes it from REVISE_MISTAKES pool
  const resolvedPool = buildCustomUpscCandidatePool(
    [p1, p2],
    [attempt],
    { ...profile, resolvedMistakeKeys: [q1Key] },
    {
      paperTarget: 'GS_PAPER_I',
      goal: 'REVISE_MISTAKES',
      subjectId: 'ALL',
      topic: 'ALL',
      questionCount: 15,
      timed: true,
      durationMinutes: 20,
      shuffleOptions: false,
    }
  );
  assert.equal(resolvedPool.length, 0);

  // Custom CSAT II paper assembly preserves +2.5 and -5/6
  const csatPaper = makePaper('csat-1', 'CSAT Number System', 'CSAT Quant', [makeQ(1, 'Number system divisibility remainder puzzle')], 'UPSC_CSAT_II');
  const builtCsat = assembleCustomUpscPaper([csatPaper], [], profile, {
    paperTarget: 'CSAT_PAPER_II',
    goal: 'QUICK_PRACTICE',
    subjectId: 'ALL',
    topic: 'ALL',
    questionCount: 15,
    timed: true,
    durationMinutes: 30,
    shuffleOptions: true,
  });
  assert.equal(builtCsat.metadata.markingScheme, 'UPSC_CSAT_II');
  assert.equal(builtCsat.metadata.positiveMarks, 2.5);
  assert.ok(Math.abs((builtCsat.metadata.negativeMarks || 0) - 5 / 6) < 1e-9);
  assert.notEqual(q1Key, q2Key);
});

test('parseStructuredSolution, parseStatementQuestion and syllabus summaries handle real user assets', () => {
  const stmt = parseStatementQuestion(
    'Consider the following statements:\n1. Ganga originates at Gangotri.\n2. Brahmaputra enters India in Arunachal Pradesh.\nWhich of the statements given above is/are correct?'
  );
  assert.ok(stmt);
  assert.equal(stmt.statements.length, 2);
  assert.equal(stmt.statements[0].label, '1');
  assert.match(stmt.leadOut || '', /Which of the statements/);

  const structured = parseStructuredSolution(
    'Core Principle: Himalayan river systems are perennial.\nOption-by-Option:\n(A) Only statement 1.\n(C) Both 1 and 2 are right.\nRemember: Namcha Barwa marks the eastern syntaxial bend.',
    'C'
  );
  assert.match(structured.concept, /Himalayan river systems/);
  assert.match(structured.optionByOption, /\(C\) Both 1 and 2/);
  assert.match(structured.remember, /Namcha Barwa/);

  const notes: StudyNoteRecord[] = [
    {
      id: 'n1',
      title: 'Constitution Schedules Summary',
      subject: 'Polity',
      course: 'GS II',
      sourceAi: 'Notes',
      rawContent: 'Schedule 1 through 12 of Constitution of India',
      folderId: 'default',
      collectionType: 'ONE_LINERS',
      customLabel: '',
      formatRule: { mode: 'AUTO', splitMode: 'LINE', customDelimiter: '', trimWhitespace: true, ignoreBlankLines: true },
      bookmarkedIndices: [],
      srsStates: {},
      createdAt: 1,
      updatedAt: 1,
    },
  ];
  const docs: StudyDocumentRecord[] = [
    {
      id: 'd1',
      title: 'NCERT Class 11 River Drainage Map.pdf',
      mimeType: 'application/pdf',
      sha256Hash: 'abc',
      byteSize: 1024,
      pageCount: 12,
      storageRef: 'd1.pdf',
      linkedSubject: 'Geography',
      lastOpenedPage: 0,
      bookmarks: [],
      readingScrollOffset: 0,
      viewerPrefs: createDefaultDocumentViewerPrefs(),
      createdAt: 1,
      updatedAt: 1,
    },
  ];
  const modules = buildSyllabusModuleSummaries([], notes, docs);
  const ncert = modules.find((m) => m.moduleId === 'NCERT_6_12');
  const maps = modules.find((m) => m.moduleId === 'MAPS_RIVERS');
  const constitution = modules.find((m) => m.moduleId === 'CONSTITUTION_INDIA');
  assert.equal(ncert?.matchingDocs.length, 1);
  assert.equal(maps?.matchingDocs.length, 1);
  assert.equal(constitution?.matchingNotes.length, 1);
});

test('computePrelimsAnalytics, Second Thoughts outcomes, and buildDueAgainQueue compute strictly from imported data', () => {
  const qPol22 = makeQ(
    1,
    'Consider Constitutional Remedies and Writ Jurisdiction under Article 32.',
    'C',
    'Fundamental rights remedies protect citizens.'
  );
  const qPol23 = makeQ(
    1,
    'Evaluate Writ Jurisdiction and Constitutional Remedies of Supreme Court under Article 32.',
    'A',
    'Judicial review safeguards constitution.'
  );
  const qCsat23 = makeQ(
    2,
    'Permutation probability remainder quantitative aptitude puzzle.',
    'B',
    'Count sample space cleanly.'
  );

  const p22 = makePaper('pyq-2022', 'UPSC Prelims PYQ 2022', 'Indian Polity & Governance', [qPol22], 'UPSC_GS_I');
  const p23 = makePaper('pyq-2023', 'UPSC Prelims PYQ 2023', 'Indian Polity & Governance', [qPol23], 'UPSC_GS_I');
  const pCsat = makePaper('pyq-csat-2023', 'UPSC Prelims PYQ 2023 CSAT', 'CSAT Quant', [qCsat23], 'UPSC_CSAT_II');

  const key22 = buildUpscQuestionKey(qPol22.question);
  const keyCsat = buildUpscQuestionKey(qCsat23.question);

  const stEntries: SecondThoughtEntry[] = [
    { questionNum: 1, initialAnswer: 'A', finalAnswer: 'C', initialWasCorrect: false, finalIsCorrect: true, changedAt: 100 },
    { questionNum: 2, initialAnswer: 'B', finalAnswer: 'D', initialWasCorrect: true, finalIsCorrect: false, changedAt: 101 },
    { questionNum: 3, initialAnswer: 'A', finalAnswer: 'D', initialWasCorrect: false, finalIsCorrect: false, changedAt: 102 },
  ];
  assert.equal(getSecondThoughtOutcome(stEntries[0]), 'HELPED');
  assert.equal(getSecondThoughtOutcome(stEntries[1]), 'HURT');
  assert.equal(getSecondThoughtOutcome(stEntries[2]), 'NEUTRAL');

  const stSummary = computeSecondThoughtSummary(stEntries);
  assert.equal(stSummary.totalChanges, 3);
  assert.equal(stSummary.helpedCount, 1);
  assert.equal(stSummary.hurtCount, 1);
  assert.equal(stSummary.neutralCount, 1);
  assert.equal(stSummary.netDeltaCount, 0);

  const profile: UpscProfileState = {
    ...createDefaultUpscProfileState(),
    bookmarkedQuestionKeys: [key22, keyCsat],
    secondThoughtsByAttemptKey: { 'att-1': stEntries },
  };

  const attWrong: AttemptRecord = {
    id: 'att-1',
    paperId: 'pyq-2022',
    paperTitle: p22.metadata.title,
    subject: p22.metadata.subject,
    rollNumber: '001',
    bookletNumber: '001',
    bookletCode: '01',
    score: 0,
    maxScore: 2,
    correctCount: 0,
    partialCount: 0,
    incorrectCount: 1,
    unansweredCount: 0,
    accuracyPercent: 0,
    timeSpentSeconds: 30,
    positiveMarks: 2,
    negativeMarks: 2 / 3,
    unattendedMarks: 0,
    markingScheme: 'UPSC_GS_I',
    msqScoringPolicy: 'ALL_OR_NOTHING',
    submittedAnswers: { 1: 'A' },
    questionTimes: {},
    submittedAt: 2000,
  };

  const analytics = computePrelimsAnalytics([p22, p23, pCsat], [attWrong], profile);
  assert.equal(analytics.totalIndexedQuestions, 3);
  assert.equal(analytics.pyqQuestionsCount, 3);
  assert.equal(analytics.yearlyTrends.length, 2);
  const trend23 = analytics.yearlyTrends.find((t) => t.year === 2023);
  assert.equal(trend23?.gsCount, 1);
  assert.equal(trend23?.csatCount, 1);
  assert.ok(analytics.repeatConcepts.some((c) => c.concept === 'remedies' && c.frequency >= 2));
  assert.equal(analytics.secondThoughtSummary.totalChanges, 3);

  const due = buildDueAgainQueue([p22, p23, pCsat], [attWrong], profile);
  assert.equal(due.length, 2);
  assert.equal(due[0].reason, 'BOTH');
  assert.equal(due[0].questionKey, key22);
  assert.equal(due[1].reason, 'BOOKMARKED');
  assert.equal(due[1].questionKey, keyCsat);

  const resolvedQueue = buildDueAgainQueue([p22, p23, pCsat], [attWrong], {
    ...profile,
    resolvedMistakeKeys: [key22],
  });
  assert.equal(resolvedQueue.find((d) => d.questionKey === key22)?.reason, 'BOOKMARKED');

  const drillPaper = assembleDueAgainUpscPaper(due);
  assert.equal(drillPaper.questions.length, 2);
  assert.equal(drillPaper.metadata.setNumber, 'UPSC-DUE');
});
