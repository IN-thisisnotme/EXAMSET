import {
  FlashcardPromptConfig,
  KnowledgePromptConfig,
  QuestionPromptConfig,
  VocabularyPromptConfig,
} from '../types/phase4';

export const DEFAULT_QUESTION_CFG: QuestionPromptConfig = {
  examType: '',
  subject: '',
  moduleCode: '',
  topic: '',
  questionCount: 20,
  difficulty: 'Mixed',
  questionLanguage: 'English',
  explanationChoice: 'Same as Question',
  customExplanationLanguage: '',
  optionCount: 4,
  includeExplanations: true,
  includeFormulasAndDiagrams: true,
  targetOutputFormat: 'JSON',
  promptDensity: 'Concise',
  enableQuantityCorrectionRule: true,
};

export const DEFAULT_KNOWLEDGE_CFG: KnowledgePromptConfig = {
  examTarget: '',
  subject: '',
  moduleCode: '',
  topic: '',
  collectionType: 'MULTI_LINER',
  customCollectionLabel: '',
  itemCount: 15,
  depth: 'BALANCED',
  answerWordTarget: '',
  layerOrder: 'TERM_FIRST',
  language: 'English',
  includeBilingualTerms: false,
  preserveNestedBullets: true,
  includeLatexMath: true,
  includeCallouts: true,
  includeComparisonTable: true,
  includePyqTags: false,
  customInstruction: '',
};

export const DEFAULT_FLASHCARD_CFG: FlashcardPromptConfig = {
  examTarget: '',
  subject: '',
  topic: '',
  cardStyle: 'QA_RETRIEVAL',
  cardCount: 20,
  depth: 'CRISP',
  language: 'English',
  includeBilingualTerms: false,
  atomicSrsMode: true,
  includeMnemonics: true,
  includeExamples: true,
  includeLatexMath: true,
  includeExamTraps: true,
  customInstruction: '',
};

export const DEFAULT_VOCAB_CFG: VocabularyPromptConfig = {
  language: 'English',
  languageVariant: 'UK',
  translationLanguage: '',
  levelCode: 'B2',
  customLevelLabel: '',
  domain: 'Academic & Exam Editorial',
  topic: 'Policy, Science, Finance & Analytical Arguments',
  wordCount: 15,
  examplesPerWord: 2,
  outputFormat: 'Strict JSON',
  includePronunciation: true,
  includeSynonymsAndCollocations: true,
  includeUsageNote: true,
  excludeAlreadySavedWords: true,
  isHeadwordIndexOnly: false,
  utilityTier: 'EXAM_EDITORIAL',
  customInstruction: '',
};

export function resolveEffectiveExplanationLanguage(qCfg: QuestionPromptConfig): string {
  const q = qCfg.questionLanguage.trim() || 'English';
  const customLang = qCfg.customExplanationLanguage.trim();
  switch (qCfg.explanationChoice) {
    case 'Same as Question':
      return `${q} (strictly matching question language)`;
    case 'Bilingual':
      if (q.toLowerCase() === 'english') {
        return customLang ? `Bilingual (English & ${customLang})` : 'Bilingual (English & Second Language)';
      }
      return customLang ? `Bilingual (${customLang} & ${q})` : `Bilingual (English & ${q})`;
    case 'English':
      return 'English';
    case 'Custom':
      return customLang || q;
    default:
      return qCfg.explanationChoice;
  }
}

