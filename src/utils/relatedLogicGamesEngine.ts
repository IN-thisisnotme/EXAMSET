export type InequalityOp = 'NONE' | 'LESS' | 'GREATER';

export interface FutoshikiPuzzle {
  size: 4 | 5;
  givens: number[];
  solution: number[];
  hOps: InequalityOp[];
  vOps: InequalityOp[];
}

export interface TakuzuPuzzle {
  size: 6 | 8;
  givens: number[]; // -1 = empty, 0 or 1
  solution: number[];
}

export type CalcOp = 'SINGLE' | 'ADD' | 'SUB' | 'MUL' | 'DIV';

export interface CalcudokuCage {
  id: number;
  cells: number[];
  op: CalcOp;
  target: number;
  label: string;
}

export interface CalcudokuPuzzle {
  size: 4 | 5;
  solution: number[];
  cages: CalcudokuCage[];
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

function generateLatinSquare(size: number, rng: () => number): number[] {
  const base = Array.from({ length: size * size }, (_, idx) => {
    const r = Math.floor(idx / size);
    const c = idx % size;
    return ((r + c) % size) + 1;
  });
  const rows = shuffled(Array.from({ length: size }, (_, i) => i), rng);
  const cols = shuffled(Array.from({ length: size }, (_, i) => i), rng);
  const syms = shuffled(Array.from({ length: size }, (_, i) => i + 1), rng);
  return Array.from({ length: size * size }, (_, idx) => {
    const r = Math.floor(idx / size);
    const c = idx % size;
    return syms[base[rows[r] * size + cols[c]] - 1];
  });
}

// =========================================================================
// 1. Futoshiki
// =========================================================================

export function countFutoshikiSolutions(
  grid: number[],
  size: number,
  hOps: InequalityOp[],
  vOps: InequalityOp[],
  limit: number = 2
): number {
  const work = [...grid];
  const rowMask = new Array<number>(size).fill(0);
  const colMask = new Array<number>(size).fill(0);

  for (let idx = 0; idx < work.length; idx++) {
    const v = work[idx];
    if (v >= 1 && v <= size) {
      const bit = 1 << v;
      const r = Math.floor(idx / size);
      const c = idx % size;
      if ((rowMask[r] & bit) !== 0 || (colMask[c] & bit) !== 0) return 0;
      rowMask[r] |= bit;
      colMask[c] |= bit;
    }
  }

  let solutions = 0;

  const isEdgeConsistent = (r: number, c: number, v: number): boolean => {
    if (c > 0) {
      const left = work[r * size + c - 1];
      const op = hOps[r * (size - 1) + c - 1];
      if (left !== 0 && ((op === 'LESS' && left >= v) || (op === 'GREATER' && left <= v))) return false;
    }
    if (c + 1 < size) {
      const right = work[r * size + c + 1];
      const op = hOps[r * (size - 1) + c];
      if (right !== 0 && ((op === 'LESS' && v >= right) || (op === 'GREATER' && v <= right))) return false;
    }
    if (r > 0) {
      const top = work[(r - 1) * size + c];
      const op = vOps[(r - 1) * size + c];
      if (top !== 0 && ((op === 'LESS' && top >= v) || (op === 'GREATER' && top <= v))) return false;
    }
    if (r + 1 < size) {
      const bottom = work[(r + 1) * size + c];
      const op = vOps[r * size + c];
      if (bottom !== 0 && ((op === 'LESS' && v >= bottom) || (op === 'GREATER' && v <= bottom))) return false;
    }
    return true;
  };

  const solve = () => {
    if (solutions >= limit) return;
    let bestIdx = -1;
    let bestCands: number[] = [];
    let bestCount = 999;

    for (let idx = 0; idx < work.length; idx++) {
      if (work[idx] !== 0) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const used = rowMask[r] | colMask[c];
      const cands: number[] = [];
      for (let v = 1; v <= size; v++) {
        if (((used >> v) & 1) === 0 && isEdgeConsistent(r, c, v)) cands.push(v);
      }
      if (cands.length === 0) return;
      if (cands.length < bestCount) {
        bestCount = cands.length;
        bestIdx = idx;
        bestCands = cands;
        if (bestCount === 1) break;
      }
    }

    if (bestIdx === -1) {
      solutions++;
      return;
    }
    const r = Math.floor(bestIdx / size);
    const c = bestIdx % size;
    for (const v of bestCands) {
      const bit = 1 << v;
      work[bestIdx] = v;
      rowMask[r] |= bit;
      colMask[c] |= bit;
      solve();
      work[bestIdx] = 0;
      rowMask[r] &= ~bit;
      colMask[c] &= ~bit;
      if (solutions >= limit) return;
    }
  };

  solve();
  return solutions;
}

export function generateFutoshikiPuzzle(
  size: 4 | 5 = 4,
  rng: () => number = Math.random
): FutoshikiPuzzle {
  const n: 4 | 5 = size === 5 ? 5 : 4;
  const solution = generateLatinSquare(n, rng);
  const hOps = new Array<InequalityOp>(n * (n - 1)).fill('NONE');
  const vOps = new Array<InequalityOp>((n - 1) * n).fill('NONE');

  const hOrder = shuffled(Array.from({ length: hOps.length }, (_, i) => i), rng);
  const targetH = n === 4 ? 4 : 6;
  for (let i = 0; i < Math.min(targetH, hOrder.length); i++) {
    const edge = hOrder[i];
    const r = Math.floor(edge / (n - 1));
    const c = edge % (n - 1);
    hOps[edge] = solution[r * n + c] < solution[r * n + c + 1] ? 'LESS' : 'GREATER';
  }

  const vOrder = shuffled(Array.from({ length: vOps.length }, (_, i) => i), rng);
  const targetV = n === 4 ? 4 : 6;
  for (let i = 0; i < Math.min(targetV, vOrder.length); i++) {
    const edge = vOrder[i];
    const r = Math.floor(edge / n);
    const c = edge % n;
    vOps[edge] = solution[r * n + c] < solution[(r + 1) * n + c] ? 'LESS' : 'GREATER';
  }

  const givens = [...solution];
  const targetRemaining = n === 4 ? 3 : 5;
  let remaining = n * n;
  for (const idx of shuffled(Array.from({ length: n * n }, (_, i) => i), rng)) {
    if (remaining <= targetRemaining) break;
    const backup = givens[idx];
    givens[idx] = 0;
    if (countFutoshikiSolutions(givens, n, hOps, vOps, 2) === 1) {
      remaining--;
    } else {
      givens[idx] = backup;
    }
  }

  return { size: n, givens, solution, hOps, vOps };
}

export function findFutoshikiConflicts(board: number[], puzzle: FutoshikiPuzzle): Set<number> {
  const n = puzzle.size;
  const conflicts = new Set<number>();
  if (board.length !== n * n) return conflicts;

  for (let r = 0; r < n; r++) {
    const seen = new Map<number, number[]>();
    for (let c = 0; c < n; c++) {
      const idx = r * n + c;
      const v = board[idx];
      if (v >= 1 && v <= n) seen.set(v, [...(seen.get(v) || []), idx]);
    }
    for (const list of seen.values()) if (list.length > 1) list.forEach((i) => conflicts.add(i));
  }
  for (let c = 0; c < n; c++) {
    const seen = new Map<number, number[]>();
    for (let r = 0; r < n; r++) {
      const idx = r * n + c;
      const v = board[idx];
      if (v >= 1 && v <= n) seen.set(v, [...(seen.get(v) || []), idx]);
    }
    for (const list of seen.values()) if (list.length > 1) list.forEach((i) => conflicts.add(i));
  }
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n - 1; c++) {
      const op = puzzle.hOps[r * (n - 1) + c];
      const aIdx = r * n + c;
      const bIdx = r * n + c + 1;
      const a = board[aIdx];
      const b = board[bIdx];
      if (a >= 1 && a <= n && b >= 1 && b <= n) {
        if ((op === 'LESS' && a >= b) || (op === 'GREATER' && a <= b)) {
          conflicts.add(aIdx);
          conflicts.add(bIdx);
        }
      }
    }
  }
  for (let r = 0; r < n - 1; r++) {
    for (let c = 0; c < n; c++) {
      const op = puzzle.vOps[r * n + c];
      const aIdx = r * n + c;
      const bIdx = (r + 1) * n + c;
      const a = board[aIdx];
      const b = board[bIdx];
      if (a >= 1 && a <= n && b >= 1 && b <= n) {
        if ((op === 'LESS' && a >= b) || (op === 'GREATER' && a <= b)) {
          conflicts.add(aIdx);
          conflicts.add(bIdx);
        }
      }
    }
  }
  return conflicts;
}

