import type { NBackMode } from '../types/phase5';

// Safe RNG helper supporting deterministic seeds in tests
export type RngFn = () => number;

export function randInt(rng: RngFn, min: number, maxExclusive: number): number {
  return min + Math.floor(rng() * (maxExclusive - min));
}

export function shuffled<T>(items: readonly T[], rng: RngFn): T[] {
  const arr = [...items];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    const tmp = arr[i];
    arr[i] = arr[j];
    arr[j] = tmp;
  }
  return arr;
}

// Safely play subtle Web Audio harmonic chime when user enables sound
export function playSubtleChime(freqHz: number = 660, durationMs: number = 140): void {
  try {
    if (typeof window === 'undefined') return;
    const AudioCtx =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(freqHz, ctx.currentTime);
    gain.gain.setValueAtTime(0.0001, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.08, ctx.currentTime + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + durationMs / 1000);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + durationMs / 1000 + 0.02);
    setTimeout(() => {
      try {
        ctx.close();
      } catch {
        // ignore
      }
    }, durationMs + 100);
  } catch {
    // Web Audio unavailable
  }
}

export const N_BACK_LETTERS = ['A', 'C', 'H', 'K', 'L', 'Q', 'R', 'T'] as const;

export interface NBackTrial {
  stepIndex: number;
  cellIndex: number; // 0..8
  letter: string;
  isPositionMatch: boolean;
  isLetterMatch: boolean;
}

export interface NBackEvaluation {
  totalEvaluatedTrials: number;
  hits: number;
  misses: number;
  falseAlarms: number;
  accuracyPercent: number;
  nextRecommendedN: number;
  tierDeltaLabel: string;
}

export function generateNBackSequence(
  n: number,
  totalTrials: number = 16 + Math.max(1, Math.min(4, n)),
  mode: NBackMode = 'DUAL',
  rng: RngFn = Math.random
): NBackTrial[] {
  const safeN = Math.max(1, Math.min(4, n));
  const count = Math.max(safeN + 6, totalTrials);
  const positions: number[] = new Array(count).fill(0);
  const letters: string[] = new Array(count).fill('A');

  for (let i = 0; i < count; i++) {
    if (i < safeN) {
      positions[i] = randInt(rng, 0, 9);
      letters[i] = N_BACK_LETTERS[randInt(rng, 0, N_BACK_LETTERS.length)];
    } else {
      const forcePosMatch = mode !== 'LETTER_ONLY' && rng() < 0.30;
      const forceLetterMatch = mode !== 'POSITION_ONLY' && rng() < 0.30;

      if (forcePosMatch) {
        positions[i] = positions[i - safeN];
      } else {
        let candidate = randInt(rng, 0, 9);
        if (candidate === positions[i - safeN]) {
          candidate = (candidate + 1 + randInt(rng, 0, 8)) % 9;
        }
        positions[i] = candidate;
      }

      if (forceLetterMatch) {
        letters[i] = letters[i - safeN];
      } else {
        let candidate = N_BACK_LETTERS[randInt(rng, 0, N_BACK_LETTERS.length)];
        if (candidate === letters[i - safeN]) {
          const curIdx = N_BACK_LETTERS.indexOf(candidate);
          const altIdx = (curIdx + 1 + randInt(rng, 0, N_BACK_LETTERS.length - 1)) % N_BACK_LETTERS.length;
          candidate = N_BACK_LETTERS[altIdx];
        }
        letters[i] = candidate;
      }
    }
  }

  return Array.from({ length: count }, (_, idx) => {
    const posMatch = idx >= safeN && positions[idx] === positions[idx - safeN] && mode !== 'LETTER_ONLY';
    const letMatch = idx >= safeN && letters[idx] === letters[idx - safeN] && mode !== 'POSITION_ONLY';
    return {
      stepIndex: idx,
      cellIndex: positions[idx],
      letter: letters[idx],
      isPositionMatch: posMatch,
      isLetterMatch: letMatch,
    };
  });
}