export function buildQuestionPrompt(
  qCfg: QuestionPromptConfig,
  effectiveExplanationLang: string
): string {
  const examLabel = qCfg.examType.trim() || 'Standard Assessment';
  const subjectLabel = qCfg.subject.trim() || 'General Topics';
  const cleanModule = (qCfg.moduleCode || '').trim();
  const topicAndModule = `${qCfg.topic ? ` (${qCfg.topic})` : ''}${cleanModule ? ` [Module / Paper: ${cleanModule}]` : ''}`;
  const qLang = qCfg.questionLanguage.trim() || 'English';
  const isMsq = qCfg.difficulty === 'MSQ';
  const optRule =
    qCfg.optionCount === 5
      ? 'Include 5 mutually exclusive options (a, b, c, d, e).'
      : 'STRICT 4-OPTION CONSTRAINT: Exactly 4 mutually exclusive options (a, b, c, d). Never include option E.';
  const keyRule = isMsq
    ? '"correctAnswer" may contain comma-separated keys like "A,C" for Multiple-Select (MSQ) items.'
    : `"correctAnswer" must be a single uppercase letter ${qCfg.optionCount === 5 ? '"A".."E"' : '"A".."D"'}.`;
  const mathDirective = qCfg.includeFormulasAndDiagrams
    ? 'Wrap formulas cleanly in inline $...$ LaTeX.'
    : 'Use plain ASCII/Unicode without LaTeX delimiters.';
  const strictQtyRule = qCfg.enableQuantityCorrectionRule
    ? `\n- STRICT QUANTITY RULE: Output EVERY single item 1..${qCfg.questionCount} in full; never summarise or write "etc.".`
    : '';

  if (qCfg.targetOutputFormat === 'JSON') {
    const optEJson = qCfg.optionCount === 5 ? ',\n      "e": "Option E text"' : '';
    if (qCfg.promptDensity === 'Concise') {
      return `Generate exactly ${qCfg.questionCount} multiple-choice questions for ${examLabel} at ${qCfg.difficulty} standard on ${subjectLabel}${topicAndModule} in ${qLang}.
Output ONLY a strict, valid JSON array of objects without markdown fences or extra text. Format:
[
  {
    "num": 1,
    "question": "Question text...",
    "options": {
      "a": "Option A text",
      "b": "Option B text",
      "c": "Option C text",
      "d": "Option D text"${optEJson}
    },
    "correctAnswer": "${isMsq ? 'A,C' : 'A'}",
    "explanation": "Concise reasoning in ${effectiveExplanationLang}..."
  }
]
Requirements:
1. ${optRule}
2. ${keyRule}
3. ${mathDirective}
4. Valid JSON only. Do not truncate.${strictQtyRule}`;
    }

    return `Generate exactly ${qCfg.questionCount} rigorous questions at ${qCfg.difficulty} difficulty standard on ${subjectLabel}${qCfg.topic ? ` (Focus Topics: ${qCfg.topic})` : ''}${cleanModule ? ` [Module / Paper: ${cleanModule}]` : ''}, tailored for ${examLabel} in ${qLang}.
Output MUST be an unbroken, valid JSON array:
[
  {
    "num": 1,
    "question": "Question text...",
    "options": {
      "a": "Option A text",
      "b": "Option B text",
      "c": "Option C text",
      "d": "Option D text"${optEJson}
    },
    "correctAnswer": "${isMsq ? 'A,C' : 'A'}",
    "explanation": "Core principle and distractor analysis in ${effectiveExplanationLang}."
  }
]
Strict Rules:
- ${optRule}
- ${keyRule}
- ${mathDirective}
- Balance answer key distribution evenly across options.
- Return raw JSON only so it parses immediately.${strictQtyRule}`;
  }

  if (qCfg.targetOutputFormat === 'Table') {
    const colEHeader = qCfg.optionCount === 5 ? ' Option E |' : '';
    const colESep = qCfg.optionCount === 5 ? ' :--- |' : '';
    const colEVal = qCfg.optionCount === 5 ? ' Choice E |' : '';
    return `Generate exactly ${qCfg.questionCount} questions on ${subjectLabel}${topicAndModule} for ${examLabel} at ${qCfg.difficulty} standard in ${qLang}.
Output MUST be a Markdown Pipe Table with these exact columns:
| Question | Option A | Option B | Option C | Option D |${colEHeader} Answer | Explanation |
| :--- | :--- | :--- | :--- | :--- |${colESep} :--- | :--- |
| Sample question text? | Choice A | Choice B | Choice C | Choice D |${colEVal} ${isMsq ? 'A,C' : 'A'} | Rationale in ${effectiveExplanationLang} |

Rules:
1. ${optRule}
2. ${keyRule}
3. ${mathDirective}${strictQtyRule}`;
  }

  const optELine = qCfg.optionCount === 5 ? '\n(E) Option E' : '';
  if (qCfg.promptDensity === 'Concise') {
    return `Generate ${qCfg.questionCount} questions for ${examLabel} on ${subjectLabel}${topicAndModule} in ${qLang}.
Output format:
Q1. Question text
(A) Option A
(B) Option B
(C) Option C
(D) Option D${optELine}
ANSWER: ${isMsq ? 'A,C' : 'A'}
EXPLANATION: Solution in ${effectiveExplanationLang}

(${mathDirective} — Repeat sequentially for Q1 through Q${qCfg.questionCount})${strictQtyRule}`;
  }

  return `Generate exactly ${qCfg.questionCount} questions at ${qCfg.difficulty} standard on ${subjectLabel}${topicAndModule} for ${examLabel} in ${qLang}.

## Phase 1: Questions
Label sequentially Q1. through Q${qCfg.questionCount}. Each with options (A) through (${qCfg.optionCount === 5 ? 'E' : 'D'}).
Every line must start flush-left. ${mathDirective}

## Phase 2: Answer Key
Q1: (${isMsq ? 'A,C' : 'C'})
...

${
  qCfg.includeExplanations
    ? `## Phase 3: Detailed Explanations
For each question Q1 to Q${qCfg.questionCount}, explain core concept and distractors in ${effectiveExplanationLang}.`
    : ''
}${strictQtyRule}`;
}
