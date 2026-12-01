import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import type { MsqScoringPolicy, QuestionItem } from '../src/types/exam';
import type {
  FlashcardSrsState,
  SrsRating,
  VocabularyDeck,
  VocabularyEntry,
  VocabularyEntryFolderLink,
} from '../src/types/phase4';
import {
  DEFAULT_BRAIN_LAB_SETTINGS,
  DEFAULT_POMODORO_CONFIG,
  EMPTY_BRAIN_LAB_STATS,
} from '../src/types/phase5';
import { DEFAULT_DICTATION_CONFIG, DEFAULT_KNOWLEDGE_RULE } from '../src/types/phase4';
import { AnswerKeyMatcher } from '../src/utils/answerKeyMatcher';
import { SpacedRepetitionEngine } from '../src/utils/spacedRepetitionEngine';
import { StudyNoteParser } from '../src/utils/studyNoteParser';
import { VocabularyCategorizationEngine } from '../src/utils/vocabularyCategorizationEngine';
import { ensureFolderPath } from '../src/utils/vocabularyFolderTree';
import { extractVocabTags, MIN_SUBFOLDER_WORDS_THRESHOLD } from '../src/utils/vocabularyFolderUtils';
import {
  applyVaultRestoreToState,
  buildAndroidZipVaultArchive,
  buildVaultArchive,
  inspectVaultArchiveBytes,
  inspectVaultArchiveText,
  type WorkspaceBackupState,
} from '../src/utils/vaultArchiveEngine';

interface GoldenFixture {
  answerKeyCases: {
    singleChoice: {
      num: number;
      question: string;
      options: { a: string; b: string; c: string; d: string };
      correctAnswer: string;
      questionType: QuestionItem['questionType'];
      positiveMarks: number;
      negativeMarks: number;
      unattendedMarks: number;
      expectedIsMultiSelect: boolean;
      evaluations: Array<{
        userAnswer: string;
        policy: MsqScoringPolicy;
        neutralized: boolean;
        expectedStatus: string;
        expectedMarks: number;
      }>;
    };
    upscStatementSingleChoice: {
      num: number;
      question: string;
      options: { a: string; b: string; c: string; d: string };
      correctAnswer: string;
      expectedIsMultiSelect: boolean;
    };
    multiSelect: {
      num: number;
      question: string;
      options: { a: string; b: string; c: string; d: string };
      correctAnswer: string;
      questionType: QuestionItem['questionType'];
      positiveMarks: number;
      negativeMarks: number;
      unattendedMarks: number;
      expectedNormalizedKey: string;
      expectedIsMultiSelect: boolean;
      evaluations: Array<{
        userAnswer: string;
        policy: MsqScoringPolicy;
        expectedStatus: string;
        expectedMarks: number;
      }>;
    };
  };
  srsCases: {
    baseNowMillis: number;
    dayMillis: number;
    goodChain: Array<{
      atOffsetDays: number;
      rating: SrsRating;
      expectedReps: number;
      expectedIntervalDays: number;
      expectedEase: number;
      expectedMastered: boolean;
    }>;
    againFromLowEase: {
      initial: {
        blockIndex: number;
        repetitions: number;
        easeFactor: number;
        intervalDays: number;
        lapses: number;
        reviewCount: number;
        correctCount: number;
      };
      expected: {
        repetitions: number;
        intervalDays: number;
        lapses: number;
        easeFactor: number;
        dueAtOffsetMillis: number;
        reviewCount: number;
        correctCount: number;
      };
    };
    hardInitial: { expectedReps: number; expectedIntervalDays: number; expectedEase: number };
    easyInitial: { expectedReps: number; expectedIntervalDays: number; expectedEase: number };
    formatIntervalSamples: Array<{ intervalDays: number; rating: SrsRating; expected: string }>;
  };
  studyNoteCases: {
    markdownSample: string;
    expectedHeadingText: string;
    expectedHeadingLevel: number;
    expectedOneLinerCount: number;
    expectedCalloutCount: number;
    expectedTableCount: number;
    backwardsRaw: string;
    expectedBackwardsSubstring: string;
  };
  vocabConsolidationCases: {
    language: string;
    minWordsThreshold: number;
    keptFolderPath: string;
    keptWordPrefix: string;
    keptWordCount: number;
    microFolderPath: string;
    microWords: Array<{ id: string; word: string; existingTags: string[] }>;
    rootOnlyFolderPath: string;
    rootOnlyWord: { id: string; word: string };
    expectedConsolidatedFoldersCount: number;
    expectedTaggedEntriesCount: number;
    expectedRemainingFolderNames: string[];
    expectedWhisperTags: string[];
  };
  vaultContractCase: {
    nowMillis: number;
    courseName: string;
    courseSubjects: string[];
    paper: { title: string; subject: string; topic: string; setNumber: string; exam: string; rawText: string };
    studyNote: {
      syncUid: string;
      title: string;
      subject: string;
      rawContent: string;
      bookmarkedIndices: number[];
      masteredIndices: number[];
    };
    countdown: {
      id: string;
      title: string;
      targetDateStr: string;
      targetTimeStr: string;
      timezoneMode: 'LOCAL' | 'GMT';
      alertEnabled: boolean;
      alertLeadMinutes: number;
      alertMessage: string;
      vibrateOnAlert: boolean;
      alertSoundEnabled: boolean;
      alertAtZero: boolean;
    };
  };
}

