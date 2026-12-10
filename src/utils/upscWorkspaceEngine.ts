import { AttemptRecord, QuestionItem, QuestionPaper } from '../types/exam';
import { StudyNoteRecord } from '../types/phase4';
import { StudyDocumentRecord } from '../types/studyDocs';
import {
  UPSC_CUSTOM_GOALS,
  UPSC_PRELIMS_SUBJECTS,
  UPSC_SYLLABUS_MODULES,
  getSecondThoughtOutcome,
  type SecondThoughtEntry,
  type UpscCustomGoalId,
  type UpscDueAgainItem,
  type UpscDueAgainReason,
  type UpscPaperTarget,
  type UpscPrelimsAnalyticsSummary,
  type UpscProfileState,
  type UpscRepeatConceptEntry,
  type UpscSecondThoughtSummary,
  type UpscSubjectDefinition,
  type UpscSubjectWeightageEntry,
  type UpscSyllabusModuleId,
  type UpscYearTrendEntry,
} from '../types/upsc';
import { AnswerKeyMatcher } from './answerKeyMatcher';
import { MARKING_SCHEMES } from './rationalMath';

export interface UpscCountdownInfo {
  targetYear: number;
  targetDateLabel: string;
  daysRemaining: number;
  isPast: boolean;
}

export interface UpscStructuredSolution {
  concept: string;
  optionByOption: string;
  remember: string;
}

export interface UpscPyqItem {
  paperId: string;
  paperTitle: string;
  question: QuestionItem;
  questionKey: string;
  year: number | null;
  paperTarget: UpscPaperTarget;
  subjectId: string;
  subjectName: string;
  isBookmarked: boolean;
  isResolvedMistake: boolean;
}

export interface UpscCustomTestConfig {
  paperTarget: UpscPaperTarget;
  goal: UpscCustomGoalId;
  subjectId: string;
  topic: string;
  questionCount: number;
  timed: boolean;
  durationMinutes: number;
  shuffleOptions: boolean;
}

export interface UpscSyllabusModuleSummary {
  moduleId: UpscSyllabusModuleId;
  title: string;
  subtitle: string;
  matchingPapers: QuestionPaper[];
  matchingNotes: StudyNoteRecord[];
  matchingDocs: StudyDocumentRecord[];
}

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'that', 'this', 'from', 'which', 'following', 'statements',
  'consider', 'above', 'below', 'correct', 'incorrect', 'about', 'given', 'are', 'was',
  'were', 'into', 'between', 'among', 'only', 'both', 'neither', 'none', 'all', 'india',
  'indian', 'select', 'answer', 'using', 'code', 'how', 'many', 'pairs', 'assertion', 'reason',
]);

