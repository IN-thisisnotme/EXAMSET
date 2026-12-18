import {
  SUDOKU_VARIANTS,
  type KillerCage,
  type SudokuDifficulty,
  type SudokuPuzzle,
  type SudokuVariantId,
} from './sudokuPuzzleEngine';
import type {
  CalcOp,
  CalcudokuCage,
  CalcudokuPuzzle,
  FutoshikiPuzzle,
  InequalityOp,
  TakuzuPuzzle,
} from './relatedLogicGamesEngine';

export const LOGIC_GAMES_SESSIONS_STORAGE_KEY = 'examset_logic_games_sessions_v1';
export const LOGIC_GAMES_SESSIONS_SCHEMA_VERSION = 1;

const MAX_ELAPSED_SECONDS = 86_400 * 30;
const MAX_HINT_COUNT = 10_000;

const VALID_SUDOKU_VARIANTS = new Set<SudokuVariantId>(SUDOKU_VARIANTS.map((v) => v.id));
const VALID_SUDOKU_DIFFICULTIES = new Set<SudokuDifficulty>([
  'EASY',
  'MEDIUM',
  'HARD',
  'EXTREME',
  'TORTURE',
]);
const VALID_INEQUALITY_OPS = new Set<InequalityOp>(['NONE', 'LESS', 'GREATER']);
const VALID_CALC_OPS = new Set<CalcOp>(['SINGLE', 'ADD', 'SUB', 'MUL', 'DIV']);

const CALC_SYMBOLS: Record<CalcOp, string> = {
  SINGLE: '',
  ADD: '+',
  SUB: '−',
  MUL: '×',
  DIV: '÷',
};

export interface SudokuSavedSession {
  variant: SudokuVariantId;
  difficulty: SudokuDifficulty;
  givens: number[];
  solution: number[];
  cages: KillerCage[];
  board: number[];
  notes: number[][];
  elapsedSeconds: number;
  hintCount: number;
  updatedAtMillis: number;
}

export interface SudokuSavedSection {
  lastVariant: SudokuVariantId;
  lastDifficulty: SudokuDifficulty;
  showConflicts: boolean;
  showTimer: boolean;
  highlightSelectedNumber: boolean;
  slots: Record<string, SudokuSavedSession>;
}

export interface FutoshikiSavedSession {
  size: 4 | 5;
  givens: number[];
  solution: number[];
  hOps: InequalityOp[];
  vOps: InequalityOp[];
  board: number[];
  elapsedSeconds: number;
  hintCount: number;
  updatedAtMillis: number;
}

export interface FutoshikiSavedSection {
  lastSize: 4 | 5;
  showConflicts: boolean;
  slots: Record<string, FutoshikiSavedSession>;
}

export interface TakuzuSavedSession {
  size: 6 | 8;
  givens: number[];
  solution: number[];
  board: number[];
  elapsedSeconds: number;
  hintCount: number;
  updatedAtMillis: number;
}

export interface TakuzuSavedSection {
  lastSize: 6 | 8;
  showConflicts: boolean;
  slots: Record<string, TakuzuSavedSession>;
}

export interface CalcudokuSavedCage {
  id: number;
  cells: number[];
  op: CalcOp;
  target: number;
}

export interface CalcudokuSavedSession {
  size: 4 | 5;
  solution: number[];
  cages: CalcudokuSavedCage[];
  board: number[];
  elapsedSeconds: number;
  hintCount: number;
  updatedAtMillis: number;
}

export interface CalcudokuSavedSection {
  lastSize: 4 | 5;
  showConflicts: boolean;
  slots: Record<string, CalcudokuSavedSession>;
}

export interface LogicGamesSavedStore {
  schemaVersion: number;
  guidedMode: boolean;
  sudoku: SudokuSavedSection;
  futoshiki: FutoshikiSavedSection;
  takuzu: TakuzuSavedSection;
  calcudoku: CalcudokuSavedSection;
}

export interface StorageLike {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
}

