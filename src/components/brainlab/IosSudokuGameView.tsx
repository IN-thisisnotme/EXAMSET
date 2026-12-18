import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AlertCircle, CheckCircle2, Delete, Lightbulb, Pencil, RefreshCw, Undo2 } from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import type { BrainLabSettings, BrainLabStats } from '../../types/phase5';
import { playSubtleChime } from '../../utils/brainLabEngines';
import {
  loadLogicGamesSavedStore,
  makeSudokuSlotKey,
  reconstructSudokuPuzzle,
  sudokuSessionHasProgress,
  updateLogicGamesSavedStore,
  type SudokuSavedSession,
} from '../../utils/logicGamesPersistence';
import { inspectSudokuHint } from '../../utils/logicPuzzleHintHelper';
import {
  SUDOKU_VARIANTS,
  findSudokuConflicts,
  generateSudokuPuzzle,
  isSudokuSolvedCorrectly,
  type SudokuDifficulty,
  type SudokuPuzzle,
  type SudokuVariantId,
} from '../../utils/sudokuPuzzleEngine';
import { IosSegmentedControl } from '../IosPrimitives';

interface SudokuSnapshot {
  board: number[];
  notes: number[][];
}

interface IosSudokuGameViewProps {
  stats: BrainLabStats;
  settings: BrainLabSettings;
  guidedMode?: boolean;
  highlightSelectedNumber?: boolean;
  showTimer?: boolean;
  onUpdateStats: (updater: (prev: BrainLabStats) => BrainLabStats, studySeconds?: number) => void;
}

const DIFFICULTY_OPTIONS: Array<{ id: SudokuDifficulty; label: string }> = [
  { id: 'EASY', label: 'Easy' },
  { id: 'MEDIUM', label: 'Medium' },
  { id: 'HARD', label: 'Hard' },
  { id: 'EXTREME', label: 'Extreme' },
  { id: 'TORTURE', label: 'Torture' },
];

const DIFFICULTY_TITLES: Record<SudokuDifficulty, string> = {
  EASY: 'Easy',
  MEDIUM: 'Medium',
  HARD: 'Hard',
  EXTREME: 'Extreme',
  TORTURE: 'Torture (Supreme Extreme)',
};

function buildSudokuSession(
  puzzle: SudokuPuzzle,
  board: number[],
  notes: number[][],
  elapsedSeconds: number,
  hintCount: number
): SudokuSavedSession {
  return {
    variant: puzzle.variant.id,
    difficulty: puzzle.difficulty,
    givens: [...puzzle.givens],
    solution: [...puzzle.solution],
    cages: puzzle.cages.map((c) => ({ id: c.id, cells: [...c.cells], targetSum: c.targetSum })),
    board: [...board],
    notes: notes.map((cell) => [...cell]),
    elapsedSeconds,
    hintCount,
    updatedAtMillis: Date.now(),
  };
}

function initializeSudokuState() {
  const store = loadLogicGamesSavedStore();
  const { lastVariant, lastDifficulty, slots } = store.sudoku;
  const saved = slots[makeSudokuSlotKey(lastVariant, lastDifficulty)];
  if (saved) {
    const puzzle = reconstructSudokuPuzzle(saved);
    return {
      variantId: lastVariant,
      difficulty: lastDifficulty,
      puzzle,
      board: [...saved.board],
      notes: saved.notes.map((c) => [...c]),
      elapsedSeconds: saved.elapsedSeconds,
      hintCount: saved.hintCount,
      resumed: sudokuSessionHasProgress(saved),
    };
  }
  const fresh = generateSudokuPuzzle(lastVariant, lastDifficulty);
  const freshBoard = [...fresh.givens];
  const freshNotes = Array.from({ length: fresh.size * fresh.size }, () => [] as number[]);
  updateLogicGamesSavedStore((cur) => ({
    ...cur,
    sudoku: {
      ...cur.sudoku,
      lastVariant,
      lastDifficulty,
      slots: {
        ...cur.sudoku.slots,
        [makeSudokuSlotKey(lastVariant, lastDifficulty)]: buildSudokuSession(
          fresh,
          freshBoard,
          freshNotes,
          0,
          0
        ),
      },
    },
  }));
  return {
    variantId: lastVariant,
    difficulty: lastDifficulty,
    puzzle: fresh,
    board: freshBoard,
    notes: freshNotes,
    elapsedSeconds: 0,
    hintCount: 0,
    resumed: false,
  };
}