const GOLDEN_PATH = path.resolve('app/src/test/resources/golden/examset_golden_v1.json');
const GOLDEN: GoldenFixture = JSON.parse(fs.readFileSync(GOLDEN_PATH, 'utf8'));

test('golden parity: AnswerKeyMatcher matches Android MCQ, UPSC statement, and MSQ scoring', () => {
  const { singleChoice, upscStatementSingleChoice, multiSelect } = GOLDEN.answerKeyCases;

  const singleQ: QuestionItem = {
    id: 'g-q1',
    num: singleChoice.num,
    question: singleChoice.question,
    questionType: 'factual',
    options: singleChoice.options,
    correctAnswer: singleChoice.correctAnswer,
    explanation: null,
  };
  assert.equal(AnswerKeyMatcher.isMultiSelect(singleQ), singleChoice.expectedIsMultiSelect);

  for (const ev of singleChoice.evaluations) {
    const res = AnswerKeyMatcher.scoreQuestion(
      { ...singleQ, isNeutralized: ev.neutralized },
      ev.userAnswer,
      singleChoice.positiveMarks,
      singleChoice.negativeMarks,
      singleChoice.unattendedMarks,
      ev.policy
    );
    assert.equal(res.status, ev.expectedStatus);
    assert.ok(Math.abs(res.marks - ev.expectedMarks) < 0.001);
  }

  const upscQ: QuestionItem = {
    id: 'g-q2',
    num: upscStatementSingleChoice.num,
    question: upscStatementSingleChoice.question,
    questionType: 'statement',
    options: upscStatementSingleChoice.options,
    correctAnswer: upscStatementSingleChoice.correctAnswer,
    explanation: null,
  };
  assert.equal(AnswerKeyMatcher.isMultiSelect(upscQ), upscStatementSingleChoice.expectedIsMultiSelect);

  const msqQ: QuestionItem = {
    id: 'g-q3',
    num: multiSelect.num,
    question: multiSelect.question,
    questionType: 'multiple-select',
    options: multiSelect.options,
    correctAnswer: multiSelect.correctAnswer,
    explanation: null,
  };
  assert.equal(AnswerKeyMatcher.isMultiSelect(msqQ), multiSelect.expectedIsMultiSelect);
  assert.equal(AnswerKeyMatcher.normalizeKey('d, a, c'), multiSelect.expectedNormalizedKey);

  for (const ev of multiSelect.evaluations) {
    const res = AnswerKeyMatcher.scoreQuestion(
      msqQ,
      ev.userAnswer,
      multiSelect.positiveMarks,
      multiSelect.negativeMarks,
      multiSelect.unattendedMarks,
      ev.policy
    );
    assert.equal(res.status, ev.expectedStatus);
    assert.ok(Math.abs(res.marks - ev.expectedMarks) < 0.001);
  }
});