export function computePrelimsCountdown(
  targetYear: number,
  nowMillis: number = Date.now()
): UpscCountdownInfo {
  const safeYear = Math.min(2040, Math.max(2024, Math.round(targetYear || 2026)));
  // Last Sunday of May (month index 4)
  const target = new Date(safeYear, 4, 31, 9, 30, 0, 0);
  while (target.getDay() !== 0) {
    target.setDate(target.getDate() - 1);
  }
  const diffMs = target.getTime() - nowMillis;
  const dayMs = 24 * 60 * 60 * 1000;
  const daysRemaining = diffMs >= 0 ? Math.ceil(diffMs / dayMs) : 0;
  const targetDateLabel = target.toLocaleDateString('en-US', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
  return {
    targetYear: safeYear,
    targetDateLabel,
    daysRemaining,
    isPast: diffMs < 0,
  };
}

export function buildUpscQuestionKey(questionText: string): string {
  const normalized = (questionText || '')
    .toLowerCase()
    .replace(/[^a-z0-9\u0900-\u097f]+/g, ' ')
    .trim()
    .slice(0, 120);
  let h1 = 0x811c9dc5;
  for (let i = 0; i < normalized.length; i++) {
    h1 ^= normalized.charCodeAt(i);
    h1 = Math.imul(h1, 0x01000193) >>> 0;
  }
  return `upsc_q_${normalized.length}_${h1.toString(16)}`;
}

export function extractYear(text: string): number | null {
  const m = text.match(/\b(199\d|20[0-3]\d)\b/);
  return m ? Number(m[1]) : null;
}

export function classifyPaperTarget(
  title: string,
  subject = '',
  topic = '',
  targetExam = '',
  markingScheme = ''
): UpscPaperTarget {
  if (markingScheme === 'UPSC_CSAT_II') return 'CSAT_PAPER_II';
  if (markingScheme === 'UPSC_GS_I') return 'GS_PAPER_I';
  const combined = `${title} ${subject} ${topic} ${targetExam}`.toLowerCase();
  if (
    combined.includes('csat') ||
    combined.includes('paper ii') ||
    combined.includes('paper 2') ||
    combined.includes('aptitude') ||
    combined.includes('comprehension') ||
    combined.includes('reasoning')
  ) {
    return 'CSAT_PAPER_II';
  }
  return 'GS_PAPER_I';
}

export function classifyUpscSubject(
  text: string,
  preferredPaper?: UpscPaperTarget
): UpscSubjectDefinition {
  const norm = (text || '').toLowerCase();
  const candidates = preferredPaper
    ? UPSC_PRELIMS_SUBJECTS.filter((s) => s.paper === preferredPaper)
    : UPSC_PRELIMS_SUBJECTS;

  let best: UpscSubjectDefinition | null = null;
  let bestScore = 0;
  for (const sub of candidates) {
    let score = 0;
    if (norm.includes(sub.name.toLowerCase())) score += 5;
    for (const kw of sub.keywords) {
      if (norm.includes(kw)) score += 2;
    }
    for (const topic of sub.topics) {
      const words = topic
        .toLowerCase()
        .split(/[^a-z0-9]+/)
        .filter((w) => w.length >= 4);
      for (const w of words) {
        if (norm.includes(w)) score += 1;
      }
    }
    if (score > bestScore) {
      bestScore = score;
      best = sub;
    }
  }
  if (best && bestScore > 0) return best;
  const fallbackPaper = preferredPaper || 'GS_PAPER_I';
  return UPSC_PRELIMS_SUBJECTS.find((s) => s.paper === fallbackPaper) || UPSC_PRELIMS_SUBJECTS[0];
}

export function isPyqPaper(title: string, topic = '', targetExam = '', subject = ''): boolean {
  const combined = `${title} ${topic} ${targetExam} ${subject}`.toLowerCase();
  if (
    combined.includes('pyq') ||
    combined.includes('previous year') ||
    combined.includes('past year') ||
    combined.includes('prelims 20') ||
    combined.includes('upsc 20') ||
    combined.includes('cse 20')
  ) {
    return true;
  }
  const yr = extractYear(combined);
  return yr !== null && (combined.includes('upsc') || combined.includes('gs') || combined.includes('csat') || combined.includes('prelims'));
}

export function extractPyqItems(
  papers: QuestionPaper[],
  profileState: UpscProfileState,
  onlyExplicitPyqPapers = false
): UpscPyqItem[] {
  const bookmarkSet = new Set(profileState.bookmarkedQuestionKeys);
  const resolvedSet = new Set(profileState.resolvedMistakeKeys);
  const items: UpscPyqItem[] = [];

  for (const paper of papers) {
    const meta = paper.metadata;
    if (onlyExplicitPyqPapers && !isPyqPaper(meta.title, meta.topic, meta.targetExam, meta.subject)) {
      continue;
    }
    const target = classifyPaperTarget(
      meta.title,
      meta.subject,
      meta.topic,
      meta.targetExam,
      meta.markingScheme || ''
    );
    const paperYear = extractYear(`${meta.title} ${meta.topic} ${meta.targetExam} ${meta.setNumber}`);
    const defaultSub = classifyUpscSubject(`${meta.subject} ${meta.topic} ${meta.title}`, target);

    for (const q of paper.questions) {
      const qCombined = `${meta.subject} ${meta.topic} ${q.question} ${q.explanation || ''}`;
      const qSub = classifyUpscSubject(qCombined, target);
      const resolvedSub = qSub.id !== defaultSub.id && qCombined.trim() ? qSub : defaultSub;
      const qYear = extractYear(q.question) ?? paperYear;
      const qKey = buildUpscQuestionKey(q.question);
      items.push({
        paperId: meta.id,
        paperTitle: meta.title || 'Untitled Set',
        question: q,
        questionKey: qKey,
        year: qYear,
        paperTarget: target,
        subjectId: resolvedSub.id,
        subjectName: resolvedSub.name,
        isBookmarked: bookmarkSet.has(qKey),
        isResolvedMistake: resolvedSet.has(qKey),
      });
    }
  }
  return items;
}

function tokenizeConceptWords(text: string): Set<string> {
  const words = (text || '')
    .toLowerCase()
    .split(/[^a-z0-9\u0900-\u097f]+/)
    .filter((w) => w.length >= 4 && !STOP_WORDS.has(w));
  return new Set(words);
}

export function findRelatedSameConceptQuestions(
  sourceQuestion: QuestionItem,
  allPapers: QuestionPaper[],
  limit = 6
): UpscPyqItem[] {
  const sourceKey = buildUpscQuestionKey(sourceQuestion.question);
  const sourceTokens = tokenizeConceptWords(`${sourceQuestion.question} ${sourceQuestion.explanation || ''}`);
  if (sourceTokens.size === 0) return [];

  const scored: { score: number; item: UpscPyqItem }[] = [];
  for (const paper of allPapers) {
    const meta = paper.metadata;
    const target = classifyPaperTarget(
      meta.title,
      meta.subject,
      meta.topic,
      meta.targetExam,
      meta.markingScheme || ''
    );
    const yr = extractYear(`${meta.title} ${meta.topic} ${meta.targetExam}`);
    for (const q of paper.questions) {
      const key = buildUpscQuestionKey(q.question);
      if (key === sourceKey) continue;
      const tokens = tokenizeConceptWords(`${q.question} ${q.explanation || ''}`);
      let overlap = 0;
      tokens.forEach((t) => {
        if (sourceTokens.has(t)) overlap++;
      });
      if (overlap >= 2) {
        const sub = classifyUpscSubject(`${meta.subject} ${q.question}`, target);
        scored.push({
          score: overlap,
          item: {
            paperId: meta.id,
            paperTitle: meta.title || 'Untitled Set',
            question: q,
            questionKey: key,
            year: yr,
            paperTarget: target,
            subjectId: sub.id,
            subjectName: sub.name,
            isBookmarked: false,
            isResolvedMistake: false,
          },
        });
      }
    }
  }

  scored.sort((a, b) => b.score - a.score);
  const seen = new Set<string>();
  const out: UpscPyqItem[] = [];
  for (const entry of scored) {
    if (seen.has(entry.item.questionKey)) continue;
    seen.add(entry.item.questionKey);
    out.push(entry.item);
    if (out.length >= limit) break;
  }
  return out;
}

export function buildCustomUpscCandidatePool(
  sourcePapers: QuestionPaper[],
  attempts: AttemptRecord[],
  profileState: UpscProfileState,
  config: UpscCustomTestConfig
): QuestionItem[] {
  const paperMap = new Map(sourcePapers.map((p) => [p.metadata.id, p]));
  const attemptedPaperIds = new Set(attempts.map((a) => a.paperId));
  const wrongKeys = new Set<string>();
  const attemptedKeys = new Set<string>();
  const bookmarkSet = new Set(profileState.bookmarkedQuestionKeys);
  const resolvedSet = new Set(profileState.resolvedMistakeKeys);

  for (const attempt of attempts) {
    const paper = paperMap.get(attempt.paperId);
    if (!paper) continue;
    for (const q of paper.questions) {
      const ans = attempt.submittedAnswers?.[q.num];
      const qKey = buildUpscQuestionKey(q.question);
      if (ans && ans.trim()) {
        attemptedKeys.add(qKey);
        if (!AnswerKeyMatcher.areKeysEquivalent(ans, q.correctAnswer)) {
          wrongKeys.add(qKey);
        }
      }
    }
  }

  const items = extractPyqItems(sourcePapers, profileState, false);
  const seen = new Set<string>();
  const pool: QuestionItem[] = [];

  for (const item of items) {
    if (seen.has(item.questionKey)) continue;
    if (item.paperTarget !== config.paperTarget) continue;
    if (config.subjectId !== 'ALL' && item.subjectId !== config.subjectId) continue;
    if (config.topic !== 'ALL' && config.topic.trim()) {
      const words = config.topic
        .toLowerCase()
        .split(/[^a-z0-9]+/)
        .filter((w) => w.length >= 4);
      const hay = `${item.paperTitle} ${item.question.question} ${item.question.explanation || ''}`.toLowerCase();
      if (words.length > 0 && !words.some((w) => hay.includes(w))) continue;
    }
    if (config.goal === 'BOOKMARKS' && !bookmarkSet.has(item.questionKey)) continue;
    if (config.goal === 'REVISE_MISTAKES' && (!wrongKeys.has(item.questionKey) || resolvedSet.has(item.questionKey))) {
      continue;
    }
    if (config.goal === 'ONLY_NEW' && (attemptedKeys.has(item.questionKey) || attemptedPaperIds.has(item.paperId))) {
      continue;
    }
    seen.add(item.questionKey);
    pool.push(item.question);
  }
  return pool;
}

export function assembleCustomUpscPaper(
  sourcePapers: QuestionPaper[],
  attempts: AttemptRecord[],
  profileState: UpscProfileState,
  config: UpscCustomTestConfig,
  folderId = 'default'
): QuestionPaper {
  const pool = buildCustomUpscCandidatePool(sourcePapers, attempts, profileState, config);
  const selected = pool.slice(0, Math.max(1, config.questionCount)).map((q, idx) => ({
    ...q,
    id: `upsc_c_${Date.now()}_${idx + 1}`,
    num: idx + 1,
  }));
  const schemeKey = config.paperTarget === 'CSAT_PAPER_II' ? 'UPSC_CSAT_II' : 'UPSC_GS_I';
  const scheme = MARKING_SCHEMES[schemeKey];
  const goalDef = UPSC_CUSTOM_GOALS.find((g) => g.id === config.goal) || UPSC_CUSTOM_GOALS[0];
  const subName =
    config.subjectId === 'ALL'
      ? config.paperTarget === 'CSAT_PAPER_II'
        ? 'CSAT Paper II'
        : 'General Studies Paper I'
      : UPSC_PRELIMS_SUBJECTS.find((s) => s.id === config.subjectId)?.name || 'UPSC Prelims';
  const durationMinutes = config.timed ? Math.max(5, Math.min(300, config.durationMinutes)) : 120;

  const now = Date.now();
  return {
    metadata: {
      id: `upsc_custom_${now}_${Math.random().toString(36).slice(2, 6)}`,
      title: `UPSC ${config.paperTarget === 'CSAT_PAPER_II' ? 'CSAT II' : 'GS I'}: ${goalDef.label} (${subName})`,
      subject: subName,
      topic: config.topic === 'ALL' ? goalDef.label : config.topic,
      targetExam: 'UPSC CSE Prelims',
      setNumber: `UPSC-${config.goal.slice(0, 4)}`,
      folderId,
      durationMinutes,
      positiveMarks: scheme.displayPositive,
      negativeMarks: scheme.displayNegative,
      unattendedMarks: 0,
      markingScheme: scheme.id,
      createdAt: now,
      updatedAt: now,
    },
    questions: selected,
  };
}

export function parseStructuredSolution(
  rawExplanation: string | undefined | null,
  correctAnswer?: string | null
): UpscStructuredSolution {
  const raw = (rawExplanation || '').trim();
  if (!raw) {
    return {
      concept: correctAnswer ? `Official Key: ${correctAnswer}` : '',
      optionByOption: '',
      remember: '',
    };
  }

  const lines = raw.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const conceptLines: string[] = [];
  const optionLines: string[] = [];
  const rememberLines: string[] = [];

  let mode: 'CONCEPT' | 'OPTIONS' | 'REMEMBER' = 'CONCEPT';
  for (const line of lines) {
    if (/^(?:\*\*|#)*\s*(?:option[-\s]*by[-\s]*option|option\s+analysis|options?\s+breakdown|distractor\s+analysis)/i.test(line)) {
      mode = 'OPTIONS';
      continue;
    }
    if (/^(?:\*\*|#)*\s*(?:remember|memory\s*(?:anchor|trick)|mnemonic|key\s*takeaway|summary|exam\s*tip|याद\s*रखें|निष्कर्ष)/i.test(line)) {
      mode = 'REMEMBER';
      const stripped = line.replace(/^(?:\*\*|#)*\s*(?:remember|memory\s*(?:anchor|trick)|mnemonic|key\s*takeaway|summary|exam\s*tip|याद\s*रखें|निष्कर्ष)\s*(?:\*\*)*\s*[:\-–—]?\s*/i, '').trim();
      if (stripped) rememberLines.push(stripped);
      continue;
    }
    if (/^(?:[-*•]\s*)?(?:\*\*)?(?:Option\s+[A-D]|[\(\[]?[A-D][\)\]\.:])\s+/i.test(line)) {
      mode = 'OPTIONS';
      optionLines.push(line);
      continue;
    }
    if (mode === 'OPTIONS') optionLines.push(line);
    else if (mode === 'REMEMBER') rememberLines.push(line);
    else conceptLines.push(line);
  }

  return {
    concept: conceptLines.join('\n').trim() || raw,
    optionByOption: optionLines.join('\n').trim(),
    remember: rememberLines.join('\n').trim(),
  };
}

export function buildSyllabusModuleSummaries(
  papers: QuestionPaper[],
  notes: StudyNoteRecord[],
  docs: StudyDocumentRecord[]
): UpscSyllabusModuleSummary[] {
  return UPSC_SYLLABUS_MODULES.map((mod) => {
    const matchingPapers = papers.filter((p) => {
      const hay = `${p.metadata.title} ${p.metadata.subject} ${p.metadata.topic} ${p.metadata.targetExam}`.toLowerCase();
      return mod.keywords.some((kw) => hay.includes(kw));
    });
    const matchingNotes = notes.filter((n) => {
      const hay = `${n.title} ${n.subject} ${n.course} ${n.rawContent.slice(0, 300)}`.toLowerCase();
      return mod.keywords.some((kw) => hay.includes(kw));
    });
    const matchingDocs = docs.filter((d) => {
      const hay = `${d.title} ${d.linkedSubject}`.toLowerCase();
      return mod.keywords.some((kw) => hay.includes(kw));
    });
    return {
      moduleId: mod.id,
      title: mod.title,
      subtitle: mod.subtitle,
      matchingPapers,
      matchingNotes,
      matchingDocs,
    };
  });
}

export function computeSecondThoughtSummary(
  entries: SecondThoughtEntry[]
): UpscSecondThoughtSummary {
  let helped = 0;
  let hurt = 0;
  let neutral = 0;
  for (const entry of entries) {
    const outcome = getSecondThoughtOutcome(entry);
    if (outcome === 'HELPED') helped++;
    else if (outcome === 'HURT') hurt++;
    else neutral++;
  }
  return {
    totalChanges: entries.length,
    helpedCount: helped,
    hurtCount: hurt,
    neutralCount: neutral,
    netDeltaCount: helped - hurt,
  };
}

export function computePrelimsAnalytics(
  papers: QuestionPaper[],
  attempts: AttemptRecord[],
  profileState: UpscProfileState
): UpscPrelimsAnalyticsSummary {
  const items = extractPyqItems(papers, profileState, false);
  const seenKeys = new Set<string>();
  const distinctItems: UpscPyqItem[] = [];
  for (const item of items) {
    if (seenKeys.has(item.questionKey)) continue;
    seenKeys.add(item.questionKey);
    distinctItems.push(item);
  }
  const totalIndexed = distinctItems.length;
  const pyqQuestionsCount = distinctItems.filter((it) => it.year !== null).length;

  const itemsByPaperAndNum = new Map<string, UpscPyqItem>();
  for (const item of items) {
    itemsByPaperAndNum.set(`${item.paperId}:${item.question.num}`, item);
  }

  const attemptedBySubject: Record<string, number> = {};
  const correctBySubject: Record<string, number> = {};
  for (const attempt of attempts) {
    for (const [qNumStr, userAns] of Object.entries(attempt.submittedAnswers || {})) {
      if (!userAns || !userAns.trim()) continue;
      const item = itemsByPaperAndNum.get(`${attempt.paperId}:${Number(qNumStr)}`);
      if (!item) continue;
      attemptedBySubject[item.subjectId] = (attemptedBySubject[item.subjectId] || 0) + 1;
      if (
        item.question.correctAnswer &&
        AnswerKeyMatcher.areKeysEquivalent(userAns, item.question.correctAnswer)
      ) {
        correctBySubject[item.subjectId] = (correctBySubject[item.subjectId] || 0) + 1;
      }
    }
  }

  const countBySubject: Record<string, number> = {};
  for (const item of distinctItems) {
    countBySubject[item.subjectId] = (countBySubject[item.subjectId] || 0) + 1;
  }

  const subjectWeightage: UpscSubjectWeightageEntry[] = UPSC_PRELIMS_SUBJECTS.map((sub) => {
    const qCount = countBySubject[sub.id] || 0;
    const attCount = attemptedBySubject[sub.id] || 0;
    if (qCount === 0 && attCount === 0) return null;
    const corrCount = correctBySubject[sub.id] || 0;
    const sharePercent = totalIndexed > 0 ? Math.round((qCount * 100) / totalIndexed) : 0;
    const accuracyPercent = attCount > 0 ? Math.round((corrCount * 100) / attCount) : 0;
    return {
      subjectId: sub.id,
      subjectName: sub.name,
      paperTarget: sub.paper,
      totalQuestions: qCount,
      sharePercent,
      attemptedQuestions: attCount,
      correctQuestions: corrCount,
      accuracyPercent,
    };
  })
    .filter((entry): entry is UpscSubjectWeightageEntry => entry !== null)
    .sort((a, b) => b.totalQuestions - a.totalQuestions || a.subjectName.localeCompare(b.subjectName));

  const gsByYear: Record<number, number> = {};
  const csatByYear: Record<number, number> = {};
  for (const item of distinctItems) {
    if (item.year === null) continue;
    if (item.paperTarget === 'CSAT_PAPER_II') {
      csatByYear[item.year] = (csatByYear[item.year] || 0) + 1;
    } else {
      gsByYear[item.year] = (gsByYear[item.year] || 0) + 1;
    }
  }
  const allYears = Array.from(
    new Set([...Object.keys(gsByYear), ...Object.keys(csatByYear)].map(Number))
  ).sort((a, b) => a - b);
  const yearlyTrends: UpscYearTrendEntry[] = allYears.map((yr) => {
    const gsCount = gsByYear[yr] || 0;
    const csatCount = csatByYear[yr] || 0;
    return { year: yr, gsCount, csatCount, totalCount: gsCount + csatCount };
  });

  const tokenToQuestionKeys = new Map<string, Set<string>>();
  const tokenSamplePreview = new Map<string, string>();
  for (const item of distinctItems) {
    const tokens = tokenizeConceptWords(`${item.question.question} ${item.question.explanation || ''}`);
    const preview = item.question.question.replace(/\s+/g, ' ').trim().slice(0, 90);
    tokens.forEach((token) => {
      if (/^\d+$/.test(token)) return;
      let set = tokenToQuestionKeys.get(token);
      if (!set) {
        set = new Set<string>();
        tokenToQuestionKeys.set(token, set);
      }
      if (!set.has(item.questionKey)) {
        set.add(item.questionKey);
        if (!tokenSamplePreview.has(token)) {
          tokenSamplePreview.set(token, preview);
        }
      }
    });
  }

  const repeatConcepts: UpscRepeatConceptEntry[] = Array.from(tokenToQuestionKeys.entries())
    .filter(([, keys]) => keys.size >= 2)
    .sort((a, b) => b[1].size - a[1].size || a[0].localeCompare(b[0]))
    .slice(0, 12)
    .map(([concept, keys]) => ({
      concept,
      frequency: keys.size,
      questionKeys: Array.from(keys),
      sampleQuestionPreview: tokenSamplePreview.get(concept) || '',
    }));

  const allSecondThoughts = Object.values(profileState.secondThoughtsByAttemptKey || {}).flat();
  const secondThoughtSummary = computeSecondThoughtSummary(allSecondThoughts);

  return {
    totalIndexedQuestions: totalIndexed,
    pyqQuestionsCount,
    subjectWeightage,
    yearlyTrends,
    repeatConcepts,
    secondThoughtSummary,
  };
}

export function buildDueAgainQueue(
  papers: QuestionPaper[],
  attempts: AttemptRecord[],
  profileState: UpscProfileState
): UpscDueAgainItem[] {
  const paperMap = new Map(papers.map((p) => [p.metadata.id, p]));
  const latestWrongAtByKey = new Map<string, number>();

  for (const attempt of attempts) {
    const paper = paperMap.get(attempt.paperId);
    if (!paper) continue;
    const attTime = attempt.submittedAt || 0;
    for (const q of paper.questions) {
      const userAns = attempt.submittedAnswers?.[q.num];
      if (!userAns || !userAns.trim() || q.isNeutralized) continue;
      if (!AnswerKeyMatcher.areKeysEquivalent(userAns, q.correctAnswer)) {
        const qKey = buildUpscQuestionKey(q.question);
        const prev = latestWrongAtByKey.get(qKey);
        if (prev === undefined || attTime > prev) {
          latestWrongAtByKey.set(qKey, attTime);
        }
      }
    }
  }

  const resolvedSet = new Set(profileState.resolvedMistakeKeys || []);
  const bookmarkSet = new Set(profileState.bookmarkedQuestionKeys || []);
  const items = extractPyqItems(papers, profileState, false);
  const seenKeys = new Set<string>();
  const queue: UpscDueAgainItem[] = [];

  for (const item of items) {
    if (seenKeys.has(item.questionKey)) continue;
    seenKeys.add(item.questionKey);
    const wrongAt = latestWrongAtByKey.get(item.questionKey) ?? null;
    const isUnresolvedMistake = wrongAt !== null && !resolvedSet.has(item.questionKey);
    const isBookmarked = bookmarkSet.has(item.questionKey);
    if (!isUnresolvedMistake && !isBookmarked) continue;

    const reason: UpscDueAgainReason =
      isUnresolvedMistake && isBookmarked
        ? 'BOTH'
        : isUnresolvedMistake
        ? 'UNRESOLVED_MISTAKE'
        : 'BOOKMARKED';

    queue.push({
      paperId: item.paperId,
      paperTitle: item.paperTitle,
      question: item.question,
      questionKey: item.questionKey,
      paperTarget: item.paperTarget,
      subjectId: item.subjectId,
      subjectName: item.subjectName,
      year: item.year,
      reason,
      lastWrongAttemptAt: wrongAt,
      isBookmarked,
      isUnresolvedMistake,
    });
  }

  const reasonRank: Record<UpscDueAgainReason, number> = {
    BOTH: 0,
    UNRESOLVED_MISTAKE: 1,
    BOOKMARKED: 2,
  };

  return queue.sort((a, b) => {
    const rankDiff = reasonRank[a.reason] - reasonRank[b.reason];
    if (rankDiff !== 0) return rankDiff;
    const wrongDiff = (b.lastWrongAttemptAt || 0) - (a.lastWrongAttemptAt || 0);
    if (wrongDiff !== 0) return wrongDiff;
    return a.paperTitle.localeCompare(b.paperTitle);
  });
}

export function assembleDueAgainUpscPaper(
  items: UpscDueAgainItem[],
  preferredPaper: UpscPaperTarget = 'GS_PAPER_I',
  maxQuestions = 25,
  folderId = 'default'
): QuestionPaper {
  const selected = items.slice(0, Math.max(1, maxQuestions));
  const gsCount = selected.filter((i) => i.paperTarget === 'GS_PAPER_I').length;
  const csatCount = selected.filter((i) => i.paperTarget === 'CSAT_PAPER_II').length;
  const resolvedTarget: UpscPaperTarget =
    csatCount > gsCount ? 'CSAT_PAPER_II' : gsCount > csatCount ? 'GS_PAPER_I' : preferredPaper;
  const schemeKey = resolvedTarget === 'CSAT_PAPER_II' ? 'UPSC_CSAT_II' : 'UPSC_GS_I';
  const scheme = MARKING_SCHEMES[schemeKey];
  const now = Date.now();
  const questions: QuestionItem[] = selected.map((item, idx) => ({
    ...item.question,
    id: `upsc_due_${now}_${idx + 1}`,
    num: idx + 1,
  }));
  const durationMinutes = Math.max(10, Math.min(180, questions.length * 2));

  return {
    metadata: {
      id: `upsc_due_again_${now}_${Math.random().toString(36).slice(2, 6)}`,
      title: `UPSC Due Again Drill (${questions.length} Qs)`,
      subject: resolvedTarget === 'CSAT_PAPER_II' ? 'CSAT Paper II' : 'General Studies Paper I',
      topic: 'Due Again Revision',
      targetExam: 'UPSC CSE Prelims',
      setNumber: 'UPSC-DUE',
      folderId,
      manualCategory: 'REVISION',
      durationMinutes,
      positiveMarks: scheme.displayPositive,
      negativeMarks: scheme.displayNegative,
      unattendedMarks: 0,
      markingScheme: scheme.id,
      createdAt: now,
      updatedAt: now,
    },
    questions,
  };
}

