import type { ZenLogicPuzzle } from './brainLabEngines';
import {
  findFutoshikiConflicts,
  findTakuzuConflicts,
  type CalcudokuPuzzle,
  type FutoshikiPuzzle,
  type TakuzuPuzzle,
} from './relatedLogicGamesEngine';
import type { SudokuPuzzle } from './sudokuPuzzleEngine';

export interface LogicPuzzleHintResult {
  focusIndex: number | null;
  mistakeIndices: Set<number>;
  isMistake: boolean;
  countAsHintClick: boolean;
  message: string;
}

function countGridCandidates(
  board: number[],
  n: number,
  boxRows: number,
  boxCols: number,
  isDiagonal: boolean,
  idx: number
): number {
  const r = Math.floor(idx / n);
  const c = idx % n;
  const br = Math.floor(r / boxRows) * boxRows;
  const bc = Math.floor(c / boxCols) * boxCols;
  let usedMask = 0;

  for (let k = 0; k < n; k++) {
    const rv = board[r * n + k];
    if (rv >= 1 && rv <= n) usedMask |= 1 << rv;
    const cv = board[k * n + c];
    if (cv >= 1 && cv <= n) usedMask |= 1 << cv;
  }
  for (let dr = 0; dr < boxRows; dr++) {
    for (let dc = 0; dc < boxCols; dc++) {
      const bv = board[(br + dr) * n + (bc + dc)];
      if (bv >= 1 && bv <= n) usedMask |= 1 << bv;
    }
  }
  if (isDiagonal) {
    if (r === c) {
      for (let k = 0; k < n; k++) {
        const dv = board[k * n + k];
        if (dv >= 1 && dv <= n) usedMask |= 1 << dv;
      }
    }
    if (r + c === n - 1) {
      for (let k = 0; k < n; k++) {
        const dv = board[k * n + (n - 1 - k)];
        if (dv >= 1 && dv <= n) usedMask |= 1 << dv;
      }
    }
  }
  let count = 0;
  for (let d = 1; d <= n; d++) {
    if (((usedMask >> d) & 1) === 0) count++;
  }
  return count;
}

function sudokuMistakeReason(
  board: number[],
  puzzle: SudokuPuzzle,
  r: number,
  c: number,
  v: number
): string {
  const n = puzzle.size;
  const idx = r * n + c;
  for (let cc = 0; cc < n; cc++) {
    if (cc !== c && board[r * n + cc] === v) return `duplicate ${v} in row ${r + 1}`;
  }
  for (let rr = 0; rr < n; rr++) {
    if (rr !== r && board[rr * n + c] === v) return `duplicate ${v} in column ${c + 1}`;
  }
  const br = Math.floor(r / puzzle.boxRows) * puzzle.boxRows;
  const bc = Math.floor(c / puzzle.boxCols) * puzzle.boxCols;
  for (let dr = 0; dr < puzzle.boxRows; dr++) {
    for (let dc = 0; dc < puzzle.boxCols; dc++) {
      const bIdx = (br + dr) * n + (bc + dc);
      if (bIdx !== idx && board[bIdx] === v) return `duplicate ${v} in its box`;
    }
  }
  if (puzzle.variant.isDiagonal) {
    if (r === c && Array.from({ length: n }, (_, k) => k).some((k) => k !== r && board[k * n + k] === v)) {
      return `duplicate ${v} on main diagonal`;
    }
    if (
      r + c === n - 1 &&
      Array.from({ length: n }, (_, k) => k).some((k) => k !== r && board[k * n + (n - 1 - k)] === v)
    ) {
      return `duplicate ${v} on diagonal`;
    }
  }
  const cgIdx = puzzle.cageIndexByCell[idx] ?? -1;
  if (cgIdx >= 0) {
    const cage = puzzle.cages[cgIdx];
    if (cage.cells.some((cell) => cell !== idx && board[cell] === v)) return `duplicate ${v} in cage`;
    const filled = cage.cells.map((cell) => board[cell]).filter((val) => val > 0);
    const sum = filled.reduce((a, b) => a + b, 0);
    if (sum > cage.targetSum || (filled.length === cage.cells.length && sum !== cage.targetSum)) {
      return `breaks cage sum ${cage.targetSum}`;
    }
  }
  return "doesn't fit the unique solution";
}