export function createEmptyLogicGamesSavedStore(): LogicGamesSavedStore {
  return {
    schemaVersion: LOGIC_GAMES_SESSIONS_SCHEMA_VERSION,
    guidedMode: false,
    sudoku: {
      lastVariant: 'CLASSIC_9X9',
      lastDifficulty: 'MEDIUM',
      // [DEPRECATED 2026-12-17] Reason: Live conflict highlighting is governed by top-level guidedMode (default false). Kept for backward JSON compatibility. Restore if: per-game conflict toggles are ever re-enabled.
      showConflicts: false,
      showTimer: false,
      highlightSelectedNumber: true,
      slots: {},
    },
    futoshiki: {
      lastSize: 4,
      showConflicts: false,
      slots: {},
    },
    takuzu: {
      lastSize: 6,
      showConflicts: false,
      slots: {},
    },
    calcudoku: {
      lastSize: 4,
      showConflicts: false,
      slots: {},
    },
  };
}

export function makeSudokuSlotKey(variant: SudokuVariantId, difficulty: SudokuDifficulty): string {
  return `${variant}_${difficulty}`;
}

export function sudokuSessionHasProgress(session: SudokuSavedSession | undefined): boolean {
  if (!session) return false;
  if (session.hintCount > 0) return true;
  for (let i = 0; i < session.board.length; i++) {
    if (session.board[i] !== session.givens[i]) return true;
  }
  for (let i = 0; i < session.notes.length; i++) {
    if (session.notes[i].length > 0) return true;
  }
  return false;
}

export function futoshikiSessionHasProgress(session: FutoshikiSavedSession | undefined): boolean {
  if (!session) return false;
  if (session.hintCount > 0) return true;
  for (let i = 0; i < session.board.length; i++) {
    if (session.board[i] !== session.givens[i]) return true;
  }
  return false;
}

export function takuzuSessionHasProgress(session: TakuzuSavedSession | undefined): boolean {
  if (!session) return false;
  if (session.hintCount > 0) return true;
  for (let i = 0; i < session.board.length; i++) {
    if (session.board[i] !== session.givens[i]) return true;
  }
  return false;
}

export function calcudokuSessionHasProgress(session: CalcudokuSavedSession | undefined): boolean {
  if (!session) return false;
  if (session.hintCount > 0) return true;
  for (let i = 0; i < session.board.length; i++) {
    if (session.board[i] !== 0) return true;
  }
  return false;
}

export function hasAnyInProgressLogicSession(
  store: LogicGamesSavedStore,
  game: 'SUDOKU_STUDIO' | 'FUTOSHIKI_GRID' | 'TAKUZU_BINARY' | 'CALCUDOKU_GRID'
): boolean {
  switch (game) {
    case 'SUDOKU_STUDIO':
      return Object.values(store.sudoku.slots).some((s) => sudokuSessionHasProgress(s));
    case 'FUTOSHIKI_GRID':
      return Object.values(store.futoshiki.slots).some((s) => futoshikiSessionHasProgress(s));
    case 'TAKUZU_BINARY':
      return Object.values(store.takuzu.slots).some((s) => takuzuSessionHasProgress(s));
    case 'CALCUDOKU_GRID':
      return Object.values(store.calcudoku.slots).some((s) => calcudokuSessionHasProgress(s));
  }
}

export function reconstructSudokuPuzzle(session: SudokuSavedSession): SudokuPuzzle {
  const variant = SUDOKU_VARIANTS.find((v) => v.id === session.variant) || SUDOKU_VARIANTS[0];
  const n = variant.size;
  const cageIndexByCell = new Array<number>(n * n).fill(-1);
  session.cages.forEach((cage, idx) => {
    cage.cells.forEach((cell) => {
      if (cell >= 0 && cell < n * n) cageIndexByCell[cell] = idx;
    });
  });
  return {
    variant,
    difficulty: session.difficulty,
    size: n,
    boxRows: variant.boxRows,
    boxCols: variant.boxCols,
    isDiagonal: variant.isDiagonal,
    givens: [...session.givens],
    solution: [...session.solution],
    cages: session.cages.map((c) => ({ id: c.id, cells: [...c.cells], targetSum: c.targetSum })),
    cageIndexByCell,
  };
}