export function isFutoshikiSolved(board: number[], puzzle: FutoshikiPuzzle): boolean {
  const n = puzzle.size;
  if (board.length !== n * n || board.some((v) => v < 1 || v > n)) return false;
  return findFutoshikiConflicts(board, puzzle).size === 0;
}

// =========================================================================
// 2. Takuzu / Binairo
// =========================================================================

function canPlaceTakuzu(grid: number[], size: number, r: number, c: number, d: number): boolean {
  const half = size / 2;
  let rowCount = 1;
  for (let cc = 0; cc < size; cc++) if (cc !== c && grid[r * size + cc] === d) rowCount++;
  if (rowCount > half) return false;

  let colCount = 1;
  for (let rr = 0; rr < size; rr++) if (rr !== r && grid[rr * size + c] === d) colCount++;
  if (colCount > half) return false;

  const valAt = (rr: number, cc: number) => (rr === r && cc === c ? d : grid[rr * size + cc]);

  for (let sc = Math.max(0, c - 2); sc <= Math.min(size - 3, c); sc++) {
    if (valAt(r, sc) === d && valAt(r, sc + 1) === d && valAt(r, sc + 2) === d) return false;
  }
  for (let sr = Math.max(0, r - 2); sr <= Math.min(size - 3, r); sr++) {
    if (valAt(sr, c) === d && valAt(sr + 1, c) === d && valAt(sr + 2, c) === d) return false;
  }

  let rowFull = true;
  for (let cc = 0; cc < size; cc++) if (valAt(r, cc) === -1) { rowFull = false; break; }
  if (rowFull) {
    for (let or = 0; or < size; or++) {
      if (or === r) continue;
      let same = true;
      for (let cc = 0; cc < size; cc++) {
        if (grid[or * size + cc] === -1 || grid[or * size + cc] !== valAt(r, cc)) { same = false; break; }
      }
      if (same) return false;
    }
  }

  let colFull = true;
  for (let rr = 0; rr < size; rr++) if (valAt(rr, c) === -1) { colFull = false; break; }
  if (colFull) {
    for (let oc = 0; oc < size; oc++) {
      if (oc === c) continue;
      let same = true;
      for (let rr = 0; rr < size; rr++) {
        if (grid[rr * size + oc] === -1 || grid[rr * size + oc] !== valAt(rr, c)) { same = false; break; }
      }
      if (same) return false;
    }
  }

  return true;
}

