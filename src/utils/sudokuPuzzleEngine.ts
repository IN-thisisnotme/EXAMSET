export type SudokuVariantId =
  | 'CLASSIC_9X9'
  | 'MINI_6X6'
  | 'MINI_4X4'
  | 'X_SUDOKU_9X9'
  | 'KILLER_6X6'
  | 'KILLER_4X4';

export type SudokuDifficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'EXTREME' | 'TORTURE';

export interface SudokuVariantMeta {
  id: SudokuVariantId;
  title: string;
  shortTitle: string;
  size: 4 | 6 | 9;
  boxRows: number;
  boxCols: number;
  isDiagonal: boolean;
  isKiller: boolean;
  subtitle: string;
}

export const SUDOKU_VARIANTS: SudokuVariantMeta[] = [
  {
    id: 'CLASSIC_9X9',
    title: 'Classic 9×9',
    shortTitle: '9×9',
    size: 9,
    boxRows: 3,
    boxCols: 3,
    isDiagonal: false,
    isKiller: false,
    subtitle: 'Digits 1–9 once in every row, column, and 3×3 region.',
  },
  {
    id: 'MINI_6X6',
    title: 'Mini 6×6',
    shortTitle: '6×6',
    size: 6,
    boxRows: 2,
    boxCols: 3,
    isDiagonal: false,
    isKiller: false,
    subtitle: 'Fast 6×6 warmup with 2×3 blocks.',
  },
  {
    id: 'MINI_4X4',
    title: 'Mini 4×4',
    shortTitle: '4×4',
    size: 4,
    boxRows: 2,
    boxCols: 2,
    isDiagonal: false,
    isKiller: false,
    subtitle: 'Bite-size 4×4 focus grid with 2×2 blocks.',
  },
  {
    id: 'X_SUDOKU_9X9',
    title: 'X-Sudoku 9×9',
    shortTitle: 'X-9×9',
    size: 9,
    boxRows: 3,
    boxCols: 3,
    isDiagonal: true,
    isKiller: false,
    subtitle: 'Standard 9×9 rules plus both main diagonals contain 1–9.',
  },
  {
    id: 'KILLER_6X6',
    title: 'Killer 6×6',
    shortTitle: 'Kill 6',
    size: 6,
    boxRows: 2,
    boxCols: 3,
    isDiagonal: false,
    isKiller: true,
    subtitle: '6×6 grid where dashed cages sum to their target without repeats.',
  },
  {
    id: 'KILLER_4X4',
    title: 'Killer 4×4',
    shortTitle: 'Kill 4',
    size: 4,
    boxRows: 2,
    boxCols: 2,
    isDiagonal: false,
    isKiller: true,
    subtitle: '4×4 grid where dashed cages sum to their target without repeats.',
  },
];

export interface KillerCage {
  id: number;
  cells: number[];
  targetSum: number;
}

export interface SudokuPuzzle {
  variant: SudokuVariantMeta;
  difficulty: SudokuDifficulty;
  size: 4 | 6 | 9;
  boxRows: number;
  boxCols: number;
  isDiagonal: boolean;
  givens: number[];
  solution: number[];
  cages: KillerCage[];
  cageIndexByCell: number[];
}

function shuffled<T>(arr: readonly T[], rng: () => number): T[] {
  const out = [...arr];
  for (let i = out.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [out[i], out[j]] = [out[j], out[i]];
  }
  return out;
}

function popCount(mask: number): number {
  let x = mask;
  let c = 0;
  while (x !== 0) {
    x &= x - 1;
    c++;
  }
  return c;
}

function targetClueCount(variant: SudokuVariantId, difficulty: SudokuDifficulty): number {
  const map: Record<SudokuVariantId, Record<SudokuDifficulty, number>> = {
    MINI_4X4: { EASY: 8, MEDIUM: 6, HARD: 5, EXTREME: 4, TORTURE: 4 },
    MINI_6X6: { EASY: 18, MEDIUM: 14, HARD: 11, EXTREME: 9, TORTURE: 7 },
    CLASSIC_9X9: { EASY: 40, MEDIUM: 32, HARD: 26, EXTREME: 22, TORTURE: 17 },
    X_SUDOKU_9X9: { EASY: 36, MEDIUM: 29, HARD: 23, EXTREME: 19, TORTURE: 15 },
    KILLER_4X4: { EASY: 5, MEDIUM: 2, HARD: 0, EXTREME: 0, TORTURE: 0 },
    KILLER_6X6: { EASY: 13, MEDIUM: 7, HARD: 2, EXTREME: 0, TORTURE: 0 },
  };
  return map[variant][difficulty];
}