export function inspectSudokuHint(
  board: number[],
  puzzle: SudokuPuzzle,
  selectedCell: number | null
): LogicPuzzleHintResult {
  const n = puzzle.size;
  const mistakes = new Set<number>();
  for (let i = 0; i < board.length; i++) {
    if (puzzle.givens[i] === 0 && board[i] !== 0 && board[i] !== puzzle.solution[i]) {
      mistakes.add(i);
    }
  }
  if (mistakes.size > 0) {
    const focus = selectedCell !== null && mistakes.has(selectedCell) ? selectedCell : mistakes.values().next().value!;
    const r = Math.floor(focus / n);
    const c = focus % n;
    const v = board[focus];
    const reason = sudokuMistakeReason(board, puzzle, r, c, v);
    const extra = mistakes.size > 1 ? ` (${mistakes.size} mistakes)` : '';
    return {
      focusIndex: focus,
      mistakeIndices: mistakes,
      isMistake: true,
      countAsHintClick: true,
      message: `Mistake at R${r + 1} C${c + 1} (${v}): ${reason}.${extra}`,
    };
  }

  const empties = board.map((v, i) => (v === 0 ? i : -1)).filter((i) => i >= 0);
  if (empties.length === 0) {
    return { focusIndex: selectedCell, mistakeIndices: new Set(), isMistake: false, countAsHintClick: false, message: 'Board is already complete.' };
  }
  if (empties.length <= 3) {
    const focus = selectedCell !== null && empties.includes(selectedCell) ? selectedCell : empties[0];
    const noun = empties.length === 1 ? 'cell' : 'cells';
    return {
      focusIndex: focus,
      mistakeIndices: new Set(),
      isMistake: false,
      countAsHintClick: false,
      message: `All entries so far are right — ${empties.length} ${noun} left to finish.`,
    };
  }

  const cands = new Map<number, number>();
  let minCand = n + 1;
  for (const idx of empties) {
    const cnt = countGridCandidates(board, n, puzzle.boxRows, puzzle.boxCols, puzzle.variant.isDiagonal, idx);
    cands.set(idx, cnt);
    if (cnt < minCand) minCand = cnt;
  }
  const focus =
    selectedCell !== null && empties.includes(selectedCell) && (cands.get(selectedCell) ?? n) <= minCand + 1
      ? selectedCell
      : empties.reduce((best, idx) => ((cands.get(idx) ?? n) < (cands.get(best) ?? n) ? idx : best), empties[0]);
  const candCount = Math.max(1, cands.get(focus) ?? 1);
  const optWord = candCount === 1 ? '1 valid digit' : `${candCount} candidates`;
  return {
    focusIndex: focus,
    mistakeIndices: new Set(),
    isMistake: false,
    countAsHintClick: true,
    message: `No mistakes yet — check R${Math.floor(focus / n) + 1} C${(focus % n) + 1} (${optWord} from row, col & box).`,
  };
}