test('golden parity: SpacedRepetitionEngine matches Android SM-2 progression and interval formatting', () => {
  const srs = GOLDEN.srsCases;
  const t0 = srs.baseNowMillis;

  let cur: FlashcardSrsState | null = null;
  for (const step of srs.goodChain) {
    const at = t0 + step.atOffsetDays * srs.dayMillis;
    cur = SpacedRepetitionEngine.computeNextState(cur, 1, step.rating, at);
    assert.equal(cur.repetitions, step.expectedReps);
    assert.equal(cur.intervalDays, step.expectedIntervalDays);
    assert.ok(Math.abs(cur.easeFactor - step.expectedEase) < 0.001);
    assert.equal(SpacedRepetitionEngine.isMasteredBySrs(cur), step.expectedMastered);
  }

  const init = srs.againFromLowEase.initial;
  const exp = srs.againFromLowEase.expected;
  const lowEase: FlashcardSrsState = {
    ...init,
    dueAtMillis: t0,
    lastReviewedAtMillis: t0 - srs.dayMillis,
  };
  const missed = SpacedRepetitionEngine.computeNextState(lowEase, init.blockIndex, 'AGAIN', t0);
  assert.equal(missed.repetitions, exp.repetitions);
  assert.equal(missed.intervalDays, exp.intervalDays);
  assert.equal(missed.lapses, exp.lapses);
  assert.ok(Math.abs(missed.easeFactor - exp.easeFactor) < 0.001);
  assert.equal(missed.dueAtMillis, t0 + exp.dueAtOffsetMillis);
  assert.equal(missed.reviewCount, exp.reviewCount);
  assert.equal(missed.correctCount, exp.correctCount);

  const hardState = SpacedRepetitionEngine.computeNextState(null, 0, 'HARD', t0);
  assert.equal(hardState.repetitions, srs.hardInitial.expectedReps);
  assert.equal(hardState.intervalDays, srs.hardInitial.expectedIntervalDays);
  assert.ok(Math.abs(hardState.easeFactor - srs.hardInitial.expectedEase) < 0.001);

  const easyState = SpacedRepetitionEngine.computeNextState(null, 0, 'EASY', t0);
  assert.equal(easyState.repetitions, srs.easyInitial.expectedReps);
  assert.equal(easyState.intervalDays, srs.easyInitial.expectedIntervalDays);
  assert.ok(Math.abs(easyState.easeFactor - srs.easyInitial.expectedEase) < 0.001);

  for (const sample of srs.formatIntervalSamples) {
    assert.equal(
      SpacedRepetitionEngine.formatInterval(sample.intervalDays, sample.rating),
      sample.expected
    );
  }
});

test('golden parity: StudyNoteParser matches Android block counts and transform output', () => {
  const sn = GOLDEN.studyNoteCases;
  const blocks = StudyNoteParser.parseBlocks(sn.markdownSample, {
    ...DEFAULT_KNOWLEDGE_RULE,
    collectionType: 'ONE_LINERS',
  });
  const heading = blocks.find((b) => b.kind === 'heading');
  assert.ok(heading && heading.kind === 'heading');
  assert.equal(heading.text, sn.expectedHeadingText);
  assert.equal(heading.level, sn.expectedHeadingLevel);
  assert.equal(blocks.filter((b) => b.kind === 'one_liner').length, sn.expectedOneLinerCount);
  assert.equal(blocks.filter((b) => b.kind === 'callout').length, sn.expectedCalloutCount);
  assert.equal(blocks.filter((b) => b.kind === 'table').length, sn.expectedTableCount);

  const fixed = StudyNoteParser.applyTransform(sn.backwardsRaw, 'FIX_BACKWARDS_CHATGPT');
  assert.ok(fixed.includes(sn.expectedBackwardsSubstring));
});