export const IosSudokuGameView: React.FC<IosSudokuGameViewProps> = ({
  stats,
  settings,
  guidedMode = false,
  highlightSelectedNumber = true,
  showTimer = false,
  onUpdateStats,
}) => {
  const { colors } = useTheme();
  const [initialState] = useState(() => initializeSudokuState());

  const [variantId, setVariantId] = useState<SudokuVariantId>(initialState.variantId);
  const [difficulty, setDifficulty] = useState<SudokuDifficulty>(initialState.difficulty);
  const [puzzle, setPuzzle] = useState<SudokuPuzzle>(initialState.puzzle);
  const [board, setBoard] = useState<number[]>(initialState.board);
  const [notes, setNotes] = useState<number[][]>(initialState.notes);
  const [undoStack, setUndoStack] = useState<SudokuSnapshot[]>([]);
  const [selectedCell, setSelectedCell] = useState<number | null>(null);
  const [noteMode, setNoteMode] = useState<boolean>(false);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(initialState.elapsedSeconds);
  const [isSolved, setIsSolved] = useState<boolean>(false);
  const [statusBanner, setStatusBanner] = useState<string | null>(
    initialState.resumed ? 'Resumed your saved puzzle.' : null
  );
  const [isHintMistakeBanner, setIsHintMistakeBanner] = useState<boolean>(false);
  const [hintCount, setHintCount] = useState<number>(initialState.hintCount);
  const [hintMistakeCells, setHintMistakeCells] = useState<Set<number>>(() => new Set());

  const liveRef = useRef({
    puzzle,
    board,
    notes,
    elapsedSeconds,
    hintCount,
    isSolved,
    variantId,
    difficulty,
  });
  liveRef.current = {
    puzzle,
    board,
    notes,
    elapsedSeconds,
    hintCount,
    isSolved,
    variantId,
    difficulty,
  };

  const persistCurrentSlot = useCallback(
    (
      targetPuzzle: SudokuPuzzle,
      targetBoard: number[],
      targetNotes: number[][],
      targetElapsed: number,
      targetHints: number
    ) => {
      const key = makeSudokuSlotKey(targetPuzzle.variant.id, targetPuzzle.difficulty);
      const session = buildSudokuSession(
        targetPuzzle,
        targetBoard,
        targetNotes,
        targetElapsed,
        targetHints
      );
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        sudoku: {
          ...cur.sudoku,
          lastVariant: targetPuzzle.variant.id,
          lastDifficulty: targetPuzzle.difficulty,
          slots: {
            ...cur.sudoku.slots,
            [key]: session,
          },
        },
      }));
    },
    []
  );

  const clearSlot = useCallback((vId: SudokuVariantId, diff: SudokuDifficulty) => {
    const key = makeSudokuSlotKey(vId, diff);
    updateLogicGamesSavedStore((cur) => {
      const nextSlots = { ...cur.sudoku.slots };
      delete nextSlots[key];
      return {
        ...cur,
        sudoku: {
          ...cur.sudoku,
          slots: nextSlots,
        },
      };
    });
  }, []);

  const flushActiveElapsed = useCallback(() => {
    const snap = liveRef.current;
    if (snap.isSolved) return;
    persistCurrentSlot(snap.puzzle, snap.board, snap.notes, snap.elapsedSeconds, snap.hintCount);
  }, [persistCurrentSlot]);

  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') flushActiveElapsed();
    };
    const onPageHide = () => flushActiveElapsed();
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', onPageHide);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', onPageHide);
      flushActiveElapsed();
    };
  }, [flushActiveElapsed]);

  const loadNewPuzzle = useCallback(
    (nextVariant: SudokuVariantId, nextDifficulty: SudokuDifficulty) => {
      const next = generateSudokuPuzzle(nextVariant, nextDifficulty);
      const nextBoard = [...next.givens];
      const nextNotes = Array.from({ length: next.size * next.size }, () => [] as number[]);
      setPuzzle(next);
      setBoard(nextBoard);
      setNotes(nextNotes);
      setUndoStack([]);
      setSelectedCell(null);
      setElapsedSeconds(0);
      setIsSolved(false);
      setStatusBanner(null);
      setIsHintMistakeBanner(false);
      setHintCount(0);
      setHintMistakeCells(new Set());
      persistCurrentSlot(next, nextBoard, nextNotes, 0, 0);
    },
    [persistCurrentSlot]
  );

  const switchMode = useCallback(
    (nextVariant: SudokuVariantId, nextDifficulty: SudokuDifficulty) => {
      flushActiveElapsed();
      setVariantId(nextVariant);
      setDifficulty(nextDifficulty);
      const store = loadLogicGamesSavedStore();
      const saved = store.sudoku.slots[makeSudokuSlotKey(nextVariant, nextDifficulty)];
      if (saved) {
        const restored = reconstructSudokuPuzzle(saved);
        setPuzzle(restored);
        setBoard([...saved.board]);
        setNotes(saved.notes.map((c) => [...c]));
        setUndoStack([]);
        setSelectedCell(null);
        setElapsedSeconds(saved.elapsedSeconds);
        setIsSolved(false);
        setHintCount(saved.hintCount);
        setHintMistakeCells(new Set());
        setIsHintMistakeBanner(false);
        setStatusBanner(sudokuSessionHasProgress(saved) ? 'Resumed your saved puzzle.' : null);
        updateLogicGamesSavedStore((cur) => ({
          ...cur,
          sudoku: {
            ...cur.sudoku,
            lastVariant: nextVariant,
            lastDifficulty: nextDifficulty,
          },
        }));
      } else {
        loadNewPuzzle(nextVariant, nextDifficulty);
      }
    },
    [flushActiveElapsed, loadNewPuzzle]
  );

  useEffect(() => {
    if (isSolved) return;
    const t = window.setInterval(() => setElapsedSeconds((s) => s + 1), 1000);
    return () => window.clearInterval(t);
  }, [isSolved, puzzle]);

  const conflicts = useMemo(
    () => (guidedMode ? findSudokuConflicts(board, puzzle) : new Set<number>()),
    [board, puzzle, guidedMode]
  );

  const pushUndo = useCallback(
    (currBoard: number[], currNotes: number[][]) => {
      setUndoStack((prev) => [
        ...prev.slice(-39),
        { board: [...currBoard], notes: currNotes.map((cell) => [...cell]) },
      ]);
    },
    []
  );

  const applyDigit = useCallback(
    (digit: number) => {
      if (isSolved || selectedCell === null || puzzle.givens[selectedCell] !== 0) return;
      pushUndo(board, notes);
      setStatusBanner(null);
      setIsHintMistakeBanner(false);
      setHintMistakeCells((prev) => {
        if (!prev.has(selectedCell)) return prev;
        const next = new Set(prev);
        next.delete(selectedCell);
        return next;
      });

      if (noteMode && digit > 0) {
        const nextNotes = notes.map((c) => [...c]);
        const cur = nextNotes[selectedCell];
        nextNotes[selectedCell] = cur.includes(digit)
          ? cur.filter((d) => d !== digit)
          : [...cur, digit].sort((a, b) => a - b);
        const nextBoard = [...board];
        nextBoard[selectedCell] = 0;
        setNotes(nextNotes);
        setBoard(nextBoard);
        persistCurrentSlot(puzzle, nextBoard, nextNotes, elapsedSeconds, hintCount);
        return;
      }

      const nextBoard = [...board];
      nextBoard[selectedCell] = digit;
      setBoard(nextBoard);

      const n = puzzle.size;
      const r = Math.floor(selectedCell / n);
      const c = selectedCell % n;
      const br = Math.floor(r / puzzle.boxRows) * puzzle.boxRows;
      const bc = Math.floor(c / puzzle.boxCols) * puzzle.boxCols;
      const nextNotes = notes.map((cellNotes, idx) => {
        if (idx === selectedCell) return [];
        if (digit <= 0) return [...cellNotes];
        const cr = Math.floor(idx / n);
        const cc = idx % n;
        const sameBox =
          cr >= br &&
          cr < br + puzzle.boxRows &&
          cc >= bc &&
          cc < bc + puzzle.boxCols;
        if (cr === r || cc === c || sameBox) {
          return cellNotes.filter((d) => d !== digit);
        }
        return [...cellNotes];
      });
      setNotes(nextNotes);

      if (isSudokuSolvedCorrectly(nextBoard, puzzle)) {
        setIsSolved(true);
        setHintMistakeCells(new Set());
        const mins = Math.floor(elapsedSeconds / 60);
        const secs = String(elapsedSeconds % 60).padStart(2, '0');
        setStatusBanner(`Solved cleanly in ${mins}:${secs}.`);
        clearSlot(puzzle.variant.id, puzzle.difficulty);
        if (settings.audioEnabled) playSubtleChime(780, 200);
        onUpdateStats(
          (prev) => ({ ...prev, sudokuSolved: (prev.sudokuSolved || 0) + 1 }),
          Math.max(5, elapsedSeconds)
        );
      } else {
        persistCurrentSlot(puzzle, nextBoard, nextNotes, elapsedSeconds, hintCount);
      }
    },
    [
      board,
      clearSlot,
      elapsedSeconds,
      hintCount,
      isSolved,
      noteMode,
      notes,
      onUpdateStats,
      persistCurrentSlot,
      pushUndo,
      puzzle,
      selectedCell,
      settings.audioEnabled,
    ]
  );

  const handleUndo = useCallback(() => {
    if (isSolved || undoStack.length === 0) return;
    const snap = undoStack[undoStack.length - 1];
    setUndoStack((prev) => prev.slice(0, -1));
    setBoard(snap.board);
    setNotes(snap.notes);
    setHintMistakeCells(new Set());
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    persistCurrentSlot(puzzle, snap.board, snap.notes, elapsedSeconds, hintCount);
  }, [elapsedSeconds, hintCount, isSolved, persistCurrentSlot, puzzle, undoStack]);

  const handleHint = useCallback(() => {
    if (isSolved) return;
    // [DEPRECATED 2026-12-16] Reason: Previous handleHint auto-filled puzzle.solution[targetIdx] without reporting mistakes or tracking hint clicks. Restore if: auto-solve hint is ever requested.
    const res = inspectSudokuHint(board, puzzle, selectedCell);
    const nextHintCount = res.countAsHintClick ? hintCount + 1 : hintCount;
    if (res.countAsHintClick) setHintCount(nextHintCount);
    if (res.focusIndex !== null) setSelectedCell(res.focusIndex);
    setHintMistakeCells(res.mistakeIndices);
    setIsHintMistakeBanner(res.isMistake);
    setStatusBanner(res.message);
    if (res.countAsHintClick) {
      persistCurrentSlot(puzzle, board, notes, elapsedSeconds, nextHintCount);
    }
  }, [board, elapsedSeconds, hintCount, isSolved, notes, persistCurrentSlot, puzzle, selectedCell]);

  // [DEPRECATED 2026-12-17] Reason: Moved Guided Mode, Highlight Selected Number, and Elapsed Timer toggles into BrainLabIosPreferencesSheet. Restore if: inline per-game toggles below keypad are ever re-enabled.
  /*
  const handleToggleConflicts = (checked: boolean) => { ... };
  const handleToggleHighlightSelectedNumber = (checked: boolean) => { ... };
  const handleToggleTimer = (checked: boolean) => { ... };
  */

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (isSolved) return;
      const n = puzzle.size;
      if (e.key >= '1' && e.key <= String(n)) {
        e.preventDefault();
        applyDigit(Number(e.key));
      } else if (e.key === 'Backspace' || e.key === 'Delete' || e.key === '0') {
        e.preventDefault();
        applyDigit(0);
      } else if (e.key.toLowerCase() === 'n') {
        e.preventDefault();
        setNoteMode((v) => !v);
      } else if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'z') {
        e.preventDefault();
        handleUndo();
      } else if (selectedCell !== null && ['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'].includes(e.key)) {
        e.preventDefault();
        const r = Math.floor(selectedCell / n);
        const c = selectedCell % n;
        const nr = e.key === 'ArrowUp' ? (r + n - 1) % n : e.key === 'ArrowDown' ? (r + 1) % n : r;
        const nc = e.key === 'ArrowLeft' ? (c + n - 1) % n : e.key === 'ArrowRight' ? (c + 1) % n : c;
        setSelectedCell(nr * n + nc);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [applyDigit, handleUndo, isSolved, puzzle.size, selectedCell]);

  const n = puzzle.size;
  const selectedVal = selectedCell !== null ? board[selectedCell] : 0;
  const mm = Math.floor(elapsedSeconds / 60);
  const ss = String(elapsedSeconds % 60).padStart(2, '0');
  const metaSummary = [
    showTimer ? `${mm}:${ss}` : null,
    hintCount === 1 ? '1 hint' : `${hintCount} hints`,
    `${stats.sudokuSolved || 0} solved`,
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <div className="max-w-[560px] mx-auto space-y-2.5">
      {/* [DEPRECATED 2026-12-16] Reason: Nested top IosInsetGroupCard + subtitle + pill added visual clutter. Replaced with bare native iOS segmented controls + quiet metadata row. */}
      <div className="space-y-1.5">
        <div className="overflow-x-auto no-scrollbar">
          <IosSegmentedControl
            ariaLabel="Sudoku Variant"
            options={SUDOKU_VARIANTS.map((v) => ({ id: v.id, label: v.shortTitle }))}
            value={variantId}
            onChange={(nextVar) => switchMode(nextVar, difficulty)}
          />
        </div>

        <div className="overflow-x-auto no-scrollbar">
          <IosSegmentedControl
            ariaLabel="Sudoku Difficulty"
            options={DIFFICULTY_OPTIONS}
            value={difficulty}
            onChange={(nextDiff) => switchMode(variantId, nextDiff)}
          />
        </div>

        <div className="flex items-center justify-between gap-2 px-1 text-xs font-medium" style={{ color: colors.inkMuted }}>
          <span className="truncate">
            {puzzle.variant.title} · {DIFFICULTY_TITLES[difficulty]}
          </span>
          <span className="tabular-nums shrink-0" data-testid="sudoku-meta-summary">{metaSummary}</span>
        </div>
      </div>

      {/* Clean Native iOS Sudoku Grid */}
      <div
        className="w-full max-w-[440px] mx-auto aspect-square rounded-[14px] p-0.5"
        style={{
          backgroundColor: colors.surfaceElevated || colors.surface,
          border: `1.2px solid ${colors.inkBold}`,
        }}
      >
        <div
          className="w-full h-full grid"
          style={{
            gridTemplateColumns: `repeat(${n}, minmax(0, 1fr))`,
            gridTemplateRows: `repeat(${n}, minmax(0, 1fr))`,
          }}
        >
          {board.map((value, idx) => {
            const r = Math.floor(idx / n);
            const c = idx % n;
            const isGiven = puzzle.givens[idx] !== 0;
            const isSelected = selectedCell === idx;
            const isConflict = conflicts.has(idx);
            const isHintMistake = hintMistakeCells.has(idx);
            const isDiag = puzzle.variant.isDiagonal && (r === c || r + c === n - 1);
            const isMatch = highlightSelectedNumber && selectedVal > 0 && value === selectedVal && !isSelected;

            const cageIdx = puzzle.cageIndexByCell[idx];
            const cage = cageIdx >= 0 ? puzzle.cages[cageIdx] : null;
            const showCageSum = Boolean(cage && cage.cells[0] === idx);

            const rightThick = c < n - 1 && (c + 1) % puzzle.boxCols === 0;
            const bottomThick = r < n - 1 && (r + 1) % puzzle.boxRows === 0;

            const cageTop = cageIdx >= 0 && (r === 0 || puzzle.cageIndexByCell[(r - 1) * n + c] !== cageIdx);
            const cageBottom = cageIdx >= 0 && (r === n - 1 || puzzle.cageIndexByCell[(r + 1) * n + c] !== cageIdx);
            const cageLeft = cageIdx >= 0 && (c === 0 || puzzle.cageIndexByCell[r * n + (c - 1)] !== cageIdx);
            const cageRight = cageIdx >= 0 && (c === n - 1 || puzzle.cageIndexByCell[r * n + (c + 1)] !== cageIdx);

            // [DEPRECATED 2026-12-16] Reason: Removed multi-tone cell fills on givens, peers, and diagonals for crisp native iOS styling.
            const bg = isSolved
              ? 'rgba(13, 148, 136, 0.12)'
              : isHintMistake || isConflict
                ? 'rgba(220, 38, 38, 0.15)'
                : isSelected
                  ? 'rgba(13, 148, 136, 0.18)'
                  : isMatch
                    ? 'rgba(13, 148, 136, 0.08)'
                    : 'transparent';

            const cellNotes = notes[idx] || [];

            return (
              <button
                key={idx}
                type="button"
                data-testid={`sudoku-cell-${idx}`}
                disabled={isSolved}
                onClick={() => setSelectedCell(idx)}
                aria-label={`Row ${r + 1} Column ${c + 1}${value > 0 ? ` value ${value}` : ' empty'}${isConflict ? ', conflict' : ''}`}
                className="relative flex items-center justify-center select-none focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: bg,
                  borderRight:
                    c < n - 1
                      ? `${rightThick ? 1.5 : 0.6}px solid ${rightThick ? colors.inkBold : colors.border}`
                      : 'none',
                  borderBottom:
                    r < n - 1
                      ? `${bottomThick ? 1.5 : 0.6}px solid ${bottomThick ? colors.inkBold : colors.border}`
                      : 'none',
                }}
              >
                {isDiag && !isSelected && !isSolved && (
                  <span
                    className="pointer-events-none absolute top-1 right-1 w-1 h-1 rounded-full opacity-40"
                    style={{ backgroundColor: colors.teal }}
                  />
                )}
                {cageIdx >= 0 && (
                  <span
                    className="pointer-events-none absolute inset-[2px]"
                    style={{
                      borderTop: cageTop ? `1px dashed ${colors.teal}` : 'none',
                      borderBottom: cageBottom ? `1px dashed ${colors.teal}` : 'none',
                      borderLeft: cageLeft ? `1px dashed ${colors.teal}` : 'none',
                      borderRight: cageRight ? `1px dashed ${colors.teal}` : 'none',
                    }}
                  />
                )}
                {showCageSum && cage && (
                  <span
                    className="pointer-events-none absolute top-[2px] left-[3px] text-[9px] font-bold leading-none"
                    style={{ color: colors.tealDark }}
                  >
                    {cage.targetSum}
                  </span>
                )}
                {value !== 0 ? (
                  <span
                    className="leading-none"
                    style={{
                      fontSize: n === 9 ? 'clamp(14px, 3.8vw, 20px)' : 'clamp(16px, 4.5vw, 22px)',
                      fontWeight: isGiven ? 700 : 500,
                      color: isHintMistake || isConflict ? colors.red : isGiven ? colors.inkBold : colors.tealDark,
                    }}
                  >
                    {value}
                  </span>
                ) : cellNotes.length > 0 ? (
                  <div
                    className="grid w-full h-full p-0.5 place-items-center"
                    style={{
                      gridTemplateColumns: `repeat(${n <= 4 ? 2 : 3}, minmax(0, 1fr))`,
                    }}
                  >
                    {Array.from({ length: n }, (_, k) => k + 1).map((d) => (
                      <span
                        key={d}
                        className="text-[8px] leading-none font-medium"
                        style={{ color: colors.inkMuted }}
                      >
                        {cellNotes.includes(d) ? d : ''}
                      </span>
                    ))}
                  </div>
                ) : null}
              </button>
            );
          })}
        </div>
      </div>

      {/* Fixed-height status slot prevents Action Bar & Keypad from jumping when hints, errors, resume, or solved banners appear */}
      <div
        role="status"
        aria-live="polite"
        className="h-[46px] flex items-center"
      >
        {(isSolved || statusBanner) && (
          <div
            data-testid="sudoku-status-banner"
            className="w-full rounded-[10px] px-3 py-1.5 flex items-center gap-2 text-xs font-medium"
            style={{
              backgroundColor: !isSolved && isHintMistakeBanner ? 'rgba(220, 38, 38, 0.08)' : 'rgba(13, 148, 136, 0.10)',
              color: colors.inkBold,
            }}
          >
            {!isSolved && isHintMistakeBanner ? (
              <AlertCircle className="w-4 h-4 shrink-0" style={{ color: colors.red }} />
            ) : (
              <CheckCircle2 className="w-4 h-4 shrink-0" style={{ color: colors.tealDark }} />
            )}
            <span className="line-clamp-2 leading-snug">{statusBanner}</span>
          </div>
        )}
      </div>

      {/* Minimal iOS Action Bar */}
      <div className="flex flex-wrap items-center justify-center gap-1.5">
        <button
          type="button"
          onClick={handleUndo}
          disabled={undoStack.length === 0 || isSolved}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Undo2 className="w-4 h-4" style={{ color: colors.teal }} />
          Undo
        </button>

        <button
          type="button"
          onClick={() => setNoteMode((v) => !v)}
          disabled={isSolved}
          aria-pressed={noteMode}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5"
          style={{
            backgroundColor: noteMode ? 'rgba(13, 148, 136, 0.14)' : 'transparent',
            color: noteMode ? colors.tealDark : colors.inkBold,
          }}
        >
          <Pencil className="w-4 h-4" style={{ color: noteMode ? colors.tealDark : colors.teal }} />
          {noteMode ? 'Notes On' : 'Notes'}
        </button>

        <button
          type="button"
          onClick={() => applyDigit(0)}
          disabled={isSolved || selectedCell === null || puzzle.givens[selectedCell] !== 0}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Delete className="w-4 h-4" style={{ color: colors.teal }} />
          Erase
        </button>

        <button
          type="button"
          data-testid="sudoku-hint-btn"
          onClick={handleHint}
          disabled={isSolved}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Lightbulb className="w-4 h-4" style={{ color: colors.teal }} />
          {hintCount > 0 ? `Hint · ${hintCount}` : 'Hint'}
        </button>

        <button
          type="button"
          data-testid="sudoku-new-btn"
          onClick={() => loadNewPuzzle(variantId, difficulty)}
          className="min-h-[44px] px-3 rounded-[10px] text-[13px] font-semibold inline-flex items-center gap-1.5"
          style={{ backgroundColor: 'rgba(13, 148, 136, 0.14)', color: colors.tealDark }}
        >
          <RefreshCw className="w-3.5 h-3.5" />
          New
        </button>
      </div>

      {/* Clean Numeric Keypad */}
      {!isSolved && (
        <div className="flex flex-wrap items-center justify-center gap-1.5">
          {Array.from({ length: n }, (_, i) => i + 1).map((num) => {
            const placed = board.filter((v) => v === num).length;
            const remaining = Math.max(0, n - placed);
            return (
              <button
                key={num}
                type="button"
                data-testid={`sudoku-pad-${num}`}
                onClick={() => applyDigit(num)}
                className="min-w-[44px] min-h-[46px] px-2.5 py-1 rounded-[10px] border flex flex-col items-center justify-center transition"
                style={{
                  backgroundColor: remaining === 0 ? 'transparent' : colors.surface,
                  borderColor: colors.border,
                  opacity: remaining === 0 ? 0.45 : 1,
                }}
              >
                <span className="text-[15px] font-semibold leading-tight" style={{ color: colors.inkBold }}>
                  {num}
                </span>
                <span className="text-[9px] leading-none" style={{ color: colors.inkMuted }}>
                  {remaining}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {/* [DEPRECATED 2026-12-17] Reason: Moved Guided Mode (replaces Highlight Conflicts), Highlight Selected Number, and Elapsed Timer toggles into BrainLabIosPreferencesSheet to declutter gameplay. Restore if: inline toggle card below keypad is requested again. */}
      {/*
      <IosInsetGroupCard>
        Highlight Conflicts / Highlight Selected Number / Elapsed Timer switches
      </IosInsetGroupCard>
      */}
    </div>
  );
};