export function reconstructFutoshikiPuzzle(session: FutoshikiSavedSession): FutoshikiPuzzle {
  return {
    size: session.size,
    givens: [...session.givens],
    solution: [...session.solution],
    hOps: [...session.hOps],
    vOps: [...session.vOps],
  };
}

export function reconstructTakuzuPuzzle(session: TakuzuSavedSession): TakuzuPuzzle {
  return {
    size: session.size,
    givens: [...session.givens],
    solution: [...session.solution],
  };
}

export function reconstructCalcudokuPuzzle(session: CalcudokuSavedSession): CalcudokuPuzzle {
  const n = session.size;
  const cages: CalcudokuCage[] = session.cages.map((c) => ({
    id: c.id,
    cells: [...c.cells],
    op: c.op,
    target: c.target,
    label: c.op === 'SINGLE' ? String(c.target) : `${c.target}${CALC_SYMBOLS[c.op]}`,
  }));
  const cageIndexByCell = new Array<number>(n * n).fill(-1);
  cages.forEach((cg, idx) => {
    cg.cells.forEach((cell) => {
      if (cell >= 0 && cell < n * n) cageIndexByCell[cell] = idx;
    });
  });
  return {
    size: n,
    solution: [...session.solution],
    cages,
    cageIndexByCell,
  };
}

function isPlainRecord(val: unknown): val is Record<string, unknown> {
  return typeof val === 'object' && val !== null && !Array.isArray(val);
}

function readIntArray(raw: unknown, expectedLength: number, minVal: number, maxVal: number): number[] | null {
  if (!Array.isArray(raw) || raw.length !== expectedLength) return null;
  const out = new Array<number>(expectedLength);
  for (let i = 0; i < expectedLength; i++) {
    const v = raw[i];
    if (typeof v !== 'number' || !Number.isInteger(v) || v < minVal || v > maxVal) return null;
    out[i] = v;
  }
  return out;
}

function clampInt(raw: unknown, min: number, max: number, fallback: number): number {
  if (typeof raw !== 'number' || !Number.isFinite(raw)) return fallback;
  return Math.max(min, Math.min(max, Math.floor(raw)));
}

function validateKillerCages(raw: unknown, totalCells: number, isKiller: boolean): KillerCage[] | null {
  if (!isKiller) return [];
  if (!Array.isArray(raw) || raw.length === 0) return null;
  const seen = new Uint8Array(totalCells);
  const cages: KillerCage[] = [];
  for (let i = 0; i < raw.length; i++) {
    const item = raw[i];
    if (!isPlainRecord(item)) return null;
    const id = item.id;
    const targetSum = item.targetSum;
    const cellsRaw = item.cells;
    if (
      typeof id !== 'number' ||
      !Number.isInteger(id) ||
      id <= 0 ||
      typeof targetSum !== 'number' ||
      !Number.isInteger(targetSum) ||
      targetSum <= 0 ||
      !Array.isArray(cellsRaw) ||
      cellsRaw.length === 0
    ) {
      return null;
    }
    const cells: number[] = [];
    for (const c of cellsRaw) {
      if (typeof c !== 'number' || !Number.isInteger(c) || c < 0 || c >= totalCells) return null;
      if (seen[c] === 1) return null;
      seen[c] = 1;
      cells.push(c);
    }
    cells.sort((a, b) => a - b);
    cages.push({ id, cells, targetSum });
  }
  for (let i = 0; i < totalCells; i++) {
    if (seen[i] !== 1) return null;
  }
  return cages;
}