function generateSolvedStandardGrid(
  size: number,
  boxRows: number,
  boxCols: number,
  rng: () => number
): number[] {
  const base = new Array<number>(size * size);
  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      base[r * size + c] = ((r * boxCols + Math.floor(r / boxRows) + c) % size) + 1;
    }
  }
  const syms = shuffled(Array.from({ length: size }, (_, i) => i + 1), rng);
  for (let i = 0; i < base.length; i++) base[i] = syms[base[i] - 1];

  const bands = shuffled(Array.from({ length: size / boxRows }, (_, i) => i), rng);
  const rowMap = bands.flatMap((b) =>
    shuffled(Array.from({ length: boxRows }, (_, k) => b * boxRows + k), rng)
  );
  const stacks = shuffled(Array.from({ length: size / boxCols }, (_, i) => i), rng);
  const colMap = stacks.flatMap((s) =>
    shuffled(Array.from({ length: boxCols }, (_, k) => s * boxCols + k), rng)
  );

  const out = new Array<number>(size * size);
  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      out[r * size + c] = base[rowMap[r] * size + colMap[c]];
    }
  }
  return out;
}

function generateSolvedDiagonalGrid(
  size: number,
  boxRows: number,
  boxCols: number,
  rng: () => number
): number[] {
  const grid = new Array<number>(size * size).fill(0);
  const rowMask = new Array<number>(size).fill(0);
  const colMask = new Array<number>(size).fill(0);
  const boxMask = new Array<number>(size).fill(0);
  let mainDiagMask = 0;
  let antiDiagMask = 0;
  const fullMask = ((1 << size) - 1) << 1;

  const boxId = (r: number, c: number) =>
    Math.floor(r / boxRows) * (size / boxCols) + Math.floor(c / boxCols);

  const backtrack = (): boolean => {
    let bestIdx = -1;
    let bestAvail = 0;
    let bestCount = 999;

    for (let idx = 0; idx < grid.length; idx++) {
      if (grid[idx] !== 0) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const b = boxId(r, c);
      let used = rowMask[r] | colMask[c] | boxMask[b];
      if (r === c) used |= mainDiagMask;
      if (r + c === size - 1) used |= antiDiagMask;
      const avail = fullMask & ~used;
      const cnt = popCount(avail);
      if (cnt === 0) return false;
      if (cnt < bestCount) {
        bestCount = cnt;
        bestIdx = idx;
        bestAvail = avail;
        if (cnt === 1) break;
      }
    }
    if (bestIdx === -1) return true;

    const r = Math.floor(bestIdx / size);
    const c = bestIdx % size;
    const b = boxId(r, c);
    const cands = shuffled(
      Array.from({ length: size }, (_, i) => i + 1).filter((v) => ((bestAvail >> v) & 1) === 1),
      rng
    );

    for (const v of cands) {
      const bit = 1 << v;
      grid[bestIdx] = v;
      rowMask[r] |= bit;
      colMask[c] |= bit;
      boxMask[b] |= bit;
      if (r === c) mainDiagMask |= bit;
      if (r + c === size - 1) antiDiagMask |= bit;

      if (backtrack()) return true;

      grid[bestIdx] = 0;
      rowMask[r] &= ~bit;
      colMask[c] &= ~bit;
      boxMask[b] &= ~bit;
      if (r === c) mainDiagMask &= ~bit;
      if (r + c === size - 1) antiDiagMask &= ~bit;
    }
    return false;
  };

  backtrack();
  return grid;
}

