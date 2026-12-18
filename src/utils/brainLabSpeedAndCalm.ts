import {
  type BrainLabStats,
  type BreathingProtocol,
  EMPTY_BRAIN_LAB_STATS,
} from '../types/phase5';
import { randInt, type RngFn, shuffled } from './brainLabMemoryAndAttention';

export type SchulteMode = 'SCHULTE_5X5' | 'SCHULTE_6X6' | 'TRAIL_5X5';

export const SCHULTE_MODE_META: Record<SchulteMode, { label: string; gridSize: number }> = {
  SCHULTE_5X5: { label: '5×5 Classic (1 → 25)', gridSize: 5 },
  SCHULTE_6X6: { label: '6×6 Wide (1 → 36)', gridSize: 6 },
  TRAIL_5X5: { label: '5×5 Alternating Trail (1→A→2→B…)', gridSize: 5 },
};

export interface SchulteBoard {
  mode: SchulteMode;
  gridSize: number;
  cells: string[];
  expectedOrder: string[];
}

export function generateSchulteBoard(
  mode: SchulteMode,
  rng: RngFn = Math.random
): SchulteBoard {
  const gridSize = SCHULTE_MODE_META[mode].gridSize;
  const total = gridSize * gridSize;
  const expectedOrder: string[] = [];

  if (mode === 'TRAIL_5X5') {
    let num = 1;
    let charCode = 'A'.charCodeAt(0);
    while (expectedOrder.length < total) {
      expectedOrder.push(String(num++));
      if (expectedOrder.length < total) {
        expectedOrder.push(String.fromCharCode(charCode++));
      }
    }
  } else {
    for (let i = 1; i <= total; i++) {
      expectedOrder.push(String(i));
    }
  }

  return {
    mode,
    gridSize,
    cells: shuffled(expectedOrder, rng),
    expectedOrder,
  };
}

export type QuantQuestionType =
  | 'FRACTION_PERCENT'
  | 'COMPOUND_SHIFT'
  | 'FRACTION_COMPARE'
  | 'FAST_APPROX';

export const QUANT_BADGE_MAP: Record<QuantQuestionType, string> = {
  FRACTION_PERCENT: 'FRACTION → %',
  COMPOUND_SHIFT: 'COMPOUND % SHIFT',
  FRACTION_COMPARE: 'RATIO DUEL',
  FAST_APPROX: 'FAST APPROX',
};