test('golden parity: VocabularyCategorizationEngine consolidation matches Android folder & tag rules', () => {
  const vc = GOLDEN.vocabConsolidationCases;
  assert.equal(MIN_SUBFOLDER_WORDS_THRESHOLD, vc.minWordsThreshold);

  const r1 = ensureFolderPath(vc.language, vc.keptFolderPath, [])!;
  const r2 = ensureFolderPath(vc.language, vc.microFolderPath, r1.folders)!;
  const r3 = ensureFolderPath(vc.language, vc.rootOnlyFolderPath, r2.folders)!;

  const entries: VocabularyEntry[] = [];
  const links: VocabularyEntryFolderLink[] = [];

  for (let i = 0; i < vc.keptWordCount; i++) {
    const id = `gk-${i}`;
    entries.push({
      id,
      word: `${vc.keptWordPrefix}${i}`,
      pronunciation: '',
      partOfSpeech: 'Noun',
      levelCode: 'A1',
      customLevelLabel: '',
      language: vc.language,
      languageVariant: 'UK',
      translationLanguage: '',
      meaning: `Meaning ${i}`,
      translation: '',
      examples: [],
      synonyms: [],
      antonyms: [],
      collocations: [],
      usageNote: '',
      isBookmarked: false,
      createdAt: 1_700_000_000_000,
      updatedAt: 1_700_000_000_000,
    });
    links.push({
      entryId: id,
      folderId: r1.targetFolder.id,
      isPrimary: true,
      assignedAt: 1_700_000_000_000,
    });
  }

  for (const w of vc.microWords) {
    entries.push({
      id: w.id,
      word: w.word,
      pronunciation: '',
      partOfSpeech: 'Verb',
      levelCode: 'A1',
      customLevelLabel: '',
      language: vc.language,
      languageVariant: 'UK',
      translationLanguage: '',
      meaning: `Meaning of ${w.word}`,
      translation: '',
      examples: [],
      synonyms: [],
      antonyms: [],
      collocations: [],
      usageNote: '',
      isBookmarked: false,
      ...(w.existingTags.length > 0
        ? { glossaryDetails: { attributes: { tags: w.existingTags.join(', ') } } }
        : {}),
      createdAt: 1_700_000_000_000,
      updatedAt: 1_700_000_000_000,
    });
    links.push({
      entryId: w.id,
      folderId: r2.targetFolder.id,
      isPrimary: true,
      assignedAt: 1_700_000_000_000,
    });
  }

  entries.push({
    id: vc.rootOnlyWord.id,
    word: vc.rootOnlyWord.word,
    pronunciation: '',
    partOfSpeech: 'Noun',
    levelCode: 'B2',
    customLevelLabel: '',
    language: vc.language,
    languageVariant: 'UK',
    translationLanguage: '',
    meaning: 'State of being alone',
    translation: '',
    examples: [],
    synonyms: [],
    antonyms: [],
    collocations: [],
    usageNote: '',
    isBookmarked: false,
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  });
  links.push({
    entryId: vc.rootOnlyWord.id,
    folderId: r3.targetFolder.id,
    isPrimary: true,
    assignedAt: 1_700_000_000_000,
  });

  const deck: VocabularyDeck = {
    id: 'deck-golden',
    title: 'Golden English',
    language: vc.language,
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries,
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const outcome = VocabularyCategorizationEngine.consolidateMicroFoldersToTags({
    language: vc.language,
    decks: [deck],
    folders: r3.folders,
    links,
    nowMillis: 1_700_020_000_000,
  });

  assert.equal(outcome.consolidatedFoldersCount, vc.expectedConsolidatedFoldersCount);
  assert.equal(outcome.taggedEntriesCount, vc.expectedTaggedEntriesCount);

  const remainingNames = new Set(outcome.updatedFolders.map((f) => f.name));
  assert.deepEqual(remainingNames, new Set(vc.expectedRemainingFolderNames));

  const whisper = outcome.updatedDecks[0].entries.find((e) => e.id === 'gw-whisper')!;
  assert.deepEqual(extractVocabTags(whisper.glossaryDetails), vc.expectedWhisperTags);
});

test('golden parity: Vault v5 JSON and Android ZIP contracts match shared schema & tamper checks', async () => {
  const v = GOLDEN.vaultContractCase;
  const vocabRes = ensureFolderPath('English', 'Polity > Parliament', [])!;
  const state: WorkspaceBackupState = {
    papers: [
      {
        metadata: {
          id: 'golden-paper-1',
          title: v.paper.title,
          subject: v.paper.subject,
          topic: v.paper.topic,
          setNumber: v.paper.setNumber,
          targetExam: v.paper.exam,
          folderId: 'default',
          createdAt: 1_700_000_000_000,
        },
        questions: [
          {
            id: 'q1',
            num: 1,
            question: 'Quorum in Lok Sabha?',
            options: { a: '1/10th', b: '1/5th', c: '1/3rd', d: 'Half' },
            correctAnswer: 'A',
            explanation: 'Article 100(3).',
          },
        ],
      },
    ],
    folders: [
      {
        id: 'default',
        name: 'My Question Papers',
        color: '#177E89',
        parentId: null,
        createdAt: 1_700_000_000_000,
      },
    ],
    attempts: [],
    activeSessions: {},
    countdowns: [
      {
        id: v.countdown.id,
        title: v.countdown.title,
        targetDateIso: v.countdown.targetDateStr,
        examType: 'UPSC',
        isPinned: true,
        color: '#0D9488',
        targetTime: v.countdown.targetTimeStr,
        timezoneMode: v.countdown.timezoneMode,
        alertEnabled: v.countdown.alertEnabled,
        alertLeadMinutes: v.countdown.alertLeadMinutes,
        alertMessage: v.countdown.alertMessage,
        vibrateOnAlert: v.countdown.vibrateOnAlert,
        alertSoundEnabled: v.countdown.alertSoundEnabled,
        alertAtZero: v.countdown.alertAtZero,
      },
    ],
    studyNotes: [
      {
        id: v.studyNote.syncUid,
        title: v.studyNote.title,
        subject: v.studyNote.subject,
        course: v.courseName,
        sourceAi: 'Custom',
        rawContent: v.studyNote.rawContent,
        folderId: 'default',
        collectionType: 'ONE_LINERS',
        customLabel: '',
        formatRule: DEFAULT_KNOWLEDGE_RULE,
        bookmarkedIndices: v.studyNote.bookmarkedIndices,
        masteredIndices: v.studyNote.masteredIndices,
        srsStates: {},
        createdAt: 1_700_000_000_000,
        updatedAt: 1_700_000_000_000,
      },
    ],
    knowledgeCourses: { [v.courseName]: v.courseSubjects },
    vocabDecks: [],
    vocabFolders: vocabRes.folders,
    vocabEntryFolderLinks: [],
    vocabCategorizationExclusions: [
      {
        id: 'golden-ex-1',
        entryId: 'w-unused',
        language: 'English',
        wordKey: 'whereas',
        word: 'Whereas',
        reason: 'Conjunction',
        discardedAt: 1_700_000_000_000,
        recheckCount: 1,
      },
    ],
    vocabSrs: {},
    englishVariant: 'IN',
    headwordInbox: [],
    dismissedHeadwords: [],
    wotdStates: {},
    promptPresets: [],
    dictationConfig: DEFAULT_DICTATION_CONFIG,
    studyTodos: [],
    pomodoroConfig: DEFAULT_POMODORO_CONFIG,
    dailyAnalytics: {},
    brainLabStats: EMPTY_BRAIN_LAB_STATS,
    brainLabSettings: DEFAULT_BRAIN_LAB_SETTINGS,
    dismissedTips: [],
    themeMode: 'LIGHT',
    colorPreset: 'MINIMAL',
    fontScaleMode: 'STANDARD_FIXED',
  };

  const { rawJson } = buildVaultArchive(state, 'Golden Web', v.nowMillis);
  const preview = inspectVaultArchiveText(rawJson, 'golden.examset.json');
  assert.equal(preview.checksumVerified, true);
  assert.equal(preview.manifest.counts.papersCount, 1);
  assert.equal(preview.manifest.counts.notesCount, 1);
  assert.equal(preview.manifest.counts.knowledgeCoursesCount, 1);

  const restored = applyVaultRestoreToState(
    { ...state, papers: [], studyNotes: [], countdowns: [], knowledgeCourses: {} },
    preview,
    'FULL_REPLACE',
    state.folders[0]
  );
  assert.deepEqual(restored.studyNotes[0].masteredIndices, v.studyNote.masteredIndices);
  assert.deepEqual(restored.knowledgeCourses?.[v.courseName], v.courseSubjects);
  assert.equal(restored.countdowns[0].alertMessage, v.countdown.alertMessage);

  const tampered = rawJson.replace(v.countdown.alertMessage, 'TAMPERED message');
  assert.equal(inspectVaultArchiveText(tampered, 'golden_tampered.examset.json').checksumVerified, false);

  const { bytes } = await buildAndroidZipVaultArchive(state, 'Golden Zip', v.nowMillis);
  const zipPreview = await inspectVaultArchiveBytes(bytes, 'golden.examset.zip');
  assert.equal(zipPreview.checksumVerified, true);
});