export function inspectZenGridHint(
  board: number[],
  puzzle: ZenLogicPuzzle,
  selectedCell: number | null
): LogicPuzzleHintResult {
  const n = puzzle.size;
  const mistakes = new Set<number>();
  for (let i = 0; i < board.length; i++) {
    if (puzzle.givens[i] === 0 && board[i] !== 0 && board[i] !== puzzle.solution[i]) {
      mistakes.add(i);
    }
  }
  if (mistakes.size > 0) {
    const focus = selectedCell !== null && mistakes.has(selectedCell) ? selectedCell : mistakes.values().next().value!;
    const r = Math.floor(focus / n);
    const c = focus % n;
    const v = board[focus];
    let reason = "doesn't fit this region or unique grid";
    if (Array.from({ length: n }, (_, cc) => cc).some((cc) => cc !== c && board[r * n + cc] === v)) {
      reason = `duplicate ${v} in row ${r + 1}`;
    } else if (Array.from({ length: n }, (_, rr) => rr).some((rr) => rr !== r && board[rr * n + c] === v)) {
      reason = `duplicate ${v} in column ${c + 1}`;
    }
    const extra = mistakes.size > 1 ? ` (${mistakes.size} mistakes)` : '';
    return {
      focusIndex: focus,
      mistakeIndices: mistakes,
      isMistake: true,
      countAsHintClick: true,
      message: `Mistake at R${r + 1} C${c + 1} (${v}): ${reason}.${extra}`,
    };
  }
  const empties = board.map((v, i) => (v === 0 ? i : -1)).filter((i) => i >= 0);
  if (empties.length === 0) {
    return { focusIndex: selectedCell, mistakeIndices: new Set(), isMistake: false, countAsHintClick: false, message: 'Grid is already complete.' };
  }
  if (empties.length <= 3) {
    const focus = selectedCell !== null && empties.includes(selectedCell) ? selectedCell : empties[0];
    const noun = empties.length === 1 ? 'cell' : 'cells';
    return {
      focusIndex: focus,
      mistakeIndices: new Set(),
      isMistake: false,
      countAsHintClick: false,
      message: `All entries so far are right — ${empties.length} ${noun} left to finish.`,
    };
  }
  let focus = empties[0];
  let best = n + 1;
  for (const idx of empties) {
    const cnt = countGridCandidates(board, n, puzzle.boxRows, puzzle.boxCols, false, idx);
    if (cnt < best) {
      best = cnt;
      focus = idx;
    }
  }
  return {
    focusIndex: focus,
    mistakeIndices: new Set(),
    isMistake: false,
    countAsHintClick: true,
    message: `No mistakes yet — check R${Math.floor(focus / n) + 1} C${(focus % n) + 1} (${Math.max(1, best)} options left).`,
  };
}

function countFutoshikiCandidates(board: number[], puzzle: FutoshikiPuzzle, idx: number): number {
  const n = puzzle.size;
  const r = Math.floor(idx / n);
  const c = idx % n;
  let count = 0;
  for (let d = 1; d <= n; d++) {
    if (Array.from({ length: n }, (_, cc) => cc).some((cc) => cc !== c && board[r * n + cc] === d)) continue;
    if (Array.from({ length: n }, (_, rr) => rr).some((rr) => rr !== r && board[rr * n + c] === d)) continue;
    let ok = true;
    if (c > 0 && board[r * n + c - 1] !== 0) {
      const lv = board[r * n + c - 1];
      const op = puzzle.hOps[r * (n - 1) + c - 1];
      if ((op === 'LESS' && lv >= d) || (op === 'GREATER' && lv <= d)) ok = false;
    }
    if (ok && c < n - 1 && board[r * n + c + 1] !== 0) {
      const rv = board[r * n + c + 1];
      const op = puzzle.hOps[r * (n - 1) + c];
      if ((op === 'LESS' && d >= rv) || (op === 'GREATER' && d <= rv)) ok = false;
    }
    if (ok && r > 0 && board[(r - 1) * n + c] !== 0) {
      const tv = board[(r - 1) * n + c];
      const op = puzzle.vOps[(r - 1) * n + c];
      if ((op === 'LESS' && tv >= d) || (op === 'GREATER' && tv <= d)) ok = false;
    }
    if (ok && r < n - 1 && board[(r + 1) * n + c] !== 0) {
      const bv = board[(r + 1) * n + c];
      const op = puzzle.vOps[r * n + c];
      if ((op === 'LESS' && d >= bv) || (op === 'GREATER' && d <= bv)) ok = false;
    }
    if (ok) count++;
  }
  return count;
}