export function evaluateNBackSession(
  currentN: number,
  mode: NBackMode,
  trials: NBackTrial[],
  userPosTaps: Set<number>,
  userLetterTaps: Set<number>
): NBackEvaluation {
  const safeN = Math.max(1, Math.min(4, currentN));
  let hits = 0;
  let misses = 0;
  let falseAlarms = 0;
  let correctRejections = 0;

  const activeChannels = mode === 'DUAL' ? 2 : 1;
  const scored = trials.filter((t) => t.stepIndex >= safeN);

  for (const trial of scored) {
    if (mode !== 'LETTER_ONLY') {
      const tapped = userPosTaps.has(trial.stepIndex);
      if (trial.isPositionMatch && tapped) hits++;
      else if (trial.isPositionMatch && !tapped) misses++;
      else if (!trial.isPositionMatch && tapped) falseAlarms++;
      else correctRejections++;
    }
    if (mode !== 'POSITION_ONLY') {
      const tapped = userLetterTaps.has(trial.stepIndex);
      if (trial.isLetterMatch && tapped) hits++;
      else if (trial.isLetterMatch && !tapped) misses++;
      else if (!trial.isLetterMatch && tapped) falseAlarms++;
      else correctRejections++;
    }
  }

  const totalSignals = scored.length * activeChannels;
  const accuracy =
    totalSignals > 0 ? Math.max(0, Math.min(100, Math.round(((hits + correctRejections) / totalSignals) * 100))) : 0;

  const nextN =
    accuracy >= 85 ? Math.min(4, safeN + 1) : accuracy < 55 ? Math.max(1, safeN - 1) : safeN;

  const deltaLabel =
    nextN > safeN
      ? `Promoted to ${nextN}-Back`
      : nextN < safeN
      ? `Stepped down to ${nextN}-Back`
      : `Holding at ${nextN}-Back`;

  return {
    totalEvaluatedTrials: scored.length,
    hits,
    misses,
    falseAlarms,
    accuracyPercent: accuracy,
    nextRecommendedN: nextN,
    tierDeltaLabel: deltaLabel,
  };
}

export interface CorsiPuzzle {
  gridSize: number;
  span: number;
  reverseMode: boolean;
  sequence: number[];
  expectedInput: number[];
  alphanumericLabels: string[];
}

const ALPHANUMERIC_POOL = [
  'A1', 'B4', 'C7', 'D2', 'E9', 'F5', 'G3', 'H8',
  'J6', 'K2', 'L7', 'M3', 'N5', 'P8', 'R4', 'T1',
  'V9', 'W6', 'X3', 'Z7', 'Q2', 'S5', 'K8', 'R7', 'M9',
];

export function generateCorsiPuzzle(
  gridSize: number = 4,
  span: number = 4,
  reverseMode: boolean = true,
  withAlphanumericLabels: boolean = false,
  rng: RngFn = Math.random
): CorsiPuzzle {
  const safeGrid = Math.max(4, Math.min(5, gridSize));
  const totalCells = safeGrid * safeGrid;
  const safeSpan = Math.min(totalCells, Math.max(4, Math.min(8, span)));
  const allIndices = Array.from({ length: totalCells }, (_, i) => i);
  const sequence = shuffled(allIndices, rng).slice(0, safeSpan);
  const expectedInput = reverseMode ? [...sequence].reverse() : [...sequence];
  const alphanumericLabels = withAlphanumericLabels
    ? shuffled(ALPHANUMERIC_POOL, rng).slice(0, totalCells)
    : [];

  return {
    gridSize: safeGrid,
    span: safeSpan,
    reverseMode,
    sequence,
    expectedInput,
    alphanumericLabels,
  };
}

export interface StroopColorMeta {
  id: 'RED' | 'BLUE' | 'GREEN' | 'AMBER';
  label: string;
  hex: string;
}

export const STROOP_COLORS: StroopColorMeta[] = [
  { id: 'RED', label: 'RED', hex: '#DC2626' },
  { id: 'BLUE', label: 'BLUE', hex: '#2563EB' },
  { id: 'GREEN', label: 'GREEN', hex: '#16A34A' },
  { id: 'AMBER', label: 'AMBER', hex: '#D97706' },
];