function parseSudokuSession(raw: unknown): SudokuSavedSession | null {
  if (!isPlainRecord(raw)) return null;
  const variant = raw.variant;
  const difficulty = raw.difficulty;
  if (typeof variant !== 'string' || !VALID_SUDOKU_VARIANTS.has(variant as SudokuVariantId)) return null;
  if (typeof difficulty !== 'string' || !VALID_SUDOKU_DIFFICULTIES.has(difficulty as SudokuDifficulty)) return null;

  const meta = SUDOKU_VARIANTS.find((v) => v.id === variant);
  if (!meta) return null;
  const n = meta.size;
  const total = n * n;

  const givens = readIntArray(raw.givens, total, 0, n);
  const solution = readIntArray(raw.solution, total, 1, n);
  const boardRaw = readIntArray(raw.board, total, 0, n);
  if (!givens || !solution || !boardRaw) return null;

  for (let i = 0; i < total; i++) {
    if (givens[i] !== 0 && givens[i] !== solution[i]) return null;
  }

  const cages = validateKillerCages(raw.cages, total, meta.isKiller);
  if (!cages) return null;

  if (!Array.isArray(raw.notes) || raw.notes.length !== total) return null;
  const notes: number[][] = new Array(total);
  for (let i = 0; i < total; i++) {
    const cellNotes = raw.notes[i];
    if (!Array.isArray(cellNotes)) return null;
    const dedup = new Set<number>();
    for (const d of cellNotes) {
      if (typeof d === 'number' && Number.isInteger(d) && d >= 1 && d <= n) {
        dedup.add(d);
      }
    }
    notes[i] = Array.from(dedup).sort((a, b) => a - b);
  }

  // Enforce fixed givens immutability
  const board = [...boardRaw];
  for (let i = 0; i < total; i++) {
    if (givens[i] !== 0) {
      board[i] = givens[i];
      notes[i] = [];
    } else if (board[i] !== 0) {
      notes[i] = [];
    }
  }

  return {
    variant: variant as SudokuVariantId,
    difficulty: difficulty as SudokuDifficulty,
    givens,
    solution,
    cages,
    board,
    notes,
    elapsedSeconds: clampInt(raw.elapsedSeconds, 0, MAX_ELAPSED_SECONDS, 0),
    hintCount: clampInt(raw.hintCount, 0, MAX_HINT_COUNT, 0),
    updatedAtMillis: clampInt(raw.updatedAtMillis, 0, Number.MAX_SAFE_INTEGER, 0),
  };
}

function parseFutoshikiSession(raw: unknown): FutoshikiSavedSession | null {
  if (!isPlainRecord(raw)) return null;
  const size = raw.size;
  if (size !== 4 && size !== 5) return null;
  const total = size * size;
  const givens = readIntArray(raw.givens, total, 0, size);
  const solution = readIntArray(raw.solution, total, 1, size);
  const boardRaw = readIntArray(raw.board, total, 0, size);
  if (!givens || !solution || !boardRaw) return null;
  for (let i = 0; i < total; i++) {
    if (givens[i] !== 0 && givens[i] !== solution[i]) return null;
  }

  const hLen = size * (size - 1);
  const vLen = (size - 1) * size;
  if (!Array.isArray(raw.hOps) || raw.hOps.length !== hLen) return null;
  if (!Array.isArray(raw.vOps) || raw.vOps.length !== vLen) return null;
  const hOps: InequalityOp[] = [];
  for (const op of raw.hOps) {
    if (typeof op !== 'string' || !VALID_INEQUALITY_OPS.has(op as InequalityOp)) return null;
    hOps.push(op as InequalityOp);
  }
  const vOps: InequalityOp[] = [];
  for (const op of raw.vOps) {
    if (typeof op !== 'string' || !VALID_INEQUALITY_OPS.has(op as InequalityOp)) return null;
    vOps.push(op as InequalityOp);
  }

  const board = [...boardRaw];
  for (let i = 0; i < total; i++) {
    if (givens[i] !== 0) board[i] = givens[i];
  }

  return {
    size,
    givens,
    solution,
    hOps,
    vOps,
    board,
    elapsedSeconds: clampInt(raw.elapsedSeconds, 0, MAX_ELAPSED_SECONDS, 0),
    hintCount: clampInt(raw.hintCount, 0, MAX_HINT_COUNT, 0),
    updatedAtMillis: clampInt(raw.updatedAtMillis, 0, Number.MAX_SAFE_INTEGER, 0),
  };
}