function hasUniqueRowsAndCols(grid: number[], size: number): boolean {
  const rows = new Set<string>();
  for (let r = 0; r < size; r++) {
    let s = '';
    for (let c = 0; c < size; c++) s += grid[r * size + c];
    if (rows.has(s)) return false;
    rows.add(s);
  }
  const cols = new Set<string>();
  for (let c = 0; c < size; c++) {
    let s = '';
    for (let r = 0; r < size; r++) s += grid[r * size + c];
    if (cols.has(s)) return false;
    cols.add(s);
  }
  return true;
}

export function countTakuzuSolutions(
  grid: number[],
  size: number,
  limit: number = 2,
  maxNodes: number = 20000
): number {
  const work = [...grid];
  let solutions = 0;
  let nodes = 0;

  const solve = () => {
    if (solutions >= limit) return;
    nodes++;
    if (nodes > maxNodes) {
      solutions = limit;
      return;
    }

    let bestIdx = -1;
    let bestChoices = 0;
    let bestCount = 999;

    for (let idx = 0; idx < work.length; idx++) {
      if (work[idx] !== -1) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const a0 = canPlaceTakuzu(work, size, r, c, 0);
      const a1 = canPlaceTakuzu(work, size, r, c, 1);
      const cnt = (a0 ? 1 : 0) + (a1 ? 1 : 0);
      if (cnt === 0) return;
      if (cnt < bestCount) {
        bestCount = cnt;
        bestIdx = idx;
        bestChoices = (a0 ? 1 : 0) | (a1 ? 2 : 0);
        if (cnt === 1) break;
      }
    }

    if (bestIdx === -1) {
      if (hasUniqueRowsAndCols(work, size)) solutions++;
      return;
    }
    for (let d = 0; d <= 1; d++) {
      if (((bestChoices >> d) & 1) === 0) continue;
      work[bestIdx] = d;
      solve();
      work[bestIdx] = -1;
      if (solutions >= limit) return;
    }
  };

  solve();
  return solutions;
}