export interface QuantQuestion {
  id: number;
  type: QuantQuestionType;
  prompt: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

const QUANT_BENCHMARKS = [
  { num: 1, den: 6, pctText: '16.67%' },
  { num: 1, den: 7, pctText: '14.28%' },
  { num: 2, den: 7, pctText: '28.57%' },
  { num: 3, den: 7, pctText: '42.86%' },
  { num: 1, den: 8, pctText: '12.50%' },
  { num: 3, den: 8, pctText: '37.50%' },
  { num: 5, den: 8, pctText: '62.50%' },
  { num: 7, den: 8, pctText: '87.50%' },
  { num: 4, den: 9, pctText: '44.44%' },
  { num: 5, den: 9, pctText: '55.56%' },
  { num: 2, den: 11, pctText: '18.18%' },
  { num: 5, den: 12, pctText: '41.67%' },
  { num: 7, den: 12, pctText: '58.33%' },
  { num: 1, den: 15, pctText: '6.67%' },
];

export function generateQuantQuestion(id: number, rng: RngFn = Math.random): QuantQuestion {
  const kinds: QuantQuestionType[] = [
    'FRACTION_PERCENT',
    'COMPOUND_SHIFT',
    'FRACTION_COMPARE',
    'FAST_APPROX',
  ];
  const kind = kinds[randInt(rng, 0, kinds.length)];

  if (kind === 'FRACTION_PERCENT') {
    const target = QUANT_BENCHMARKS[randInt(rng, 0, QUANT_BENCHMARKS.length)];
    const distractors = shuffled(
      QUANT_BENCHMARKS.filter((b) => b.pctText !== target.pctText).map((b) => b.pctText),
      rng
    ).slice(0, 3);
    const options = shuffled([target.pctText, ...distractors], rng);
    return {
      id,
      type: kind,
      prompt: `Closest percentage equivalent of ${target.num} / ${target.den} ?`,
      options,
      correctIndex: options.indexOf(target.pctText),
      explanation: `1/${target.den} ≈ ${(100 / target.den).toFixed(2)}%, so ${target.num}/${target.den} ≈ ${target.pctText}.`,
    };
  }

  if (kind === 'COMPOUND_SHIFT') {
    const shifts = [-25, -20, -15, -10, 10, 15, 20, 25, 30];
    const a = shifts[randInt(rng, 0, shifts.length)];
    const b = shifts[randInt(rng, 0, shifts.length)];
    const net = a + b + (a * b) / 100;
    const fmt = (v: number): string => {
      const r = Math.round(v * 100) / 100;
      const prefix = r > 0 ? '+' : '';
      return Number.isInteger(r) ? `${prefix}${r}%` : `${prefix}${r.toFixed(2)}%`;
    };
    const correctStr = fmt(net);
    const distractors = Array.from(
      new Set([fmt(a + b), fmt(net + 4), fmt(net - 4), fmt(net + 2.5), fmt(-net)])
    )
      .filter((x) => x !== correctStr)
      .slice(0, 3);
    const options = shuffled([correctStr, ...distractors], rng);
    return {
      id,
      type: kind,
      prompt: `A value changes by ${a > 0 ? `+${a}%` : `${a}%`}, then by ${b > 0 ? `+${b}%` : `${b}%`}. Net % change?`,
      options,
      correctIndex: options.indexOf(correctStr),
      explanation: `Successive formula: a + b + (ab)/100 = ${a} + ${b} + (${a * b})/100 = ${correctStr}.`,
    };
  }

  if (kind === 'FRACTION_COMPARE') {
    let n1 = 7;
    let d1 = 13;
    let n2 = 8;
    let d2 = 15;
    for (let guard = 0; guard < 150; guard++) {
      const cd1 = randInt(rng, 13, 35);
      const cn1 = randInt(rng, 7, cd1 - 1);
      const cd2 = randInt(rng, 13, 35);
      const cn2 = randInt(rng, 7, cd2 - 1);
      const lhs = cn1 * cd2;
      const rhs = cn2 * cd1;
      const diff = Math.abs(cn1 / cd1 - cn2 / cd2);
      if (lhs !== rhs && diff >= 0.012 && diff <= 0.12) {
        n1 = cn1;
        d1 = cd1;
        n2 = cn2;
        d2 = cd2;
        break;
      }
    }
    const f1 = `${n1}/${d1}`;
    const f2 = `${n2}/${d2}`;
    const lhs = n1 * d2;
    const rhs = n2 * d1;
    const larger = lhs > rhs ? f1 : f2;
    const options = [f1, f2, 'Both are equal', 'Cannot be compared'];
    return {
      id,
      type: kind,
      prompt: `Which fraction is strictly LARGER: ${f1} or ${f2} ?`,
      options,
      correctIndex: options.indexOf(larger),
      explanation: `Cross-multiply: ${n1} × ${d2} = ${lhs} vs ${n2} × ${d1} = ${rhs}. So ${larger} is larger.`,
    };
  }

  const pctOptions = [12, 15, 18, 22, 24, 28, 35, 45];
  const pct = pctOptions[randInt(rng, 0, pctOptions.length)];
  const base = randInt(rng, 12, 48) * 10 + randInt(rng, 1, 9);
  const exact = (pct * base) / 100;
  const rounded = Math.round(exact);
  const correctStr = `~${rounded}`;
  const distractors = Array.from(
    new Set([
      `~${Math.max(1, Math.round(rounded * 0.78))}`,
      `~${Math.round(rounded * 1.24)}`,
      `~${rounded + 19}`,
    ])
  )
    .filter((x) => x !== correctStr)
    .slice(0, 3);
  const options = shuffled([correctStr, ...distractors], rng);
  return {
    id,
    type: kind,
    prompt: `Closest integer to ${pct}% of ${base} ?`,
    options,
    correctIndex: options.indexOf(correctStr),
    explanation: `${pct}% of ${base} = ${exact.toFixed(2)}, closest to ${rounded}.`,
  };
}

export interface BreathingPhaseSample {
  cueLabel: string;
  subCue: string;
  phaseIndex: number;
  secondsRemainingInPhase: number;
  ringScale: number;
  cycleCount: number;
}

function easeInOut(t: number): number {
  const c = Math.max(0, Math.min(1, t));
  return c * c * (3 - 2 * c);
}

export function sampleBreathingState(
  protocol: BreathingProtocol,
  elapsedMillis: number
): BreathingPhaseSample {
  const safeMs = Math.max(0, elapsedMillis);
  if (protocol === 'BOX_4_4_4_4') {
    const cycleMs = 16000;
    const cycle = Math.floor(safeMs / cycleMs);
    const inCycle = safeMs % cycleMs;
    const phase = Math.floor(inCycle / 4000);
    const p = (inCycle % 4000) / 4000;
    const remSec = Math.max(1, Math.min(4, Math.ceil((4000 - (inCycle % 4000)) / 1000)));
    if (phase === 0) {
      return {
        cueLabel: 'Inhale',
        subCue: 'Draw air in smoothly through the nose',
        phaseIndex: 0,
        secondsRemainingInPhase: remSec,
        ringScale: 0.42 + 0.50 * easeInOut(p),
        cycleCount: cycle,
      };
    }
    if (phase === 1) {
      return {
        cueLabel: 'Hold',
        subCue: 'Keep shoulders relaxed and jaw soft',
        phaseIndex: 1,
        secondsRemainingInPhase: remSec,
        ringScale: 0.92,
        cycleCount: cycle,
      };
    }
    if (phase === 2) {
      return {
        cueLabel: 'Exhale',
        subCue: 'Release breath slowly and steadily',
        phaseIndex: 2,
        secondsRemainingInPhase: remSec,
        ringScale: 0.92 - 0.50 * easeInOut(p),
        cycleCount: cycle,
      };
    }
    return {
      cueLabel: 'Hold Empty',
      subCue: 'Rest softly before the next cycle',
      phaseIndex: 3,
      secondsRemainingInPhase: remSec,
      ringScale: 0.42,
      cycleCount: cycle,
    };
  }

  if (protocol === 'CYCLIC_SIGH') {
    const cycleMs = 10000;
    const cycle = Math.floor(safeMs / cycleMs);
    const inCycle = safeMs % cycleMs;
    if (inCycle < 2500) {
      return {
        cueLabel: 'Inhale',
        subCue: 'Draw air in smoothly through the nose',
        phaseIndex: 0,
        secondsRemainingInPhase: Math.max(1, Math.ceil((2500 - inCycle) / 1000)),
        ringScale: 0.40 + 0.36 * easeInOut(inCycle / 2500),
        cycleCount: cycle,
      };
    }
    if (inCycle < 4000) {
      return {
        cueLabel: 'Top-Up Inhale',
        subCue: 'Take one short extra sip of air',
        phaseIndex: 1,
        secondsRemainingInPhase: Math.max(1, Math.ceil((4000 - inCycle) / 1000)),
        ringScale: 0.76 + 0.18 * easeInOut((inCycle - 2500) / 1500),
        cycleCount: cycle,
      };
    }
    return {
      cueLabel: 'Exhale',
      subCue: 'Release breath slowly and steadily',
      phaseIndex: 2,
      secondsRemainingInPhase: Math.max(1, Math.ceil((10000 - inCycle) / 1000)),
      ringScale: 0.94 - 0.54 * easeInOut((inCycle - 4000) / 6000),
      cycleCount: cycle,
    };
  }

  // CALM_4_7_8
  const cycleMs = 19000;
  const cycle = Math.floor(safeMs / cycleMs);
  const inCycle = safeMs % cycleMs;
  if (inCycle < 4000) {
    return {
      cueLabel: 'Inhale',
      subCue: 'Draw air in smoothly through the nose',
      phaseIndex: 0,
      secondsRemainingInPhase: Math.max(1, Math.ceil((4000 - inCycle) / 1000)),
      ringScale: 0.42 + 0.50 * easeInOut(inCycle / 4000),
      cycleCount: cycle,
    };
  }
  if (inCycle < 11000) {
    return {
      cueLabel: 'Hold',
      subCue: 'Keep shoulders relaxed and jaw soft',
      phaseIndex: 1,
      secondsRemainingInPhase: Math.max(1, Math.ceil((11000 - inCycle) / 1000)),
      ringScale: 0.92,
      cycleCount: cycle,
    };
  }
  return {
    cueLabel: 'Exhale',
    subCue: 'Release breath slowly and steadily',
    phaseIndex: 2,
    secondsRemainingInPhase: Math.max(1, Math.ceil((19000 - inCycle) / 1000)),
    ringScale: 0.92 - 0.50 * easeInOut((inCycle - 11000) / 8000),
    cycleCount: cycle,
  };
}

export const SOFT_RESET_STEPS = [
  {
    title: '20-20-20 Far Gaze',
    prompt: 'Look away from your screen toward an object at least 20 feet (6 meters) away. Let your eyes unfocus gently.',
    durationSeconds: 20,
  },
  {
    title: 'Shoulder & Jaw Release',
    prompt: 'Drop your shoulders away from your ears, unclench your back teeth, and let your hands rest open.',
    durationSeconds: 20,
  },
  {
    title: 'Slow Blink & Reset',
    prompt: 'Blink slowly 4–5 times to rehydrate your eyes, take one quiet breath, and return with clear attention.',
    durationSeconds: 20,
  },
];

export interface ZenLogicPuzzle {
  size: 4 | 6;
  boxRows: number;
  boxCols: number;
  givens: number[];
  solution: number[];
}

export function countZenSolutions(
  grid: number[],
  size: number,
  boxRows: number,
  boxCols: number,
  limit: number = 2
): number {
  const work = [...grid];
  let solutions = 0;

  const findNextEmpty = (): [number, number] | null => {
    let bestIdx = -1;
    let bestMask = 0;
    let bestCount = Number.MAX_SAFE_INTEGER;

    for (let idx = 0; idx < work.length; idx++) {
      if (work[idx] !== 0) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const br = Math.floor(r / boxRows) * boxRows;
      const bc = Math.floor(c / boxCols) * boxCols;

      let usedMask = 0;
      for (let k = 0; k < size; k++) {
        const rv = work[r * size + k];
        if (rv !== 0) usedMask |= 1 << rv;
        const cv = work[k * size + c];
        if (cv !== 0) usedMask |= 1 << cv;
      }
      for (let dr = 0; dr < boxRows; dr++) {
        for (let dc = 0; dc < boxCols; dc++) {
          const bv = work[(br + dr) * size + (bc + dc)];
          if (bv !== 0) usedMask |= 1 << bv;
        }
      }

      let candMask = 0;
      let candCount = 0;
      for (let v = 1; v <= size; v++) {
        if (((usedMask >> v) & 1) === 0) {
          candMask |= 1 << v;
          candCount++;
        }
      }
      if (candCount === 0) return [idx, 0];
      if (candCount < bestCount) {
        bestCount = candCount;
        bestIdx = idx;
        bestMask = candMask;
        if (candCount === 1) break;
      }
    }
    return bestIdx === -1 ? null : [bestIdx, bestMask];
  };

  const dfs = () => {
    if (solutions >= limit) return;
    const next = findNextEmpty();
    if (!next) {
      solutions++;
      return;
    }
    const [idx, candMask] = next;
    if (candMask === 0) return;
    for (let v = 1; v <= size; v++) {
      if (((candMask >> v) & 1) !== 0) {
        work[idx] = v;
        dfs();
        work[idx] = 0;
        if (solutions >= limit) return;
      }
    }
  };

  dfs();
  return solutions;
}

export function generateZenLogicPuzzle(size: 4 | 6 = 4, rng: RngFn = Math.random): ZenLogicPuzzle {
  const safeSize: 4 | 6 = size === 6 ? 6 : 4;
  const boxRows = 2;
  const boxCols = safeSize === 6 ? 3 : 2;

  const base = new Array<number>(safeSize * safeSize);
  for (let r = 0; r < safeSize; r++) {
    for (let c = 0; c < safeSize; c++) {
      base[r * safeSize + c] = ((r * boxCols + Math.floor(r / boxRows) + c) % safeSize) + 1;
    }
  }
  const symbols = shuffled(Array.from({ length: safeSize }, (_, i) => i + 1), rng);
  for (let i = 0; i < base.length; i++) {
    base[i] = symbols[base[i] - 1];
  }

  const numBands = safeSize / boxRows;
  const bandOrder = shuffled(Array.from({ length: numBands }, (_, i) => i), rng);
  const rowMap = bandOrder.flatMap((band) =>
    shuffled(Array.from({ length: boxRows }, (_, i) => band * boxRows + i), rng)
  );

  const numStacks = safeSize / boxCols;
  const stackOrder = shuffled(Array.from({ length: numStacks }, (_, i) => i), rng);
  const colMap = stackOrder.flatMap((stack) =>
    shuffled(Array.from({ length: boxCols }, (_, i) => stack * boxCols + i), rng)
  );

  const solution = new Array<number>(safeSize * safeSize);
  for (let r = 0; r < safeSize; r++) {
    for (let c = 0; c < safeSize; c++) {
      solution[r * safeSize + c] = base[rowMap[r] * safeSize + colMap[c]];
    }
  }

  const givens = [...solution];
  const targetBlanks = safeSize === 4 ? 9 : 18;
  const indices = shuffled(Array.from({ length: safeSize * safeSize }, (_, i) => i), rng);
  let removed = 0;

  for (const idx of indices) {
    if (removed >= targetBlanks) break;
    const backup = givens[idx];
    givens[idx] = 0;
    if (countZenSolutions(givens, safeSize, boxRows, boxCols, 2) === 1) {
      removed++;
    } else {
      givens[idx] = backup;
    }
  }

  return { size: safeSize, boxRows, boxCols, givens, solution };
}

export function isZenGridSolvedCorrectly(
  board: number[],
  size: number,
  boxRows: number,
  boxCols: number
): boolean {
  if (board.length !== size * size || board.some((v) => v < 1 || v > size)) return false;
  const fullMask = (1 << (size + 1)) - 2;
  for (let i = 0; i < size; i++) {
    let rowMask = 0;
    let colMask = 0;
    for (let j = 0; j < size; j++) {
      rowMask |= 1 << board[i * size + j];
      colMask |= 1 << board[j * size + i];
    }
    if (rowMask !== fullMask || colMask !== fullMask) return false;
  }
  for (let br = 0; br < size; br += boxRows) {
    for (let bc = 0; bc < size; bc += boxCols) {
      let boxMask = 0;
      for (let dr = 0; dr < boxRows; dr++) {
        for (let dc = 0; dc < boxCols; dc++) {
          boxMask |= 1 << board[(br + dr) * size + (bc + dc)];
        }
      }
      if (boxMask !== fullMask) return false;
    }
  }
  return true;
}

function minPositive(a: number, b: number): number {
  if (a <= 0) return b;
  if (b <= 0) return a;
  return Math.min(a, b);
}

export function mergeBrainLabStats(
  existing: BrainLabStats = EMPTY_BRAIN_LAB_STATS,
  incoming: BrainLabStats = EMPTY_BRAIN_LAB_STATS
): BrainLabStats {
  return {
    bestNBackTier: Math.max(existing.bestNBackTier || 1, incoming.bestNBackTier || 1),
    bestNBackAccuracy: Math.max(existing.bestNBackAccuracy || 0, incoming.bestNBackAccuracy || 0),
    bestCorsiForwardSpan: Math.max(existing.bestCorsiForwardSpan || 0, incoming.bestCorsiForwardSpan || 0),
    bestCorsiReverseSpan: Math.max(existing.bestCorsiReverseSpan || 0, incoming.bestCorsiReverseSpan || 0),
    bestStroopAccuracy: Math.max(existing.bestStroopAccuracy || 0, incoming.bestStroopAccuracy || 0),
    bestStroopReactionMs: minPositive(existing.bestStroopReactionMs || 0, incoming.bestStroopReactionMs || 0),
    syllogismSolved: Math.max(existing.syllogismSolved || 0, incoming.syllogismSolved || 0),
    syllogismCorrect: Math.max(existing.syllogismCorrect || 0, incoming.syllogismCorrect || 0),
    reasoningStreak:
      (incoming.lastUpdatedAtMillis || 0) > (existing.lastUpdatedAtMillis || 0)
        ? incoming.reasoningStreak || 0
        : existing.reasoningStreak || 0,
    bestReasoningStreak: Math.max(existing.bestReasoningStreak || 0, incoming.bestReasoningStreak || 0),
    constraintSolved: Math.max(existing.constraintSolved || 0, incoming.constraintSolved || 0),
    argumentSolved: Math.max(existing.argumentSolved || 0, incoming.argumentSolved || 0),
    dataSufficiencySolved: Math.max(existing.dataSufficiencySolved || 0, incoming.dataSufficiencySolved || 0),
    bestSchulte5x5Ms: minPositive(existing.bestSchulte5x5Ms || 0, incoming.bestSchulte5x5Ms || 0),
    bestSchulte6x6Ms: minPositive(existing.bestSchulte6x6Ms || 0, incoming.bestSchulte6x6Ms || 0),
    bestTrail5x5Ms: minPositive(existing.bestTrail5x5Ms || 0, incoming.bestTrail5x5Ms || 0),
    bestQuantBlitzScore: Math.max(existing.bestQuantBlitzScore || 0, incoming.bestQuantBlitzScore || 0),
    calmSessionsCompleted: Math.max(existing.calmSessionsCompleted || 0, incoming.calmSessionsCompleted || 0),
    zenGridsCompleted: Math.max(existing.zenGridsCompleted || 0, incoming.zenGridsCompleted || 0),
    sudokuSolved: Math.max(existing.sudokuSolved || 0, incoming.sudokuSolved || 0),
    relatedLogicSolved: Math.max(existing.relatedLogicSolved || 0, incoming.relatedLogicSolved || 0),
    totalCognitiveSeconds: Math.max(existing.totalCognitiveSeconds || 0, incoming.totalCognitiveSeconds || 0),
    totalCalmSeconds: Math.max(existing.totalCalmSeconds || 0, incoming.totalCalmSeconds || 0),
    lastUpdatedAtMillis: Math.max(existing.lastUpdatedAtMillis || 0, incoming.lastUpdatedAtMillis || 0),
  };
}
