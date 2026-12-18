import { QuestionPaper } from '../types/exam';

export const DEFAULT_PAPER: QuestionPaper = {
  metadata: {
    id: 'paper-default-01',
    title: 'National Science & Technology Olympiad',
    subject: 'General Science',
    topic: 'Physics, Chemistry & Ecology Core',
    setNumber: '01',
    targetExam: 'Standard Assessment',
    rollNumber: '0000000001',
    bookletNumber: '0000001',
    durationMinutes: 30,
    positiveMarks: 2.0,
    negativeMarks: 0.66,
    unattendedMarks: 0.0,
    msqScoringPolicy: 'ALL_OR_NOTHING',
    createdAt: 1700000000000,
    folderId: 'default',
  },
  questions: [
    {
      id: 'q1',
      num: 1,
      question:
        'Which chemical compound is commonly known as dry ice and sublimes directly into gas at -78.5°C?',
      questionType: 'factual',
      options: {
        a: 'Solid Carbon Dioxide (CO₂)',
        b: 'Solid Nitrogen (N₂)',
        c: 'Solid Carbon Monoxide (CO)',
        d: 'Solid Methane (CH₄)',
      },
      correctAnswer: 'A',
      explanation:
        'Dry ice is the solid form of carbon dioxide (CO₂). Under atmospheric pressure, it sublimes directly into vapor without entering a liquid phase.',
    },
    {
      id: 'q2',
      num: 2,
      question: 'What is the approximate velocity of light in a complete vacuum?',
      questionType: 'factual',
      options: {
        a: '3 × 10⁶ m/s',
        b: '3 × 10⁸ m/s',
        c: '3 × 10¹⁰ m/s',
        d: '1.5 × 10⁸ m/s',
      },
      correctAnswer: 'B',
      explanation:
        'The speed of light in vacuum is defined as exactly 299,792,458 m/s, approximately 3 × 10⁸ m/s.',
    },
    {
      id: 'q3',
      num: 3,
      question:
        'Assertion (A): Graphene exhibits exceptionally high electrical conductivity at room temperature.\nReason (R): Each carbon atom in graphene is sp² hybridized, leaving one delocalized pi-electron free to move across the planar honeycomb lattice.',
      questionType: 'assertion-reason',
      options: {
        a: 'Both (A) and (R) are true, and (R) is the correct explanation of (A).',
        b: 'Both (A) and (R) are true, but (R) is not the correct explanation of (A).',
        c: '(A) is true, but (R) is false.',
        d: '(A) is false, but (R) is true.',
      },
      correctAnswer: 'A',
      explanation:
        'The sp² hybridization in a 2D honeycomb lattice creates conjugated delocalized pi bands with very high electron mobility.',
    },
    {
      id: 'q4',
      num: 4,
      question: 'What is the pH value of pure neutral water at standard room temperature (25°C)?',
      questionType: 'factual',
      options: {
        a: '5.5',
        b: '7.0',
        c: '8.5',
        d: '0.0',
      },
      correctAnswer: 'B',
      explanation:
        'Pure water at 25°C has equal concentrations of H⁺ and OH⁻ ions ($10^{-7}$ mol/L), yielding pH = 7.0.',
    },
    {
      id: 'q5',
      num: 5,
      question:
        'Which of the following organelles in eukaryotic cells generate adenosine triphosphate (ATP) via oxidative phosphorylation?',
      questionType: 'conceptual',
      options: {
        a: 'Endoplasmic Reticulum',
        b: 'Golgi Apparatus',
        c: 'Mitochondria',
        d: 'Lysosome',
      },
      correctAnswer: 'C',
      explanation:
        'Mitochondria house the electron transport chain and ATP synthase along their inner cristae.',
    },
  ],
};