function generateKillerCages(
  solution: number[],
  size: number,
  rng: () => number,
  difficulty: SudokuDifficulty = 'MEDIUM'
): KillerCage[] {
  const total = size * size;
  const assigned = new Array<boolean>(total).fill(false);
  const cages: KillerCage[] = [];
  let cageId = 1;
  const order = shuffled(Array.from({ length: total }, (_, i) => i), rng);

  for (const start of order) {
    if (assigned[start]) continue;
    assigned[start] = true;
    const cells = [start];
    const usedVals = new Set<number>([solution[start]]);
    const roll = rng();
    const desiredLen =
      difficulty === 'TORTURE'
        ? roll < 0.35
          ? 4
          : roll < 0.85
            ? 3
            : 2
        : difficulty === 'EXTREME'
          ? roll < 0.2
            ? 4
            : roll < 0.65
              ? 3
              : 2
          : roll < 0.35
            ? 3
            : 2;

    while (cells.length < desiredLen) {
      const neighborSet = new Set<number>();
      for (const cell of cells) {
        const r = Math.floor(cell / size);
        const c = cell % size;
        if (r > 0) neighborSet.add((r - 1) * size + c);
        if (r + 1 < size) neighborSet.add((r + 1) * size + c);
        if (c > 0) neighborSet.add(r * size + c - 1);
        if (c + 1 < size) neighborSet.add(r * size + c + 1);
      }
      const validNeighbors = Array.from(neighborSet).filter(
        (nb) => !assigned[nb] && !usedVals.has(solution[nb])
      );
      if (validNeighbors.length === 0) break;
      const pick = validNeighbors[Math.floor(rng() * validNeighbors.length)];
      assigned[pick] = true;
      cells.push(pick);
      usedVals.add(solution[pick]);
    }

    cells.sort((a, b) => a - b);
    const targetSum = cells.reduce((acc, idx) => acc + solution[idx], 0);
    cages.push({ id: cageId++, cells, targetSum });
  }
  return cages;
}

interface SolveMetrics {
  solutions: number;
  visitedNodes: number;
  branchChoices: number;
}

function solveSudokuMetrics(
  grid: number[],
  size: number,
  boxRows: number,
  boxCols: number,
  isDiagonal: boolean,
  cages: KillerCage[],
  limit: number = 2,
  maxNodes: number = 60000
): SolveMetrics {
  const work = [...grid];
  const rowMask = new Array<number>(size).fill(0);
  const colMask = new Array<number>(size).fill(0);
  const boxMask = new Array<number>(size).fill(0);
  let mainDiagMask = 0;
  let antiDiagMask = 0;
  const cageMask = new Array<number>(cages.length).fill(0);
  const cageRemSum = cages.map((c) => c.targetSum);
  const cageRemEmpty = cages.map((c) => c.cells.length);
  const cageByCell = new Array<number>(size * size).fill(-1);
  cages.forEach((cage, cIdx) => {
    cage.cells.forEach((cell) => {
      cageByCell[cell] = cIdx;
    });
  });

  const boxId = (r: number, c: number) =>
    Math.floor(r / boxRows) * (size / boxCols) + Math.floor(c / boxCols);

  for (let idx = 0; idx < work.length; idx++) {
    const v = work[idx];
    if (v === 0) continue;
    const bit = 1 << v;
    const r = Math.floor(idx / size);
    const c = idx % size;
    const b = boxId(r, c);
    if ((rowMask[r] & bit) !== 0 || (colMask[c] & bit) !== 0 || (boxMask[b] & bit) !== 0) {
      return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
    }
    if (isDiagonal && r === c && (mainDiagMask & bit) !== 0) {
      return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
    }
    if (isDiagonal && r + c === size - 1 && (antiDiagMask & bit) !== 0) {
      return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
    }
    rowMask[r] |= bit;
    colMask[c] |= bit;
    boxMask[b] |= bit;
    if (isDiagonal && r === c) mainDiagMask |= bit;
    if (isDiagonal && r + c === size - 1) antiDiagMask |= bit;

    const cg = cageByCell[idx];
    if (cg >= 0) {
      if ((cageMask[cg] & bit) !== 0) return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
      cageMask[cg] |= bit;
      cageRemSum[cg] -= v;
      cageRemEmpty[cg]--;
      if (cageRemSum[cg] < 0) return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
      if (cageRemEmpty[cg] === 0 && cageRemSum[cg] !== 0) {
        return { solutions: 0, visitedNodes: 0, branchChoices: 0 };
      }
    }
  }

  const fullMask = ((1 << size) - 1) << 1;
  let solutions = 0;
  let visitedNodes = 0;
  let branchChoices = 0;

  const solve = () => {
    if (solutions >= limit) return;
    visitedNodes++;
    if (visitedNodes > maxNodes) {
      solutions = limit;
      return;
    }

    let bestIdx = -1;
    let bestAvail = 0;
    let bestCount = 999;

    for (let idx = 0; idx < work.length; idx++) {
      if (work[idx] !== 0) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const b = boxId(r, c);
      let used = rowMask[r] | colMask[c] | boxMask[b];
      if (isDiagonal && r === c) used |= mainDiagMask;
      if (isDiagonal && r + c === size - 1) used |= antiDiagMask;
      const cg = cageByCell[idx];
      if (cg >= 0) used |= cageMask[cg];

      let avail = fullMask & ~used;
      if (cg >= 0) {
        const remE = cageRemEmpty[cg];
        const remS = cageRemSum[cg];
        if (remE === 1) {
          avail = remS >= 1 && remS <= size && ((avail >> remS) & 1) === 1 ? 1 << remS : 0;
        } else if (remS < remE || remS > remE * size) {
          avail = 0;
        }
      }

      const cnt = popCount(avail);
      if (cnt === 0) return;
      if (cnt < bestCount) {
        bestCount = cnt;
        bestIdx = idx;
        bestAvail = avail;
        if (cnt === 1) break;
      }
    }

    if (bestIdx === -1) {
      solutions++;
      return;
    }

    if (bestCount > 1) {
      branchChoices += bestCount - 1;
    }

    const r = Math.floor(bestIdx / size);
    const c = bestIdx % size;
    const b = boxId(r, c);
    const cg = cageByCell[bestIdx];

    for (let v = 1; v <= size; v++) {
      if (((bestAvail >> v) & 1) === 0) continue;
      const bit = 1 << v;
      work[bestIdx] = v;
      rowMask[r] |= bit;
      colMask[c] |= bit;
      boxMask[b] |= bit;
      if (isDiagonal && r === c) mainDiagMask |= bit;
      if (isDiagonal && r + c === size - 1) antiDiagMask |= bit;
      if (cg >= 0) {
        cageMask[cg] |= bit;
        cageRemSum[cg] -= v;
        cageRemEmpty[cg]--;
      }

      solve();

      work[bestIdx] = 0;
      rowMask[r] &= ~bit;
      colMask[c] &= ~bit;
      boxMask[b] &= ~bit;
      if (isDiagonal && r === c) mainDiagMask &= ~bit;
      if (isDiagonal && r + c === size - 1) antiDiagMask &= ~bit;
      if (cg >= 0) {
        cageMask[cg] &= ~bit;
        cageRemSum[cg] += v;
        cageRemEmpty[cg]++;
      }
      if (solutions >= limit) return;
    }
  };

  solve();
  return { solutions, visitedNodes, branchChoices };
}