export function generateTakuzuPuzzle(
  size: 6 | 8 = 6,
  rng: () => number = Math.random
): TakuzuPuzzle {
  const n: 6 | 8 = size === 8 ? 8 : 6;
  const solution = new Array<number>(n * n).fill(-1);

  const backtrack = (pos: number): boolean => {
    if (pos === n * n) return hasUniqueRowsAndCols(solution, n);
    const r = Math.floor(pos / n);
    const c = pos % n;
    const digits = rng() < 0.5 ? [0, 1] : [1, 0];
    for (const d of digits) {
      if (canPlaceTakuzu(solution, n, r, c, d)) {
        solution[pos] = d;
        if (backtrack(pos + 1)) return true;
        solution[pos] = -1;
      }
    }
    return false;
  };
  backtrack(0);

  const givens = [...solution];
  const targetGivens = n === 6 ? 13 : 24;
  let remaining = n * n;
  for (const idx of shuffled(Array.from({ length: n * n }, (_, i) => i), rng)) {
    if (remaining <= targetGivens) break;
    const backup = givens[idx];
    givens[idx] = -1;
    if (countTakuzuSolutions(givens, n, 2) === 1) {
      remaining--;
    } else {
      givens[idx] = backup;
    }
  }
  return { size: n, givens, solution };
}

export function findTakuzuConflicts(board: number[], size: number): Set<number> {
  const conflicts = new Set<number>();
  if (board.length !== size * size) return conflicts;
  const half = size / 2;

  for (let r = 0; r < size; r++) {
    const zeros: number[] = [];
    const ones: number[] = [];
    for (let c = 0; c < size; c++) {
      const idx = r * size + c;
      if (board[idx] === 0) zeros.push(idx);
      else if (board[idx] === 1) ones.push(idx);
      if (c + 2 < size && board[idx] !== -1 && board[idx] === board[idx + 1] && board[idx] === board[idx + 2]) {
        conflicts.add(idx);
        conflicts.add(idx + 1);
        conflicts.add(idx + 2);
      }
    }
    if (zeros.length > half) zeros.forEach((i) => conflicts.add(i));
    if (ones.length > half) ones.forEach((i) => conflicts.add(i));
  }

  for (let c = 0; c < size; c++) {
    const zeros: number[] = [];
    const ones: number[] = [];
    for (let r = 0; r < size; r++) {
      const idx = r * size + c;
      if (board[idx] === 0) zeros.push(idx);
      else if (board[idx] === 1) ones.push(idx);
      if (r + 2 < size && board[idx] !== -1 && board[idx] === board[(r + 1) * size + c] && board[idx] === board[(r + 2) * size + c]) {
        conflicts.add(idx);
        conflicts.add((r + 1) * size + c);
        conflicts.add((r + 2) * size + c);
      }
    }
    if (zeros.length > half) zeros.forEach((i) => conflicts.add(i));
    if (ones.length > half) ones.forEach((i) => conflicts.add(i));
  }

  const rowSig = new Map<string, number[]>();
  for (let r = 0; r < size; r++) {
    const vals = Array.from({ length: size }, (_, c) => board[r * size + c]);
    if (vals.every((v) => v !== -1)) {
      const key = vals.join('');
      rowSig.set(key, [...(rowSig.get(key) || []), r]);
    }
  }
  for (const rows of rowSig.values()) {
    if (rows.length > 1) rows.forEach((r) => { for (let c = 0; c < size; c++) conflicts.add(r * size + c); });
  }

  const colSig = new Map<string, number[]>();
  for (let c = 0; c < size; c++) {
    const vals = Array.from({ length: size }, (_, r) => board[r * size + c]);
    if (vals.every((v) => v !== -1)) {
      const key = vals.join('');
      colSig.set(key, [...(colSig.get(key) || []), c]);
    }
  }
  for (const cols of colSig.values()) {
    if (cols.length > 1) cols.forEach((c) => { for (let r = 0; r < size; r++) conflicts.add(r * size + c); });
  }

  return conflicts;
}

