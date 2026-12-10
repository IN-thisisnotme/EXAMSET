import test from 'node:test';
import assert from 'node:assert/strict';

import { DEFAULT_KNOWLEDGE_RULE } from '../src/types/phase4';
import { countAnswerWords, matchMarkdownHeading, StudyNoteParser } from '../src/utils/studyNoteParser';

test('matchMarkdownHeading handles ##Governance without space while protecting #1 prose tokens', () => {
  const noSpaceH2 = matchMarkdownHeading('##Governance & Economic Framework');
  assert.deepEqual(noSpaceH2, { level: 2, text: 'Governance & Economic Framework' });

  const h1Alpha = matchMarkdownHeading('#Introduction');
  assert.deepEqual(h1Alpha, { level: 1, text: 'Introduction' });

  const numberedHash = matchMarkdownHeading('#1 reason to revise daily');
  assert.equal(numberedHash, null);
});

test('parseBlocks parses ##Governance as heading and does not double-count answer words', () => {
  const raw = [
    '##Governance & Economic Framework',
    '',
    'Q1: Examine the institutional framework established under the Disaster Management Act, 2005.',
    'A: The Act created a three tier institutional structure at national state and district levels.',
    '  - **National Authority:** Headed by the Prime Minister for holistic policy.',
    '  - Key Takeaway: Proactive mitigation replaced relief centric response.',
  ].join('\n');

  const blocks = StudyNoteParser.parseBlocks(raw, {
    ...DEFAULT_KNOWLEDGE_RULE,
    collectionType: 'LONG_ANSWER',
  });

  const heading = blocks.find((b) => b.kind === 'heading');
  assert.ok(heading && heading.kind === 'heading');
  assert.equal(heading.text, 'Governance & Economic Framework');
  assert.equal(heading.level, 2);

  const card = blocks.find((b) => b.kind === 'multi_liner_card');
  assert.ok(card && card.kind === 'multi_liner_card');

  // Answer text tokens:
  // "The Act created a three tier institutional structure at national state and district levels." = 14
  // "National Authority: Headed by the Prime Minister for holistic policy." = 10
  // Bullet "Key Takeaway: Proactive mitigation replaced relief centric response." = 8
  // Total = 32 words (title excluded, never 2x double-counted to 56).
  const words = countAnswerWords(card);
  assert.equal(words, 32);
  assert.equal(StudyNoteParser.countAnswerWords(card), 32);

  // Unbulleted Key Takeaway stores only body in card.keyTakeaway (excluding label) -> 30 words
  const unbulletedBlocks = StudyNoteParser.parseBlocks(
    raw.replace('  - Key Takeaway:', 'Key Takeaway:'),
    { ...DEFAULT_KNOWLEDGE_RULE, collectionType: 'LONG_ANSWER' }
  );
  const unbulletedCard = unbulletedBlocks.find((b) => b.kind === 'multi_liner_card');
  assert.ok(unbulletedCard && unbulletedCard.kind === 'multi_liner_card');
  assert.equal(countAnswerWords(unbulletedCard), 30);
});

test('countAnswerWords excludes MCQ optionsList and strips LaTeX/Markdown delimiters', () => {
  const block = {
    kind: 'multi_liner_card' as const,
    blockIndex: 0,
    displayIndex: 'Q1',
    title: 'Which article guarantees Right to Equality?',
    badge: 'MCQ Review',
    paragraphs: ['**Article 14** ensures $a = b$ equality before law.'],
    nestedBullets: [],
    formula: '',
    isReversed: false,
    isQuestionCard: true,
    questionType: 'MCQ Review',
    statusTag: '',
    candidateAnswer: '',
    optionsList: [
      { label: 'A', text: 'Article 14' },
      { label: 'B', text: 'Article 19' },
    ],
    correctAnswer: 'A',
    keyTakeaway: '',
  };

  // Paragraphs: "Article 14 ensures a = b equality before law." = 9 tokens + correctAnswer "A" = 10
  // OptionsList ("Article 14", "Article 19") and title must NOT be counted.
  assert.equal(countAnswerWords(block), 10);
});