export function countSudokuSolutions(
  grid: number[],
  size: number,
  boxRows: number,
  boxCols: number,
  isDiagonal: boolean,
  cages: KillerCage[],
  limit: number = 2,
  maxNodes: number = 60000
): number {
  return solveSudokuMetrics(grid, size, boxRows, boxCols, isDiagonal, cages, limit, maxNodes).solutions;
}

function generateSingleSudokuCandidate(
  variant: SudokuVariantMeta,
  difficulty: SudokuDifficulty,
  rng: () => number,
  solverNodeBudget: number
): SudokuPuzzle {
  const n = variant.size;
  const solution = variant.isDiagonal
    ? generateSolvedDiagonalGrid(n, variant.boxRows, variant.boxCols, rng)
    : generateSolvedStandardGrid(n, variant.boxRows, variant.boxCols, rng);

  const cages = variant.isKiller ? generateKillerCages(solution, n, rng, difficulty) : [];
  const cageIndexByCell = new Array<number>(n * n).fill(-1);
  cages.forEach((cage, idx) => {
    cage.cells.forEach((c) => {
      cageIndexByCell[c] = idx;
    });
  });

  const givens = [...solution];
  const targetGivens = targetClueCount(variant.id, difficulty);
  let remaining = n * n;
  const order = shuffled(Array.from({ length: n * n }, (_, i) => i), rng);

  for (const idx of order) {
    if (remaining <= targetGivens) break;
    const backup = givens[idx];
    givens[idx] = 0;
    if (
      countSudokuSolutions(
        givens,
        n,
        variant.boxRows,
        variant.boxCols,
        variant.isDiagonal,
        cages,
        2,
        solverNodeBudget
      ) === 1
    ) {
      remaining--;
    } else {
      givens[idx] = backup;
    }
  }

  return {
    variant,
    difficulty,
    size: n,
    boxRows: variant.boxRows,
    boxCols: variant.boxCols,
    isDiagonal: variant.isDiagonal,
    givens,
    solution,
    cages,
    cageIndexByCell,
  };
}