function parseTakuzuSession(raw: unknown): TakuzuSavedSession | null {
  if (!isPlainRecord(raw)) return null;
  const size = raw.size;
  if (size !== 6 && size !== 8) return null;
  const total = size * size;
  const givens = readIntArray(raw.givens, total, -1, 1);
  const solution = readIntArray(raw.solution, total, 0, 1);
  const boardRaw = readIntArray(raw.board, total, -1, 1);
  if (!givens || !solution || !boardRaw) return null;
  for (let i = 0; i < total; i++) {
    if (givens[i] !== -1 && givens[i] !== solution[i]) return null;
  }

  const board = [...boardRaw];
  for (let i = 0; i < total; i++) {
    if (givens[i] !== -1) board[i] = givens[i];
  }

  return {
    size,
    givens,
    solution,
    board,
    elapsedSeconds: clampInt(raw.elapsedSeconds, 0, MAX_ELAPSED_SECONDS, 0),
    hintCount: clampInt(raw.hintCount, 0, MAX_HINT_COUNT, 0),
    updatedAtMillis: clampInt(raw.updatedAtMillis, 0, Number.MAX_SAFE_INTEGER, 0),
  };
}

function parseCalcudokuSession(raw: unknown): CalcudokuSavedSession | null {
  if (!isPlainRecord(raw)) return null;
  const size = raw.size;
  if (size !== 4 && size !== 5) return null;
  const total = size * size;
  const solution = readIntArray(raw.solution, total, 1, size);
  const board = readIntArray(raw.board, total, 0, size);
  if (!solution || !board) return null;

  if (!Array.isArray(raw.cages) || raw.cages.length === 0) return null;
  const seen = new Uint8Array(total);
  const cages: CalcudokuSavedCage[] = [];
  for (const item of raw.cages) {
    if (!isPlainRecord(item)) return null;
    const id = item.id;
    const op = item.op;
    const target = item.target;
    const cellsRaw = item.cells;
    if (
      typeof id !== 'number' ||
      !Number.isInteger(id) ||
      id <= 0 ||
      typeof op !== 'string' ||
      !VALID_CALC_OPS.has(op as CalcOp) ||
      typeof target !== 'number' ||
      !Number.isInteger(target) ||
      target < 0 ||
      !Array.isArray(cellsRaw) ||
      cellsRaw.length === 0
    ) {
      return null;
    }
    if (op === 'SINGLE' && cellsRaw.length !== 1) return null;
    if ((op === 'SUB' || op === 'DIV') && cellsRaw.length !== 2) return null;
    const cells: number[] = [];
    for (const c of cellsRaw) {
      if (typeof c !== 'number' || !Number.isInteger(c) || c < 0 || c >= total) return null;
      if (seen[c] === 1) return null;
      seen[c] = 1;
      cells.push(c);
    }
    cells.sort((a, b) => a - b);
    cages.push({ id, cells, op: op as CalcOp, target });
  }
  for (let i = 0; i < total; i++) {
    if (seen[i] !== 1) return null;
  }

  return {
    size,
    solution,
    cages,
    board,
    elapsedSeconds: clampInt(raw.elapsedSeconds, 0, MAX_ELAPSED_SECONDS, 0),
    hintCount: clampInt(raw.hintCount, 0, MAX_HINT_COUNT, 0),
    updatedAtMillis: clampInt(raw.updatedAtMillis, 0, Number.MAX_SAFE_INTEGER, 0),
  };
}