export function inspectFutoshikiHint(
  board: number[],
  puzzle: FutoshikiPuzzle,
  selectedCell: number | null
): LogicPuzzleHintResult {
  const n = puzzle.size;
  const mistakes = new Set<number>();
  for (let i = 0; i < board.length; i++) {
    if (puzzle.givens[i] === 0 && board[i] !== 0 && board[i] !== puzzle.solution[i]) {
      mistakes.add(i);
    }
  }
  if (mistakes.size > 0) {
    const focus = selectedCell !== null && mistakes.has(selectedCell) ? selectedCell : mistakes.values().next().value!;
    const r = Math.floor(focus / n);
    const c = focus % n;
    const v = board[focus];
    const conflicts = findFutoshikiConflicts(board, puzzle);
    let reason = "doesn't fit the inequality chain";
    if (Array.from({ length: n }, (_, cc) => cc).some((cc) => cc !== c && board[r * n + cc] === v)) {
      reason = `duplicate ${v} in row ${r + 1}`;
    } else if (Array.from({ length: n }, (_, rr) => rr).some((rr) => rr !== r && board[rr * n + c] === v)) {
      reason = `duplicate ${v} in column ${c + 1}`;
    } else if (conflicts.has(focus)) {
      reason = 'breaks an inequality sign';
    }
    const extra = mistakes.size > 1 ? ` (${mistakes.size} mistakes)` : '';
    return {
      focusIndex: focus,
      mistakeIndices: mistakes,
      isMistake: true,
      countAsHintClick: true,
      message: `Mistake at R${r + 1} C${c + 1} (${v}): ${reason}.${extra}`,
    };
  }
  const empties = board.map((v, i) => (v === 0 ? i : -1)).filter((i) => i >= 0);
  if (empties.length === 0) {
    return { focusIndex: selectedCell, mistakeIndices: new Set(), isMistake: false, countAsHintClick: false, message: 'Puzzle is complete.' };
  }
  if (empties.length <= 3) {
    const focus = selectedCell !== null && empties.includes(selectedCell) ? selectedCell : empties[0];
    const noun = empties.length === 1 ? 'cell' : 'cells';
    return {
      focusIndex: focus,
      mistakeIndices: new Set(),
      isMistake: false,
      countAsHintClick: false,
      message: `All entries so far are right — ${empties.length} ${noun} left to finish.`,
    };
  }
  let focus = empties[0];
  let best = n + 1;
  for (const idx of empties) {
    const cnt = countFutoshikiCandidates(board, puzzle, idx);
    if (cnt < best) {
      best = cnt;
      focus = idx;
    }
  }
  return {
    focusIndex: focus,
    mistakeIndices: new Set(),
    isMistake: false,
    countAsHintClick: true,
    message: `No mistakes yet — check R${Math.floor(focus / n) + 1} C${(focus % n) + 1} (${Math.max(1, best)} options with < / > rules).`,
  };
}

export function inspectTakuzuHint(
  board: number[],
  puzzle: TakuzuPuzzle
): LogicPuzzleHintResult {
  const n = puzzle.size;
  const mistakes = new Set<number>();
  for (let i = 0; i < board.length; i++) {
    if (puzzle.givens[i] === -1 && board[i] !== -1 && board[i] !== puzzle.solution[i]) {
      mistakes.add(i);
    }
  }
  if (mistakes.size > 0) {
    const focus = mistakes.values().next().value!;
    const r = Math.floor(focus / n);
    const c = focus % n;
    const v = board[focus];
    const conflicts = findTakuzuConflicts(board, n);
    const reason = conflicts.has(focus)
      ? `breaks 3-in-a-row, equal ${n / 2} count, or unique line`
      : "doesn't fit the unique binary grid";
    const extra = mistakes.size > 1 ? ` (${mistakes.size} mistakes)` : '';
    return {
      focusIndex: focus,
      mistakeIndices: mistakes,
      isMistake: true,
      countAsHintClick: true,
      message: `Mistake at R${r + 1} C${c + 1} (${v}): ${reason}.${extra}`,
    };
  }
  const empties = board.map((v, i) => (v === -1 ? i : -1)).filter((i) => i >= 0);
  if (empties.length === 0) {
    return { focusIndex: null, mistakeIndices: new Set(), isMistake: false, countAsHintClick: false, message: 'Grid is complete.' };
  }
  if (empties.length <= 3) {
    const noun = empties.length === 1 ? 'cell' : 'cells';
    return {
      focusIndex: empties[0],
      mistakeIndices: new Set(),
      isMistake: false,
      countAsHintClick: false,
      message: `All entries so far are right — ${empties.length} ${noun} left to finish.`,
    };
  }
  let focus = empties[0];
  let maxFilled = -1;
  for (const idx of empties) {
    const r = Math.floor(idx / n);
    const c = idx % n;
    const rowFilled = Array.from({ length: n }, (_, k) => k).filter((k) => board[r * n + k] !== -1).length;
    const colFilled = Array.from({ length: n }, (_, k) => k).filter((k) => board[k * n + c] !== -1).length;
    const score = Math.max(rowFilled, colFilled);
    if (score > maxFilled) {
      maxFilled = score;
      focus = idx;
    }
  }
  return {
    focusIndex: focus,
    mistakeIndices: new Set(),
    isMistake: false,
    countAsHintClick: true,
    message: `No mistakes yet — inspect R${Math.floor(focus / n) + 1} C${(focus % n) + 1} (check pairs & ${n / 2}-per-line balance).`,
  };
}