export function isTakuzuSolved(board: number[], puzzle: TakuzuPuzzle): boolean {
  const n = puzzle.size;
  if (board.length !== n * n || board.some((v) => v !== 0 && v !== 1)) return false;
  return findTakuzuConflicts(board, n).size === 0;
}

// =========================================================================
// 3. Calcudoku / KenKen
// =========================================================================

const CALC_SYMBOLS: Record<CalcOp, string> = {
  SINGLE: '',
  ADD: '+',
  SUB: '−',
  MUL: '×',
  DIV: '÷',
};

function chooseCalcOp(vals: number[], rng: () => number): { op: CalcOp; target: number } {
  if (vals.length === 1) return { op: 'SINGLE', target: vals[0] };
  if (vals.length === 2) {
    const hi = Math.max(vals[0], vals[1]);
    const lo = Math.min(vals[0], vals[1]);
    const options: Array<{ op: CalcOp; target: number }> = [];
    if (lo > 0 && hi % lo === 0) options.push({ op: 'DIV', target: hi / lo });
    options.push({ op: 'SUB', target: hi - lo });
    options.push({ op: 'MUL', target: hi * lo });
    options.push({ op: 'ADD', target: hi + lo });
    return options[Math.floor(rng() * options.length)];
  }
  return rng() < 0.5
    ? { op: 'ADD', target: vals.reduce((a, b) => a + b, 0) }
    : { op: 'MUL', target: vals.reduce((a, b) => a * b, 1) };
}

function isCalcCageSatisfied(values: number[], op: CalcOp, target: number): boolean {
  switch (op) {
    case 'SINGLE':
      return values.length === 1 && values[0] === target;
    case 'ADD':
      return values.reduce((a, b) => a + b, 0) === target;
    case 'MUL':
      return values.reduce((a, b) => a * b, 1) === target;
    case 'SUB':
      return values.length === 2 && Math.abs(values[0] - values[1]) === target;
    case 'DIV': {
      if (values.length !== 2) return false;
      const hi = Math.max(values[0], values[1]);
      const lo = Math.min(values[0], values[1]);
      return lo > 0 && hi % lo === 0 && hi / lo === target;
    }
  }
}

export function countCalcudokuSolutions(
  cages: CalcudokuCage[],
  size: number,
  limit: number = 2,
  maxNodes: number = 20000
): number {
  const work = new Array<number>(size * size).fill(0);
  const rowMask = new Array<number>(size).fill(0);
  const colMask = new Array<number>(size).fill(0);
  const cageByCell = new Array<number>(size * size).fill(-1);
  cages.forEach((cage, idx) => cage.cells.forEach((c) => { cageByCell[c] = idx; }));

  let solutions = 0;
  let nodes = 0;

  const isCageFeasible = (cageIdx: number): boolean => {
    const cage = cages[cageIdx];
    const filled = cage.cells.map((c) => work[c]).filter((v) => v !== 0);
    if (filled.length === cage.cells.length) return isCalcCageSatisfied(filled, cage.op, cage.target);
    if (cage.op === 'ADD') return filled.reduce((a, b) => a + b, 0) < cage.target;
    if (cage.op === 'MUL') {
      const prod = filled.reduce((a, b) => a * b, 1);
      return prod <= cage.target && cage.target % prod === 0;
    }
    return true;
  };

  const solve = () => {
    if (solutions >= limit) return;
    nodes++;
    if (nodes > maxNodes) {
      solutions = limit;
      return;
    }

    let bestIdx = -1;
    let bestCands: number[] = [];
    let bestCount = 999;

    for (let idx = 0; idx < work.length; idx++) {
      if (work[idx] !== 0) continue;
      const r = Math.floor(idx / size);
      const c = idx % size;
      const used = rowMask[r] | colMask[c];
      const cands: number[] = [];
      for (let v = 1; v <= size; v++) if (((used >> v) & 1) === 0) cands.push(v);
      if (cands.length === 0) return;
      if (cands.length < bestCount) {
        bestCount = cands.length;
        bestIdx = idx;
        bestCands = cands;
        if (bestCount === 1) break;
      }
    }

    if (bestIdx === -1) {
      solutions++;
      return;
    }
    const r = Math.floor(bestIdx / size);
    const c = bestIdx % size;
    const cg = cageByCell[bestIdx];
    for (const v of bestCands) {
      const bit = 1 << v;
      work[bestIdx] = v;
      rowMask[r] |= bit;
      colMask[c] |= bit;
      if (cg < 0 || isCageFeasible(cg)) solve();
      work[bestIdx] = 0;
      rowMask[r] &= ~bit;
      colMask[c] &= ~bit;
      if (solutions >= limit) return;
    }
  };

  solve();
  return solutions;
}

