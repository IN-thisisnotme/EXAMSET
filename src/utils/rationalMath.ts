import { AnswerKeyMatcher } from './answerKeyMatcher';
import type { MsqScoringPolicy, QuestionItem } from '../types/exam';

export type MarkingSchemeId = 'CUSTOM' | 'UPSC_GS_I' | 'UPSC_CSAT_II';

export interface MarkingSchemeDefinition {
  id: MarkingSchemeId;
  label: string;
  shortLabel: string;
  posNum: number;
  posDen: number;
  negNum: number;
  negDen: number;
  displayPositive: number;
  displayNegative: number;
}

export const MARKING_SCHEMES: Record<MarkingSchemeId, MarkingSchemeDefinition> = {
  CUSTOM: {
    id: 'CUSTOM',
    label: 'Custom Marking',
    shortLabel: 'Custom',
    posNum: 4,
    posDen: 1,
    negNum: 1,
    negDen: 1,
    displayPositive: 4.0,
    displayNegative: 1.0,
  },
  UPSC_GS_I: {
    id: 'UPSC_GS_I',
    label: 'UPSC GS Paper I (+2, −2/3)',
    shortLabel: 'GS I (+2 / −2/3)',
    posNum: 2,
    posDen: 1,
    negNum: 2,
    negDen: 3,
    displayPositive: 2.0,
    displayNegative: 2 / 3,
  },
  UPSC_CSAT_II: {
    id: 'UPSC_CSAT_II',
    label: 'UPSC CSAT Paper II (+2.5, −5/6)',
    shortLabel: 'CSAT II (+2.5 / −5/6)',
    posNum: 5,
    posDen: 2,
    negNum: 5,
    negDen: 6,
    displayPositive: 2.5,
    displayNegative: 5 / 6,
  },
};

export function normalizeMarkingSchemeId(raw: unknown): MarkingSchemeId {
  if (typeof raw !== 'string') return 'CUSTOM';
  const upper = raw.trim().toUpperCase();
  if (upper === 'UPSC_GS_I') return 'UPSC_GS_I';
  if (upper === 'UPSC_CSAT_II') return 'UPSC_CSAT_II';
  return 'CUSTOM';
}

function gcd(a: number, b: number): number {
  let x = Math.abs(Math.trunc(a));
  let y = Math.abs(Math.trunc(b));
  while (y !== 0) {
    const t = x % y;
    x = y;
    y = t;
  }
  return x === 0 ? 1 : x;
}

export class Fraction {
  readonly numerator: number;
  readonly denominator: number;

  private constructor(numerator: number, denominator: number) {
    this.numerator = numerator;
    this.denominator = denominator;
  }

  static readonly ZERO = new Fraction(0, 1);
  static readonly ONE = new Fraction(1, 1);

  static of(numerator: number, denominator: number = 1): Fraction {
    if (denominator === 0) {
      throw new Error('Fraction denominator cannot be zero');
    }
    if (numerator === 0) return Fraction.ZERO;
    const sign = denominator < 0 ? -1 : 1;
    const n = Math.trunc(numerator) * sign;
    const d = Math.abs(Math.trunc(denominator));
    const g = gcd(n, d);
    return new Fraction(n / g, d / g);
  }

  static fromDecimal(value: number, snapThirdsAndSixths: boolean = false): Fraction {
    if (!Number.isFinite(value) || value === 0) return Fraction.ZERO;
    const sign = value < 0 ? -1 : 1;
    const absVal = Math.abs(value);

    if (snapThirdsAndSixths) {
      const thirdApprox = Math.round(absVal * 3);
      if (Math.abs(absVal - thirdApprox / 3) < 0.011 && thirdApprox % 3 !== 0) {
        return Fraction.of(sign * thirdApprox, 3);
      }

      const sixthApprox = Math.round(absVal * 6);
      if (Math.abs(absVal - sixthApprox / 6) < 0.011 && sixthApprox % 6 !== 0) {
        return Fraction.of(sign * sixthApprox, 6);
      }
    }

    const scaled = Math.round(absVal * 10000);
    return Fraction.of(sign * scaled, 10000);
  }

  plus(other: Fraction): Fraction {
    return Fraction.of(
      this.numerator * other.denominator + other.numerator * this.denominator,
      this.denominator * other.denominator
    );
  }

  minus(other: Fraction): Fraction {
    return Fraction.of(
      this.numerator * other.denominator - other.numerator * this.denominator,
      this.denominator * other.denominator
    );
  }

  times(other: Fraction): Fraction {
    return Fraction.of(
      this.numerator * other.numerator,
      this.denominator * other.denominator
    );
  }