export function inspectCalcudokuHint(
  board: number[],
  puzzle: CalcudokuPuzzle,
  selectedCell: number | null
): LogicPuzzleHintResult {
  const n = puzzle.size;
  const mistakes = new Set<number>();
  for (let i = 0; i < board.length; i++) {
    if (board[i] !== 0 && board[i] !== puzzle.solution[i]) {
      mistakes.add(i);
    }
  }
  if (mistakes.size > 0) {
    const focus = selectedCell !== null && mistakes.has(selectedCell) ? selectedCell : mistakes.values().next().value!;
    const r = Math.floor(focus / n);
    const c = focus % n;
    const v = board[focus];
    const cage = puzzle.cages[puzzle.cageIndexByCell[focus]];
    let reason = `breaks cage ${cage.label} or later row/col`;
    if (Array.from({ length: n }, (_, cc) => cc).some((cc) => cc !== c && board[r * n + cc] === v)) {
      reason = `duplicate ${v} in row ${r + 1}`;
    } else if (Array.from({ length: n }, (_, rr) => rr).some((rr) => rr !== r && board[rr * n + c] === v)) {
      reason = `duplicate ${v} in column ${c + 1}`;
    } else if (cage.cells.every((cell) => board[cell] !== 0)) {
      reason = `breaks cage ${cage.label}`;
    }
    const extra = mistakes.size > 1 ? ` (${mistakes.size} mistakes)` : '';
    return {
      focusIndex: focus,
      mistakeIndices: mistakes,
      isMistake: true,
      countAsHintClick: true,
      message: `Mistake at R${r + 1} C${c + 1} (${v}): ${reason}.${extra}`,
    };
  }
  const empties = board.map((v, i) => (v === 0 ? i : -1)).filter((i) => i >= 0);
  if (empties.length === 0) {
    return { focusIndex: selectedCell, mistakeIndices: new Set(), isMistake: false, countAsHintClick: false, message: 'Puzzle is complete.' };
  }
  if (empties.length <= 3) {
    const focus = selectedCell !== null && empties.includes(selectedCell) ? selectedCell : empties[0];
    const noun = empties.length === 1 ? 'cell' : 'cells';
    return {
      focusIndex: focus,
      mistakeIndices: new Set(),
      isMistake: false,
      countAsHintClick: false,
      message: `All entries so far are right — ${empties.length} ${noun} left to finish.`,
    };
  }
  let focus = empties[0];
  let best = n + 1;
  for (const idx of empties) {
    const r = Math.floor(idx / n);
    const c = idx % n;
    const rowLeft = Array.from({ length: n }, (_, k) => k).filter((k) => board[r * n + k] === 0).length;
    const colLeft = Array.from({ length: n }, (_, k) => k).filter((k) => board[k * n + c] === 0).length;
    const cage = puzzle.cages[puzzle.cageIndexByCell[idx]];
    const cageLeft = cage.cells.filter((cell) => board[cell] === 0).length;
    const score = Math.min(cageLeft, rowLeft, colLeft);
    if (score < best) {
      best = score;
      focus = idx;
    }
  }
  const cage = puzzle.cages[puzzle.cageIndexByCell[focus]];
  return {
    focusIndex: focus,
    mistakeIndices: new Set(),
    isMistake: false,
    countAsHintClick: true,
    message: `No mistakes yet — check R${Math.floor(focus / n) + 1} C${(focus % n) + 1} (cage ${cage.label}).`,
  };
}