export function parseLogicGamesSavedStore(rawJson: string | null | undefined): LogicGamesSavedStore {
  const empty = createEmptyLogicGamesSavedStore();
  if (!rawJson || typeof rawJson !== 'string') return empty;
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return empty;
  }
  if (!isPlainRecord(parsed) || parsed.schemaVersion !== LOGIC_GAMES_SESSIONS_SCHEMA_VERSION) {
    return empty;
  }

  if (typeof parsed.guidedMode === 'boolean') {
    empty.guidedMode = parsed.guidedMode;
  }

  // Sudoku section
  if (isPlainRecord(parsed.sudoku)) {
    const s = parsed.sudoku;
    if (typeof s.lastVariant === 'string' && VALID_SUDOKU_VARIANTS.has(s.lastVariant as SudokuVariantId)) {
      empty.sudoku.lastVariant = s.lastVariant as SudokuVariantId;
    }
    if (typeof s.lastDifficulty === 'string' && VALID_SUDOKU_DIFFICULTIES.has(s.lastDifficulty as SudokuDifficulty)) {
      empty.sudoku.lastDifficulty = s.lastDifficulty as SudokuDifficulty;
    }
    if (typeof s.showConflicts === 'boolean') empty.sudoku.showConflicts = s.showConflicts;
    if (typeof s.showTimer === 'boolean') empty.sudoku.showTimer = s.showTimer;
    if (typeof s.highlightSelectedNumber === 'boolean') {
      empty.sudoku.highlightSelectedNumber = s.highlightSelectedNumber;
    }
    if (isPlainRecord(s.slots)) {
      for (const [, value] of Object.entries(s.slots)) {
        const session = parseSudokuSession(value);
        if (session) {
          empty.sudoku.slots[makeSudokuSlotKey(session.variant, session.difficulty)] = session;
        }
      }
    }
  }

  // Futoshiki section
  if (isPlainRecord(parsed.futoshiki)) {
    const f = parsed.futoshiki;
    if (f.lastSize === 4 || f.lastSize === 5) empty.futoshiki.lastSize = f.lastSize;
    if (typeof f.showConflicts === 'boolean') empty.futoshiki.showConflicts = f.showConflicts;
    if (isPlainRecord(f.slots)) {
      for (const [, value] of Object.entries(f.slots)) {
        const session = parseFutoshikiSession(value);
        if (session) empty.futoshiki.slots[String(session.size)] = session;
      }
    }
  }

  // Takuzu section
  if (isPlainRecord(parsed.takuzu)) {
    const t = parsed.takuzu;
    if (t.lastSize === 6 || t.lastSize === 8) empty.takuzu.lastSize = t.lastSize;
    if (typeof t.showConflicts === 'boolean') empty.takuzu.showConflicts = t.showConflicts;
    if (isPlainRecord(t.slots)) {
      for (const [, value] of Object.entries(t.slots)) {
        const session = parseTakuzuSession(value);
        if (session) empty.takuzu.slots[String(session.size)] = session;
      }
    }
  }

  // Calcudoku section
  if (isPlainRecord(parsed.calcudoku)) {
    const c = parsed.calcudoku;
    if (c.lastSize === 4 || c.lastSize === 5) empty.calcudoku.lastSize = c.lastSize;
    if (typeof c.showConflicts === 'boolean') empty.calcudoku.showConflicts = c.showConflicts;
    if (isPlainRecord(c.slots)) {
      for (const [, value] of Object.entries(c.slots)) {
        const session = parseCalcudokuSession(value);
        if (session) empty.calcudoku.slots[String(session.size)] = session;
      }
    }
  }

  return empty;
}

function defaultStorage(): StorageLike | null {
  try {
    if (typeof window !== 'undefined' && window.localStorage) {
      return window.localStorage;
    }
  } catch {
    // Storage access blocked
  }
  return null;
}

export function loadLogicGamesSavedStore(storage: StorageLike | null = defaultStorage()): LogicGamesSavedStore {
  if (!storage) return createEmptyLogicGamesSavedStore();
  try {
    return parseLogicGamesSavedStore(storage.getItem(LOGIC_GAMES_SESSIONS_STORAGE_KEY));
  } catch {
    return createEmptyLogicGamesSavedStore();
  }
}

export function saveLogicGamesSavedStore(
  store: LogicGamesSavedStore,
  storage: StorageLike | null = defaultStorage()
): boolean {
  if (!storage) return false;
  try {
    const serialized = JSON.stringify({
      ...store,
      schemaVersion: LOGIC_GAMES_SESSIONS_SCHEMA_VERSION,
    });
    storage.setItem(LOGIC_GAMES_SESSIONS_STORAGE_KEY, serialized);
    return true;
  } catch {
    // Handles QuotaExceededError or private-browsing storage restrictions gracefully
    return false;
  }
}

export function updateLogicGamesSavedStore(
  updater: (current: LogicGamesSavedStore) => LogicGamesSavedStore,
  storage: StorageLike | null = defaultStorage()
): LogicGamesSavedStore {
  const current = loadLogicGamesSavedStore(storage);
  const next = updater(current);
  saveLogicGamesSavedStore(next, storage);
  return next;
}