  toNumber(): number {
    return this.numerator / this.denominator;
  }

  toRoundedTwoDecimals(): number {
    return Math.round(((this.numerator * 100) / this.denominator) + Number.EPSILON) / 100;
  }

  isWhole(): boolean {
    return this.denominator === 1;
  }

  formatExact(): string {
    if (this.denominator === 1) return String(this.numerator);
    const sign = this.numerator < 0 ? '−' : '';
    const absNum = Math.abs(this.numerator);
    const whole = Math.floor(absNum / this.denominator);
    const rem = absNum % this.denominator;
    return whole > 0
      ? `${sign}${whole} ${rem}/${this.denominator}`
      : `${sign}${rem}/${this.denominator}`;
  }
}

export interface ResolvedMarkingFractions {
  scheme: MarkingSchemeId;
  positive: Fraction;
  negative: Fraction;
  unattended: Fraction;
}

export function resolvePaperMarking(
  markingScheme: MarkingSchemeId | undefined,
  positiveMarks: number | undefined,
  negativeMarks: number | undefined,
  unattendedMarks: number | undefined = 0
): ResolvedMarkingFractions {
  const scheme = normalizeMarkingSchemeId(markingScheme);
  const def = MARKING_SCHEMES[scheme];
  const positive =
    scheme === 'CUSTOM'
      ? Fraction.fromDecimal(positiveMarks && positiveMarks > 0 ? positiveMarks : 4.0)
      : Fraction.of(def.posNum, def.posDen);
  const negative =
    scheme === 'CUSTOM'
      ? Fraction.fromDecimal(
          negativeMarks !== undefined && negativeMarks >= 0 ? negativeMarks : 1.0
        )
      : Fraction.of(def.negNum, def.negDen);
  const unattended = Fraction.fromDecimal(
    unattendedMarks !== undefined && unattendedMarks >= 0 ? unattendedMarks : 0.0
  );
  return { scheme, positive, negative, unattended };
}

export interface ExactPaperScore {
  netMarks: Fraction;
  maxMarks: Fraction;
  score: number;
  maxScore: number;
  correctCount: number;
  partialCount: number;
  incorrectCount: number;
  unansweredCount: number;
}

export function scorePaperExact(
  questions: QuestionItem[],
  answers: Record<number, string>,
  markingScheme: MarkingSchemeId | undefined,
  positiveMarks: number | undefined,
  negativeMarks: number | undefined,
  unattendedMarks: number | undefined = 0,
  msqPolicy: MsqScoringPolicy = 'ALL_OR_NOTHING'
): ExactPaperScore {
  const resolved = resolvePaperMarking(
    markingScheme,
    positiveMarks,
    negativeMarks,
    unattendedMarks
  );

  let net = Fraction.ZERO;
  let max = Fraction.ZERO;
  let correctCount = 0;
  let partialCount = 0;
  let incorrectCount = 0;
  let unansweredCount = 0;

  for (const q of questions) {
    max = max.plus(resolved.positive);
    const userRaw = answers[q.num];

    if (q.isNeutralized) {
      correctCount++;
      net = net.plus(resolved.positive);
      continue;
    }

    const official = AnswerKeyMatcher.parseSelectedLetters(q.correctAnswer);
    const selected = AnswerKeyMatcher.parseSelectedLetters(userRaw);

    if (selected.length === 0) {
      unansweredCount++;
      net = net.minus(resolved.unattended);
      continue;
    }

    if (official.length === 0) {
      unansweredCount++;
      continue;
    }

    const officialSet = new Set(official);
    const chosenCorrect = selected.filter((l) => officialSet.has(l)).length;
    const chosenWrong = selected.filter((l) => !officialSet.has(l)).length;

    if (chosenWrong === 0 && chosenCorrect === official.length) {
      correctCount++;
      net = net.plus(resolved.positive);
    } else if (
      msqPolicy === 'PARTIAL_STRICT' &&
      official.length >= 2 &&
      chosenWrong === 0 &&
      chosenCorrect > 0 &&
      chosenCorrect < official.length
    ) {
      partialCount++;
      net = net.plus(resolved.positive.times(Fraction.of(chosenCorrect, official.length)));
    } else {
      incorrectCount++;
      net = net.minus(resolved.negative);
    }
  }

  return {
    netMarks: net,
    maxMarks: max,
    score: net.toRoundedTwoDecimals(),
    maxScore: max.toRoundedTwoDecimals(),
    correctCount,
    partialCount,
    incorrectCount,
    unansweredCount,
  };
}