export const STROOP_DIRECTIONS = [
  { id: 'UP', label: 'UP', symbol: '↑' },
  { id: 'RIGHT', label: 'RIGHT', symbol: '→' },
  { id: 'DOWN', label: 'DOWN', symbol: '↓' },
  { id: 'LEFT', label: 'LEFT', symbol: '←' },
] as const;

export type StroopRuleId =
  | 'TAP_INK_COLOR'
  | 'TAP_WORD_MEANING'
  | 'TAP_ARROW_DIR'
  | 'TAP_OPPOSITE_DIR';

export const STROOP_RULE_META: Record<StroopRuleId, { badge: string; instruction: string }> = {
  TAP_INK_COLOR: { badge: 'TAP INK COLOR', instruction: 'Tap the INK color, ignore the word' },
  TAP_WORD_MEANING: { badge: 'TAP WORD MEANING', instruction: 'Tap the WORD meaning, ignore ink color' },
  TAP_ARROW_DIR: { badge: 'TAP ARROW DIRECTION', instruction: 'Tap the direction the arrow POINTS' },
  TAP_OPPOSITE_DIR: { badge: 'TAP OPPOSITE DIRECTION', instruction: 'Tap the OPPOSITE direction to the arrow' },
};

export interface StroopTrial {
  id: number;
  isArrowMode: boolean;
  rule: StroopRuleId;
  displayWord: StroopColorMeta;
  inkColor: StroopColorMeta;
  arrowIndex: number;
  expectedChoiceIndex: number;
  choices: string[];
}

export function generateStroopTrial(
  stepIndex: number,
  allowArrowMode: boolean = true,
  previousRule: StroopRuleId | null = null,
  rng: RngFn = Math.random
): StroopTrial {
  const isArrow = allowArrowMode && rng() < 0.35;
  if (!isArrow) {
    const wordIdx = randInt(rng, 0, STROOP_COLORS.length);
    const word = STROOP_COLORS[wordIdx];
    const inkIdx =
      rng() < 0.80
        ? (wordIdx + 1 + randInt(rng, 0, STROOP_COLORS.length - 1)) % STROOP_COLORS.length
        : wordIdx;
    const ink = STROOP_COLORS[inkIdx];

    let rule: StroopRuleId;
    if (previousRule === null) {
      rule = rng() < 0.5 ? 'TAP_INK_COLOR' : 'TAP_WORD_MEANING';
    } else if (rng() < 0.42) {
      rule = previousRule === 'TAP_INK_COLOR' ? 'TAP_WORD_MEANING' : 'TAP_INK_COLOR';
    } else if (previousRule === 'TAP_INK_COLOR' || previousRule === 'TAP_WORD_MEANING') {
      rule = previousRule;
    } else {
      rule = 'TAP_INK_COLOR';
    }

    return {
      id: stepIndex,
      isArrowMode: false,
      rule,
      displayWord: word,
      inkColor: ink,
      arrowIndex: 0,
      expectedChoiceIndex: rule === 'TAP_INK_COLOR' ? inkIdx : wordIdx,
      choices: STROOP_COLORS.map((c) => c.label),
    };
  }

  const arrowIdx = randInt(rng, 0, STROOP_DIRECTIONS.length);
  let rule: StroopRuleId;
  if (previousRule === null) {
    rule = rng() < 0.5 ? 'TAP_ARROW_DIR' : 'TAP_OPPOSITE_DIR';
  } else if (rng() < 0.45) {
    rule = previousRule === 'TAP_ARROW_DIR' ? 'TAP_OPPOSITE_DIR' : 'TAP_ARROW_DIR';
  } else if (previousRule === 'TAP_ARROW_DIR' || previousRule === 'TAP_OPPOSITE_DIR') {
    rule = previousRule;
  } else {
    rule = 'TAP_OPPOSITE_DIR';
  }

  return {
    id: stepIndex,
    isArrowMode: true,
    rule,
    displayWord: STROOP_COLORS[0],
    inkColor: STROOP_COLORS[1],
    arrowIndex: arrowIdx,
    expectedChoiceIndex: rule === 'TAP_ARROW_DIR' ? arrowIdx : (arrowIdx + 2) % 4,
    choices: STROOP_DIRECTIONS.map((d) => `${d.symbol} ${d.label}`),
  };
}