export function generateCalcudokuPuzzle(
  size: 4 | 5 = 4,
  rng: () => number = Math.random
): CalcudokuPuzzle {
  const n: 4 | 5 = size === 5 ? 5 : 4;
  let fallback: CalcudokuPuzzle | null = null;

  for (let attempt = 0; attempt < 24; attempt++) {
    const solution = generateLatinSquare(n, rng);
    const assigned = new Array<boolean>(n * n).fill(false);
    const cages: CalcudokuCage[] = [];
    let cageId = 1;

    for (const start of shuffled(Array.from({ length: n * n }, (_, i) => i), rng)) {
      if (assigned[start]) continue;
      assigned[start] = true;
      const cells = [start];
      const rRoll = Math.floor(rng() * 10);
      const desiredLen = rRoll === 0 ? 1 : rRoll <= 6 ? 2 : 3;

      while (cells.length < desiredLen) {
        const neighborSet = new Set<number>();
        for (const cell of cells) {
          const r = Math.floor(cell / n);
          const c = cell % n;
          if (r > 0) neighborSet.add((r - 1) * n + c);
          if (r + 1 < n) neighborSet.add((r + 1) * n + c);
          if (c > 0) neighborSet.add(r * n + c - 1);
          if (c + 1 < n) neighborSet.add(r * n + c + 1);
        }
        const avail = Array.from(neighborSet).filter((nb) => !assigned[nb]);
        if (avail.length === 0) break;
        const pick = avail[Math.floor(rng() * avail.length)];
        assigned[pick] = true;
        cells.push(pick);
      }

      cells.sort((a, b) => a - b);
      const vals = cells.map((idx) => solution[idx]);
      const { op, target } = chooseCalcOp(vals, rng);
      const label = op === 'SINGLE' ? String(target) : `${target}${CALC_SYMBOLS[op]}`;
      cages.push({ id: cageId++, cells, op, target, label });
    }

    const cageIndexByCell = new Array<number>(n * n).fill(-1);
    cages.forEach((cg, idx) => cg.cells.forEach((cell) => { cageIndexByCell[cell] = idx; }));
    const puzzle: CalcudokuPuzzle = { size: n, solution, cages, cageIndexByCell };
    if (!fallback) fallback = puzzle;
    if (countCalcudokuSolutions(cages, n, 2) === 1) return puzzle;
  }

  return fallback!;
}

export function findCalcudokuConflicts(board: number[], puzzle: CalcudokuPuzzle): Set<number> {
  const n = puzzle.size;
  const conflicts = new Set<number>();
  if (board.length !== n * n) return conflicts;

  for (let r = 0; r < n; r++) {
    const seen = new Map<number, number[]>();
    for (let c = 0; c < n; c++) {
      const idx = r * n + c;
      const v = board[idx];
      if (v >= 1 && v <= n) seen.set(v, [...(seen.get(v) || []), idx]);
    }
    for (const list of seen.values()) if (list.length > 1) list.forEach((i) => conflicts.add(i));
  }
  for (let c = 0; c < n; c++) {
    const seen = new Map<number, number[]>();
    for (let r = 0; r < n; r++) {
      const idx = r * n + c;
      const v = board[idx];
      if (v >= 1 && v <= n) seen.set(v, [...(seen.get(v) || []), idx]);
    }
    for (const list of seen.values()) if (list.length > 1) list.forEach((i) => conflicts.add(i));
  }
  for (const cage of puzzle.cages) {
    const vals = cage.cells.map((idx) => board[idx]);
    if (vals.every((v) => v >= 1 && v <= n) && !isCalcCageSatisfied(vals, cage.op, cage.target)) {
      cage.cells.forEach((idx) => conflicts.add(idx));
    }
  }
  return conflicts;
}

export function isCalcudokuSolved(board: number[], puzzle: CalcudokuPuzzle): boolean {
  const n = puzzle.size;
  if (board.length !== n * n || board.some((v) => v < 1 || v > n)) return false;
  return findCalcudokuConflicts(board, puzzle).size === 0;
}