function measureHardnessScore(puzzle: SudokuPuzzle, maxNodes: number): number {
  const emptyCells = puzzle.givens.filter((v) => v === 0).length;
  const metrics = solveSudokuMetrics(
    puzzle.givens,
    puzzle.size,
    puzzle.boxRows,
    puzzle.boxCols,
    puzzle.isDiagonal,
    puzzle.cages,
    2,
    maxNodes
  );
  const cageBonus =
    puzzle.cages.length > 0
      ? puzzle.cages.filter((c) => c.cells.length >= 4).length * 120 +
        puzzle.cages.filter((c) => c.cells.length === 3).length * 40
      : 0;
  return metrics.branchChoices * 250 + metrics.visitedNodes * 20 + emptyCells * 100 + cageBonus;
}

export function generateSudokuPuzzle(
  variantId: SudokuVariantId,
  difficulty: SudokuDifficulty = 'MEDIUM',
  rng: () => number = Math.random
): SudokuPuzzle {
  const variant = SUDOKU_VARIANTS.find((v) => v.id === variantId) || SUDOKU_VARIANTS[0];
  const candidatePasses = difficulty === 'TORTURE' ? 6 : difficulty === 'EXTREME' ? 3 : 1;
  const solverNodeBudget = difficulty === 'TORTURE' ? 45000 : difficulty === 'EXTREME' ? 35000 : 25000;

  let best: SudokuPuzzle | null = null;
  let bestScore = Number.NEGATIVE_INFINITY;

  for (let i = 0; i < candidatePasses; i++) {
    const candidate = generateSingleSudokuCandidate(variant, difficulty, rng, solverNodeBudget);
    if (candidatePasses === 1) return candidate;
    const score = measureHardnessScore(candidate, solverNodeBudget);
    if (!best || score > bestScore) {
      best = candidate;
      bestScore = score;
    }
  }

  return best!;
}

export function findSudokuConflicts(board: number[], puzzle: SudokuPuzzle): Set<number> {
  const n = puzzle.size;
  const conflicts = new Set<number>();
  if (board.length !== n * n) return conflicts;

  const markDupes = (cells: number[]) => {
    const byVal = new Map<number, number[]>();
    for (const idx of cells) {
      const v = board[idx];
      if (v >= 1 && v <= n) {
        const list = byVal.get(v) || [];
        list.push(idx);
        byVal.set(v, list);
      }
    }
    for (const list of byVal.values()) {
      if (list.length > 1) list.forEach((i) => conflicts.add(i));
    }
  };

  for (let r = 0; r < n; r++) markDupes(Array.from({ length: n }, (_, c) => r * n + c));
  for (let c = 0; c < n; c++) markDupes(Array.from({ length: n }, (_, r) => r * n + c));

  for (let br = 0; br < n; br += puzzle.boxRows) {
    for (let bc = 0; bc < n; bc += puzzle.boxCols) {
      const cells: number[] = [];
      for (let dr = 0; dr < puzzle.boxRows; dr++) {
        for (let dc = 0; dc < puzzle.boxCols; dc++) {
          cells.push((br + dr) * n + (bc + dc));
        }
      }
      markDupes(cells);
    }
  }

  if (puzzle.isDiagonal) {
    markDupes(Array.from({ length: n }, (_, i) => i * n + i));
    markDupes(Array.from({ length: n }, (_, i) => i * n + (n - 1 - i)));
  }

  for (const cage of puzzle.cages) {
    markDupes(cage.cells);
    const filled = cage.cells.map((idx) => board[idx]).filter((v) => v >= 1 && v <= n);
    const sum = filled.reduce((a, b) => a + b, 0);
    if (sum > cage.targetSum || (filled.length === cage.cells.length && sum !== cage.targetSum)) {
      cage.cells.forEach((idx) => {
        if (board[idx] !== 0) conflicts.add(idx);
      });
    }
  }

  return conflicts;
}

export function isSudokuSolvedCorrectly(board: number[], puzzle: SudokuPuzzle): boolean {
  const n = puzzle.size;
  if (board.length !== n * n) return false;
  if (board.some((v) => v < 1 || v > n)) return false;
  return findSudokuConflicts(board, puzzle).size === 0;
}
