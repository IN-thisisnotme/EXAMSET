import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AlertCircle, CheckCircle2, Delete, Lightbulb, RefreshCw, Undo2 } from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import type { BrainLabSettings, BrainLabStats } from '../../types/phase5';
import { playSubtleChime } from '../../utils/brainLabEngines';
import {
  calcudokuSessionHasProgress,
  futoshikiSessionHasProgress,
  loadLogicGamesSavedStore,
  reconstructCalcudokuPuzzle,
  reconstructFutoshikiPuzzle,
  reconstructTakuzuPuzzle,
  takuzuSessionHasProgress,
  updateLogicGamesSavedStore,
  type CalcudokuSavedSession,
  type FutoshikiSavedSession,
  type TakuzuSavedSession,
} from '../../utils/logicGamesPersistence';
import {
  inspectCalcudokuHint,
  inspectFutoshikiHint,
  inspectTakuzuHint,
} from '../../utils/logicPuzzleHintHelper';
import {
  findCalcudokuConflicts,
  findFutoshikiConflicts,
  findTakuzuConflicts,
  generateCalcudokuPuzzle,
  generateFutoshikiPuzzle,
  generateTakuzuPuzzle,
  isCalcudokuSolved,
  isFutoshikiSolved,
  isTakuzuSolved,
  type CalcudokuPuzzle,
  type FutoshikiPuzzle,
  type TakuzuPuzzle,
} from '../../utils/relatedLogicGamesEngine';
import { IosSegmentedControl } from '../IosPrimitives';

interface RelatedGameProps {
  stats: BrainLabStats;
  settings: BrainLabSettings;
  guidedMode?: boolean;
  onUpdateStats: (updater: (prev: BrainLabStats) => BrainLabStats, studySeconds?: number) => void;
}

// =========================================================================
// 1. Futoshiki (Inequality Grid: 4x4 & 5x5)
// =========================================================================

function buildFutoshikiSession(
  puzzle: FutoshikiPuzzle,
  board: number[],
  elapsedSeconds: number,
  hintCount: number
): FutoshikiSavedSession {
  return {
    size: puzzle.size,
    givens: [...puzzle.givens],
    solution: [...puzzle.solution],
    hOps: [...puzzle.hOps],
    vOps: [...puzzle.vOps],
    board: [...board],
    elapsedSeconds,
    hintCount,
    updatedAtMillis: Date.now(),
  };
}

function initFutoshikiState() {
  const store = loadLogicGamesSavedStore();
  const { lastSize, slots } = store.futoshiki;
  const saved = slots[String(lastSize)];
  if (saved) {
    return {
      gridSize: String(lastSize) as '4' | '5',
      puzzle: reconstructFutoshikiPuzzle(saved),
      board: [...saved.board],
      elapsedSeconds: saved.elapsedSeconds,
      hintCount: saved.hintCount,
      resumed: futoshikiSessionHasProgress(saved),
    };
  }
  const fresh = generateFutoshikiPuzzle(lastSize);
  const freshBoard = [...fresh.givens];
  updateLogicGamesSavedStore((cur) => ({
    ...cur,
    futoshiki: {
      ...cur.futoshiki,
      lastSize,
      slots: {
        ...cur.futoshiki.slots,
        [String(lastSize)]: buildFutoshikiSession(fresh, freshBoard, 0, 0),
      },
    },
  }));
  return {
    gridSize: String(lastSize) as '4' | '5',
    puzzle: fresh,
    board: freshBoard,
    elapsedSeconds: 0,
    hintCount: 0,
    resumed: false,
  };
}

export const IosFutoshikiGameView: React.FC<RelatedGameProps> = ({
  stats,
  settings,
  guidedMode = false,
  onUpdateStats,
}) => {
  const { colors } = useTheme();
  const [initialState] = useState(() => initFutoshikiState());

  const [gridSize, setGridSize] = useState<'4' | '5'>(initialState.gridSize);
  const [puzzle, setPuzzle] = useState<FutoshikiPuzzle>(initialState.puzzle);
  const [board, setBoard] = useState<number[]>(initialState.board);
  const [undoStack, setUndoStack] = useState<number[][]>([]);
  const [selectedCell, setSelectedCell] = useState<number | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(initialState.elapsedSeconds);
  const [isSolved, setIsSolved] = useState<boolean>(false);
  const [hintCount, setHintCount] = useState<number>(initialState.hintCount);
  const [hintMistakeCells, setHintMistakeCells] = useState<Set<number>>(() => new Set());
  const [statusBanner, setStatusBanner] = useState<string | null>(
    initialState.resumed ? 'Resumed your saved Futoshiki grid.' : null
  );
  const [isHintMistakeBanner, setIsHintMistakeBanner] = useState<boolean>(false);

  const liveRef = useRef({ puzzle, board, elapsedSeconds, hintCount, isSolved });
  liveRef.current = { puzzle, board, elapsedSeconds, hintCount, isSolved };

  const persistSlot = useCallback(
    (targetPuzzle: FutoshikiPuzzle, targetBoard: number[], targetElapsed: number, targetHints: number) => {
      const session = buildFutoshikiSession(targetPuzzle, targetBoard, targetElapsed, targetHints);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        futoshiki: {
          ...cur.futoshiki,
          lastSize: targetPuzzle.size,
          slots: {
            ...cur.futoshiki.slots,
            [String(targetPuzzle.size)]: session,
          },
        },
      }));
    },
    []
  );

  const clearSlot = useCallback((sizeNum: 4 | 5) => {
    updateLogicGamesSavedStore((cur) => {
      const nextSlots = { ...cur.futoshiki.slots };
      delete nextSlots[String(sizeNum)];
      return { ...cur, futoshiki: { ...cur.futoshiki, slots: nextSlots } };
    });
  }, []);

  const flushElapsed = useCallback(() => {
    const snap = liveRef.current;
    if (snap.isSolved) return;
    persistSlot(snap.puzzle, snap.board, snap.elapsedSeconds, snap.hintCount);
  }, [persistSlot]);

  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') flushElapsed();
    };
    const onPageHide = () => flushElapsed();
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', onPageHide);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', onPageHide);
      flushElapsed();
    };
  }, [flushElapsed]);

  useEffect(() => {
    if (isSolved) return;
    const t = window.setInterval(() => setElapsedSeconds((s) => s + 1), 1000);
    return () => window.clearInterval(t);
  }, [isSolved, puzzle]);

  const startNew = (sizeNum: 4 | 5) => {
    const next = generateFutoshikiPuzzle(sizeNum);
    const nextBoard = [...next.givens];
    setGridSize(String(sizeNum) as '4' | '5');
    setPuzzle(next);
    setBoard(nextBoard);
    setUndoStack([]);
    setSelectedCell(null);
    setElapsedSeconds(0);
    setIsSolved(false);
    setHintCount(0);
    setHintMistakeCells(new Set());
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    persistSlot(next, nextBoard, 0, 0);
  };

  const switchSize = (sizeNum: 4 | 5) => {
    flushElapsed();
    const store = loadLogicGamesSavedStore();
    const saved = store.futoshiki.slots[String(sizeNum)];
    if (saved) {
      setGridSize(String(sizeNum) as '4' | '5');
      setPuzzle(reconstructFutoshikiPuzzle(saved));
      setBoard([...saved.board]);
      setUndoStack([]);
      setSelectedCell(null);
      setElapsedSeconds(saved.elapsedSeconds);
      setIsSolved(false);
      setHintCount(saved.hintCount);
      setHintMistakeCells(new Set());
      setIsHintMistakeBanner(false);
      setStatusBanner(futoshikiSessionHasProgress(saved) ? 'Resumed your saved Futoshiki grid.' : null);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        futoshiki: { ...cur.futoshiki, lastSize: sizeNum },
      }));
    } else {
      startNew(sizeNum);
    }
  };

  const conflicts = useMemo(
    () => (guidedMode ? findFutoshikiConflicts(board, puzzle) : new Set<number>()),
    [board, puzzle, guidedMode]
  );

  const placeValue = (val: number) => {
    if (isSolved || selectedCell === null || puzzle.givens[selectedCell] !== 0) return;
    setUndoStack((prev) => [...prev.slice(-29), [...board]]);
    const next = [...board];
    next[selectedCell] = val;
    setBoard(next);
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    setHintMistakeCells((prev) => {
      if (!prev.has(selectedCell)) return prev;
      const copy = new Set(prev);
      copy.delete(selectedCell);
      return copy;
    });
    if (isFutoshikiSolved(next, puzzle)) {
      setIsSolved(true);
      setHintMistakeCells(new Set());
      clearSlot(puzzle.size);
      if (settings.audioEnabled) playSubtleChime(780, 200);
      onUpdateStats(
        (prev) => ({ ...prev, relatedLogicSolved: (prev.relatedLogicSolved || 0) + 1 }),
        Math.max(5, elapsedSeconds)
      );
    } else {
      persistSlot(puzzle, next, elapsedSeconds, hintCount);
    }
  };

  // [DEPRECATED 2026-12-17] Reason: Conflict highlighting moved to Guided Mode in BrainLabIosPreferencesSheet. Restore if: per-game toggle card is re-enabled.

  const n = puzzle.size;

  return (
    <div className="max-w-[560px] mx-auto space-y-2.5">
      {/* [DEPRECATED 2026-12-16] Reason: Removed bulky top IosInsetGroupCard & filler subtitle for clean native iOS styling. */}
      <div className="space-y-1.5">
        <IosSegmentedControl
          ariaLabel="Futoshiki size"
          options={[
            { id: '4', label: '4×4 Quick' },
            { id: '5', label: '5×5 Classic' },
          ]}
          value={gridSize}
          onChange={(v) => switchSize(v === '5' ? 5 : 4)}
        />
        <div className="flex items-center justify-between px-1 text-xs font-medium" style={{ color: colors.inkMuted }}>
          <span>Futoshiki</span>
          <span className="tabular-nums">
            {hintCount === 1 ? '1 hint' : `${hintCount} hints`} · {stats.relatedLogicSolved || 0} solved
          </span>
        </div>
      </div>

      <div
        className="w-full max-w-[390px] mx-auto rounded-[14px] p-2.5 border space-y-1"
        style={{ backgroundColor: colors.surfaceElevated || colors.surface, borderColor: colors.border }}
      >
        {Array.from({ length: n }, (_, r) => (
          <React.Fragment key={r}>
            <div className="flex items-center">
              {Array.from({ length: n }, (_, c) => {
                const idx = r * n + c;
                const val = board[idx];
                const isGiven = puzzle.givens[idx] !== 0;
                const isSelected = selectedCell === idx;
                const isConflict = conflicts.has(idx);
                const isHintMistake = hintMistakeCells.has(idx);
                return (
                  <React.Fragment key={idx}>
                    <button
                      type="button"
                      disabled={isSolved}
                      onClick={() => setSelectedCell(idx)}
                      aria-label={`Row ${r + 1} Column ${c + 1}${val > 0 ? ` value ${val}` : ''}${isConflict ? ', conflict' : ''}`}
                      className="flex-1 aspect-square rounded-[9px] border flex items-center justify-center text-base transition"
                      style={{
                        backgroundColor: isSolved
                          ? 'rgba(13, 148, 136, 0.12)'
                          : isHintMistake || isConflict
                            ? 'rgba(220, 38, 38, 0.15)'
                            : isSelected
                              ? 'rgba(13, 148, 136, 0.18)'
                              : 'transparent',
                        borderColor: isSelected
                          ? colors.teal
                          : isHintMistake || isConflict
                            ? colors.red
                            : colors.border,
                        borderWidth: isSelected ? '1.8px' : '0.8px',
                        fontWeight: isGiven ? 700 : 500,
                        color: isHintMistake || isConflict ? colors.red : isGiven ? colors.inkBold : colors.tealDark,
                      }}
                    >
                      {val !== 0 ? val : ''}
                    </button>
                    {c < n - 1 && (
                      <span
                        className="w-4 text-center text-sm font-bold shrink-0"
                        style={{ color: colors.amber }}
                      >
                        {puzzle.hOps[r * (n - 1) + c] === 'LESS'
                          ? '<'
                          : puzzle.hOps[r * (n - 1) + c] === 'GREATER'
                            ? '>'
                            : ''}
                      </span>
                    )}
                  </React.Fragment>
                );
              })}
            </div>
            {r < n - 1 && (
              <div className="flex items-center h-4">
                {Array.from({ length: n }, (_, c) => (
                  <React.Fragment key={c}>
                    <span
                      className="flex-1 text-center text-xs font-bold leading-none"
                      style={{ color: colors.amber }}
                    >
                      {puzzle.vOps[r * n + c] === 'LESS'
                        ? '∧'
                        : puzzle.vOps[r * n + c] === 'GREATER'
                          ? '∨'
                          : ''}
                    </span>
                    {c < n - 1 && <span className="w-4 shrink-0" />}
                  </React.Fragment>
                ))}
              </div>
            )}
          </React.Fragment>
        ))}
      </div>

      <RelatedStatusBanner
        message={isSolved ? 'Futoshiki solved!' : statusBanner}
        isError={!isSolved && isHintMistakeBanner}
      />

      <div className="flex flex-wrap items-center justify-center gap-1.5">
        <button
          type="button"
          disabled={undoStack.length === 0 || isSolved}
          onClick={() => {
            const prev = undoStack[undoStack.length - 1];
            setUndoStack((s) => s.slice(0, -1));
            setBoard(prev);
            setHintMistakeCells(new Set());
            setStatusBanner(null);
            setIsHintMistakeBanner(false);
            persistSlot(puzzle, prev, elapsedSeconds, hintCount);
          }}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Undo2 className="w-4 h-4" style={{ color: colors.teal }} /> Undo
        </button>
        <button
          type="button"
          disabled={isSolved || selectedCell === null || puzzle.givens[selectedCell] !== 0}
          onClick={() => placeValue(0)}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Delete className="w-4 h-4" style={{ color: colors.teal }} /> Erase
        </button>
        <button
          type="button"
          disabled={isSolved}
          onClick={() => {
            // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled puzzle.solution[idx] instead of pointing out mistakes and counting clicks.
            const res = inspectFutoshikiHint(board, puzzle, selectedCell);
            const nextHints = res.countAsHintClick ? hintCount + 1 : hintCount;
            if (res.countAsHintClick) setHintCount(nextHints);
            if (res.focusIndex !== null) setSelectedCell(res.focusIndex);
            setHintMistakeCells(res.mistakeIndices);
            setIsHintMistakeBanner(res.isMistake);
            setStatusBanner(res.message);
            if (res.countAsHintClick) persistSlot(puzzle, board, elapsedSeconds, nextHints);
          }}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Lightbulb className="w-4 h-4" style={{ color: colors.teal }} /> {hintCount > 0 ? `Hint · ${hintCount}` : 'Hint'}
        </button>
        <button
          type="button"
          onClick={() => startNew(n)}
          className="min-h-[44px] px-3 rounded-[10px] text-[13px] font-semibold inline-flex items-center gap-1.5"
          style={{ backgroundColor: 'rgba(13, 148, 136, 0.14)', color: colors.tealDark }}
        >
          <RefreshCw className="w-3.5 h-3.5" /> New
        </button>
      </div>

      {!isSolved && (
        <div className="flex flex-wrap justify-center gap-1.5">
          {Array.from({ length: n }, (_, i) => i + 1).map((num) => (
            <button
              key={num}
              type="button"
              onClick={() => placeValue(num)}
              className="min-w-[48px] min-h-[48px] rounded-[10px] border text-base font-semibold"
              style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
            >
              {num}
            </button>
          ))}
        </div>
      )}

      {/* [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline toggle card is wanted. */}
    </div>
  );
};

// =========================================================================
// 2. Takuzu / Binairo (6x6 & 8x8)
// =========================================================================

function buildTakuzuSession(
  puzzle: TakuzuPuzzle,
  board: number[],
  elapsedSeconds: number,
  hintCount: number
): TakuzuSavedSession {
  return {
    size: puzzle.size,
    givens: [...puzzle.givens],
    solution: [...puzzle.solution],
    board: [...board],
    elapsedSeconds,
    hintCount,
    updatedAtMillis: Date.now(),
  };
}

function initTakuzuState() {
  const store = loadLogicGamesSavedStore();
  const { lastSize, slots } = store.takuzu;
  const saved = slots[String(lastSize)];
  if (saved) {
    return {
      gridSize: String(lastSize) as '6' | '8',
      puzzle: reconstructTakuzuPuzzle(saved),
      board: [...saved.board],
      elapsedSeconds: saved.elapsedSeconds,
      hintCount: saved.hintCount,
      resumed: takuzuSessionHasProgress(saved),
    };
  }
  const fresh = generateTakuzuPuzzle(lastSize);
  const freshBoard = [...fresh.givens];
  updateLogicGamesSavedStore((cur) => ({
    ...cur,
    takuzu: {
      ...cur.takuzu,
      lastSize,
      slots: {
        ...cur.takuzu.slots,
        [String(lastSize)]: buildTakuzuSession(fresh, freshBoard, 0, 0),
      },
    },
  }));
  return {
    gridSize: String(lastSize) as '6' | '8',
    puzzle: fresh,
    board: freshBoard,
    elapsedSeconds: 0,
    hintCount: 0,
    resumed: false,
  };
}

export const IosTakuzuGameView: React.FC<RelatedGameProps> = ({
  stats,
  settings,
  guidedMode = false,
  onUpdateStats,
}) => {
  const { colors } = useTheme();
  const [initialState] = useState(() => initTakuzuState());

  const [gridSize, setGridSize] = useState<'6' | '8'>(initialState.gridSize);
  const [puzzle, setPuzzle] = useState<TakuzuPuzzle>(initialState.puzzle);
  const [board, setBoard] = useState<number[]>(initialState.board);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(initialState.elapsedSeconds);
  const [isSolved, setIsSolved] = useState<boolean>(false);
  const [selectedCell, setSelectedCell] = useState<number | null>(null);
  const [hintCount, setHintCount] = useState<number>(initialState.hintCount);
  const [hintMistakeCells, setHintMistakeCells] = useState<Set<number>>(() => new Set());
  const [statusBanner, setStatusBanner] = useState<string | null>(
    initialState.resumed ? 'Resumed your saved Takuzu grid.' : null
  );
  const [isHintMistakeBanner, setIsHintMistakeBanner] = useState<boolean>(false);

  const liveRef = useRef({ puzzle, board, elapsedSeconds, hintCount, isSolved });
  liveRef.current = { puzzle, board, elapsedSeconds, hintCount, isSolved };

  const persistSlot = useCallback(
    (targetPuzzle: TakuzuPuzzle, targetBoard: number[], targetElapsed: number, targetHints: number) => {
      const session = buildTakuzuSession(targetPuzzle, targetBoard, targetElapsed, targetHints);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        takuzu: {
          ...cur.takuzu,
          lastSize: targetPuzzle.size,
          slots: {
            ...cur.takuzu.slots,
            [String(targetPuzzle.size)]: session,
          },
        },
      }));
    },
    []
  );

  const clearSlot = useCallback((sizeNum: 6 | 8) => {
    updateLogicGamesSavedStore((cur) => {
      const nextSlots = { ...cur.takuzu.slots };
      delete nextSlots[String(sizeNum)];
      return { ...cur, takuzu: { ...cur.takuzu, slots: nextSlots } };
    });
  }, []);

  const flushElapsed = useCallback(() => {
    const snap = liveRef.current;
    if (snap.isSolved) return;
    persistSlot(snap.puzzle, snap.board, snap.elapsedSeconds, snap.hintCount);
  }, [persistSlot]);

  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') flushElapsed();
    };
    const onPageHide = () => flushElapsed();
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', onPageHide);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', onPageHide);
      flushElapsed();
    };
  }, [flushElapsed]);

  useEffect(() => {
    if (isSolved) return;
    const t = window.setInterval(() => setElapsedSeconds((s) => s + 1), 1000);
    return () => window.clearInterval(t);
  }, [isSolved, puzzle]);

  const startNew = (sizeNum: 6 | 8) => {
    const next = generateTakuzuPuzzle(sizeNum);
    const nextBoard = [...next.givens];
    setGridSize(String(sizeNum) as '6' | '8');
    setPuzzle(next);
    setBoard(nextBoard);
    setElapsedSeconds(0);
    setIsSolved(false);
    setSelectedCell(null);
    setHintCount(0);
    setHintMistakeCells(new Set());
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    persistSlot(next, nextBoard, 0, 0);
  };

  const switchSize = (sizeNum: 6 | 8) => {
    flushElapsed();
    const store = loadLogicGamesSavedStore();
    const saved = store.takuzu.slots[String(sizeNum)];
    if (saved) {
      setGridSize(String(sizeNum) as '6' | '8');
      setPuzzle(reconstructTakuzuPuzzle(saved));
      setBoard([...saved.board]);
      setElapsedSeconds(saved.elapsedSeconds);
      setIsSolved(false);
      setSelectedCell(null);
      setHintCount(saved.hintCount);
      setHintMistakeCells(new Set());
      setIsHintMistakeBanner(false);
      setStatusBanner(takuzuSessionHasProgress(saved) ? 'Resumed your saved Takuzu grid.' : null);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        takuzu: { ...cur.takuzu, lastSize: sizeNum },
      }));
    } else {
      startNew(sizeNum);
    }
  };

  // [DEPRECATED 2026-12-17] Reason: Conflict highlighting moved to Guided Mode in BrainLabIosPreferencesSheet. Restore if: per-game toggle card is re-enabled.
  const conflicts = useMemo(
    () => (guidedMode ? findTakuzuConflicts(board, puzzle.size) : new Set<number>()),
    [board, puzzle.size, guidedMode]
  );

  const n = puzzle.size;

  return (
    <div className="max-w-[560px] mx-auto space-y-2.5">
      <div className="space-y-1.5">
        <IosSegmentedControl
          ariaLabel="Takuzu size"
          options={[
            { id: '6', label: '6×6 Balanced' },
            { id: '8', label: '8×8 Challenge' },
          ]}
          value={gridSize}
          onChange={(v) => switchSize(v === '8' ? 8 : 6)}
        />
        <div className="flex items-center justify-between px-1 text-xs font-medium" style={{ color: colors.inkMuted }}>
          <span>Takuzu (0 / 1)</span>
          <span className="tabular-nums">
            {hintCount === 1 ? '1 hint' : `${hintCount} hints`} · {stats.relatedLogicSolved || 0} solved
          </span>
        </div>
      </div>

      <div
        className="w-full max-w-[400px] mx-auto aspect-square rounded-[14px] p-2 border grid gap-1"
        style={{
          backgroundColor: colors.surfaceElevated || colors.surface,
          borderColor: colors.border,
          gridTemplateColumns: `repeat(${n}, minmax(0, 1fr))`,
        }}
      >
        {board.map((val, idx) => {
          const isGiven = puzzle.givens[idx] !== -1;
          const isSelected = selectedCell === idx;
          const isConflict = conflicts.has(idx);
          const isHintMistake = hintMistakeCells.has(idx);
          return (
            <button
              key={idx}
              type="button"
              disabled={isGiven || isSolved}
              onClick={() => {
                setSelectedCell(idx);
                setStatusBanner(null);
                setIsHintMistakeBanner(false);
                setHintMistakeCells((prev) => {
                  if (!prev.has(idx)) return prev;
                  const copy = new Set(prev);
                  copy.delete(idx);
                  return copy;
                });
                const next = [...board];
                next[idx] = val === -1 ? 0 : val === 0 ? 1 : -1;
                setBoard(next);
                if (isTakuzuSolved(next, puzzle)) {
                  setIsSolved(true);
                  setHintMistakeCells(new Set());
                  clearSlot(puzzle.size);
                  if (settings.audioEnabled) playSubtleChime(780, 200);
                  onUpdateStats(
                    (prev) => ({ ...prev, relatedLogicSolved: (prev.relatedLogicSolved || 0) + 1 }),
                    Math.max(5, elapsedSeconds)
                  );
                } else {
                  persistSlot(puzzle, next, elapsedSeconds, hintCount);
                }
              }}
              aria-label={`Cell ${idx + 1}: ${val === -1 ? 'empty' : val}${isConflict ? ', conflict' : ''}`}
              className="aspect-square rounded-[8px] border flex items-center justify-center text-sm sm:text-base transition"
              style={{
                backgroundColor: isSolved
                  ? 'rgba(13, 148, 136, 0.12)'
                  : isHintMistake || isConflict
                    ? 'rgba(220, 38, 38, 0.15)'
                    : isSelected
                      ? 'rgba(13, 148, 136, 0.16)'
                      : 'transparent',
                borderColor: isSelected
                  ? colors.teal
                  : isHintMistake || isConflict
                    ? colors.red
                    : isGiven
                      ? colors.inkBold
                      : colors.border,
                borderWidth: isSelected ? '1.6px' : '0.8px',
                fontWeight: isGiven ? 800 : 500,
                color: isHintMistake || isConflict ? colors.red : val === 0 ? colors.tealDark : colors.amber,
              }}
            >
              {val !== -1 ? val : ''}
            </button>
          );
        })}
      </div>

      <RelatedStatusBanner
        message={isSolved ? 'Binary grid balanced!' : statusBanner}
        isError={!isSolved && isHintMistakeBanner}
      />

      <div className="flex items-center justify-center gap-2">
        <button
          type="button"
          disabled={isSolved}
          onClick={() => {
            // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled puzzle.solution[idx] instead of reporting mistakes and hint clicks.
            const res = inspectTakuzuHint(board, puzzle);
            const nextHints = res.countAsHintClick ? hintCount + 1 : hintCount;
            if (res.countAsHintClick) setHintCount(nextHints);
            if (res.focusIndex !== null) setSelectedCell(res.focusIndex);
            setHintMistakeCells(res.mistakeIndices);
            setIsHintMistakeBanner(res.isMistake);
            setStatusBanner(res.message);
            if (res.countAsHintClick) persistSlot(puzzle, board, elapsedSeconds, nextHints);
          }}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Lightbulb className="w-4 h-4" style={{ color: colors.teal }} /> {hintCount > 0 ? `Hint · ${hintCount}` : 'Hint'}
        </button>
        <button
          type="button"
          onClick={() => startNew(n)}
          className="min-h-[44px] px-3 rounded-[10px] text-[13px] font-semibold inline-flex items-center gap-1.5"
          style={{ backgroundColor: 'rgba(13, 148, 136, 0.14)', color: colors.tealDark }}
        >
          <RefreshCw className="w-3.5 h-3.5" /> New Grid
        </button>
      </div>

      {/* [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline toggle card is wanted. */}
    </div>
  );
};

// =========================================================================
// 3. Calcudoku / KenKen (4x4 & 5x5)
// =========================================================================

function buildCalcudokuSession(
  puzzle: CalcudokuPuzzle,
  board: number[],
  elapsedSeconds: number,
  hintCount: number
): CalcudokuSavedSession {
  return {
    size: puzzle.size,
    solution: [...puzzle.solution],
    cages: puzzle.cages.map((c) => ({
      id: c.id,
      cells: [...c.cells],
      op: c.op,
      target: c.target,
    })),
    board: [...board],
    elapsedSeconds,
    hintCount,
    updatedAtMillis: Date.now(),
  };
}

function initCalcudokuState() {
  const store = loadLogicGamesSavedStore();
  const { lastSize, slots } = store.calcudoku;
  const saved = slots[String(lastSize)];
  if (saved) {
    return {
      gridSize: String(lastSize) as '4' | '5',
      puzzle: reconstructCalcudokuPuzzle(saved),
      board: [...saved.board],
      elapsedSeconds: saved.elapsedSeconds,
      hintCount: saved.hintCount,
      resumed: calcudokuSessionHasProgress(saved),
    };
  }
  const fresh = generateCalcudokuPuzzle(lastSize);
  const freshBoard = new Array<number>(fresh.size * fresh.size).fill(0);
  updateLogicGamesSavedStore((cur) => ({
    ...cur,
    calcudoku: {
      ...cur.calcudoku,
      lastSize,
      slots: {
        ...cur.calcudoku.slots,
        [String(lastSize)]: buildCalcudokuSession(fresh, freshBoard, 0, 0),
      },
    },
  }));
  return {
    gridSize: String(lastSize) as '4' | '5',
    puzzle: fresh,
    board: freshBoard,
    elapsedSeconds: 0,
    hintCount: 0,
    resumed: false,
  };
}

export const IosCalcudokuGameView: React.FC<RelatedGameProps> = ({
  stats,
  settings,
  guidedMode = false,
  onUpdateStats,
}) => {
  const { colors } = useTheme();
  const [initialState] = useState(() => initCalcudokuState());

  const [gridSize, setGridSize] = useState<'4' | '5'>(initialState.gridSize);
  const [puzzle, setPuzzle] = useState<CalcudokuPuzzle>(initialState.puzzle);
  const [board, setBoard] = useState<number[]>(initialState.board);
  const [undoStack, setUndoStack] = useState<number[][]>([]);
  const [selectedCell, setSelectedCell] = useState<number | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(initialState.elapsedSeconds);
  const [isSolved, setIsSolved] = useState<boolean>(false);
  const [hintCount, setHintCount] = useState<number>(initialState.hintCount);
  const [hintMistakeCells, setHintMistakeCells] = useState<Set<number>>(() => new Set());
  const [statusBanner, setStatusBanner] = useState<string | null>(
    initialState.resumed ? 'Resumed your saved Calcudoku grid.' : null
  );
  const [isHintMistakeBanner, setIsHintMistakeBanner] = useState<boolean>(false);

  const liveRef = useRef({ puzzle, board, elapsedSeconds, hintCount, isSolved });
  liveRef.current = { puzzle, board, elapsedSeconds, hintCount, isSolved };

  const persistSlot = useCallback(
    (targetPuzzle: CalcudokuPuzzle, targetBoard: number[], targetElapsed: number, targetHints: number) => {
      const session = buildCalcudokuSession(targetPuzzle, targetBoard, targetElapsed, targetHints);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        calcudoku: {
          ...cur.calcudoku,
          lastSize: targetPuzzle.size,
          slots: {
            ...cur.calcudoku.slots,
            [String(targetPuzzle.size)]: session,
          },
        },
      }));
    },
    []
  );

  const clearSlot = useCallback((sizeNum: 4 | 5) => {
    updateLogicGamesSavedStore((cur) => {
      const nextSlots = { ...cur.calcudoku.slots };
      delete nextSlots[String(sizeNum)];
      return { ...cur, calcudoku: { ...cur.calcudoku, slots: nextSlots } };
    });
  }, []);

  const flushElapsed = useCallback(() => {
    const snap = liveRef.current;
    if (snap.isSolved) return;
    persistSlot(snap.puzzle, snap.board, snap.elapsedSeconds, snap.hintCount);
  }, [persistSlot]);

  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') flushElapsed();
    };
    const onPageHide = () => flushElapsed();
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', onPageHide);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', onPageHide);
      flushElapsed();
    };
  }, [flushElapsed]);

  useEffect(() => {
    if (isSolved) return;
    const t = window.setInterval(() => setElapsedSeconds((s) => s + 1), 1000);
    return () => window.clearInterval(t);
  }, [isSolved, puzzle]);

  const startNew = (sizeNum: 4 | 5) => {
    const next = generateCalcudokuPuzzle(sizeNum);
    const nextBoard = new Array<number>(next.size * next.size).fill(0);
    setGridSize(String(sizeNum) as '4' | '5');
    setPuzzle(next);
    setBoard(nextBoard);
    setUndoStack([]);
    setSelectedCell(null);
    setElapsedSeconds(0);
    setIsSolved(false);
    setHintCount(0);
    setHintMistakeCells(new Set());
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    persistSlot(next, nextBoard, 0, 0);
  };

  const switchSize = (sizeNum: 4 | 5) => {
    flushElapsed();
    const store = loadLogicGamesSavedStore();
    const saved = store.calcudoku.slots[String(sizeNum)];
    if (saved) {
      setGridSize(String(sizeNum) as '4' | '5');
      setPuzzle(reconstructCalcudokuPuzzle(saved));
      setBoard([...saved.board]);
      setUndoStack([]);
      setSelectedCell(null);
      setElapsedSeconds(saved.elapsedSeconds);
      setIsSolved(false);
      setHintCount(saved.hintCount);
      setHintMistakeCells(new Set());
      setIsHintMistakeBanner(false);
      setStatusBanner(calcudokuSessionHasProgress(saved) ? 'Resumed your saved Calcudoku grid.' : null);
      updateLogicGamesSavedStore((cur) => ({
        ...cur,
        calcudoku: { ...cur.calcudoku, lastSize: sizeNum },
      }));
    } else {
      startNew(sizeNum);
    }
  };

  // [DEPRECATED 2026-12-17] Reason: Conflict highlighting moved to Guided Mode in BrainLabIosPreferencesSheet. Restore if: per-game toggle card is re-enabled.
  const conflicts = useMemo(
    () => (guidedMode ? findCalcudokuConflicts(board, puzzle) : new Set<number>()),
    [board, puzzle, guidedMode]
  );

  const placeDigit = (val: number) => {
    if (isSolved || selectedCell === null) return;
    setUndoStack((prev) => [...prev.slice(-29), [...board]]);
    const next = [...board];
    next[selectedCell] = val;
    setBoard(next);
    setStatusBanner(null);
    setIsHintMistakeBanner(false);
    setHintMistakeCells((prev) => {
      if (!prev.has(selectedCell)) return prev;
      const copy = new Set(prev);
      copy.delete(selectedCell);
      return copy;
    });
    if (isCalcudokuSolved(next, puzzle)) {
      setIsSolved(true);
      setHintMistakeCells(new Set());
      clearSlot(puzzle.size);
      if (settings.audioEnabled) playSubtleChime(780, 200);
      onUpdateStats(
        (prev) => ({ ...prev, relatedLogicSolved: (prev.relatedLogicSolved || 0) + 1 }),
        Math.max(5, elapsedSeconds)
      );
    } else {
      persistSlot(puzzle, next, elapsedSeconds, hintCount);
    }
  };

  const n = puzzle.size;

  return (
    <div className="max-w-[560px] mx-auto space-y-2.5">
      <div className="space-y-1.5">
        <IosSegmentedControl
          ariaLabel="Calcudoku size"
          options={[
            { id: '4', label: '4×4 Quick' },
            { id: '5', label: '5×5 Classic' },
          ]}
          value={gridSize}
          onChange={(v) => switchSize(v === '5' ? 5 : 4)}
        />
        <div className="flex items-center justify-between px-1 text-xs font-medium" style={{ color: colors.inkMuted }}>
          <span>Calcudoku</span>
          <span className="tabular-nums">
            {hintCount === 1 ? '1 hint' : `${hintCount} hints`} · {stats.relatedLogicSolved || 0} solved
          </span>
        </div>
      </div>

      <div
        className="w-full max-w-[400px] mx-auto aspect-square rounded-[14px] overflow-hidden grid"
        style={{
          backgroundColor: colors.surfaceElevated || colors.surface,
          border: `1.5px solid ${colors.inkBold}`,
          gridTemplateColumns: `repeat(${n}, minmax(0, 1fr))`,
          gridTemplateRows: `repeat(${n}, minmax(0, 1fr))`,
        }}
      >
        {board.map((val, idx) => {
          const r = Math.floor(idx / n);
          const c = idx % n;
          const cgIdx = puzzle.cageIndexByCell[idx];
          const cage = puzzle.cages[cgIdx];
          const isHead = cage.cells[0] === idx;
          const diffRight = c < n - 1 && puzzle.cageIndexByCell[r * n + c + 1] !== cgIdx;
          const diffBottom = r < n - 1 && puzzle.cageIndexByCell[(r + 1) * n + c] !== cgIdx;
          const isSelected = selectedCell === idx;
          const isConflict = conflicts.has(idx);
          const isHintMistake = hintMistakeCells.has(idx);

          return (
            <button
              key={idx}
              type="button"
              disabled={isSolved}
              onClick={() => setSelectedCell(idx)}
              aria-label={`Row ${r + 1} Column ${c + 1}${isHead ? ` cage ${cage.label}` : ''}${val > 0 ? ` value ${val}` : ''}${isConflict ? ', conflict' : ''}`}
              className="relative flex items-center justify-center transition"
              style={{
                backgroundColor: isSolved
                  ? 'rgba(13, 148, 136, 0.12)'
                  : isHintMistake || isConflict
                    ? 'rgba(220, 38, 38, 0.15)'
                    : isSelected
                      ? 'rgba(13, 148, 136, 0.18)'
                      : 'transparent',
                borderRight:
                  c < n - 1
                    ? `${diffRight ? 1.8 : 0.6}px solid ${diffRight ? colors.inkBold : colors.border}`
                    : 'none',
                borderBottom:
                  r < n - 1
                    ? `${diffBottom ? 1.8 : 0.6}px solid ${diffBottom ? colors.inkBold : colors.border}`
                    : 'none',
              }}
            >
              {isHead && (
                <span
                  className="pointer-events-none absolute top-1 left-1 text-[10px] font-bold leading-none"
                  style={{ color: colors.tealDark }}
                >
                  {cage.label}
                </span>
              )}
              {val !== 0 && (
                <span
                  className="text-lg font-semibold"
                  style={{ color: isHintMistake || isConflict ? colors.red : colors.inkBold }}
                >
                  {val}
                </span>
              )}
            </button>
          );
        })}
      </div>

      <RelatedStatusBanner
        message={isSolved ? 'Calcudoku solved!' : statusBanner}
        isError={!isSolved && isHintMistakeBanner}
      />

      <div className="flex flex-wrap items-center justify-center gap-1.5">
        <button
          type="button"
          disabled={undoStack.length === 0 || isSolved}
          onClick={() => {
            const prev = undoStack[undoStack.length - 1];
            setUndoStack((s) => s.slice(0, -1));
            setBoard(prev);
            setHintMistakeCells(new Set());
            setStatusBanner(null);
            setIsHintMistakeBanner(false);
            persistSlot(puzzle, prev, elapsedSeconds, hintCount);
          }}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Undo2 className="w-4 h-4" style={{ color: colors.teal }} /> Undo
        </button>
        <button
          type="button"
          disabled={isSolved || selectedCell === null}
          onClick={() => placeDigit(0)}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Delete className="w-4 h-4" style={{ color: colors.teal }} /> Erase
        </button>
        <button
          type="button"
          disabled={isSolved}
          onClick={() => {
            // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled puzzle.solution[idx] instead of pointing out mistakes and tracking count.
            const res = inspectCalcudokuHint(board, puzzle, selectedCell);
            const nextHints = res.countAsHintClick ? hintCount + 1 : hintCount;
            if (res.countAsHintClick) setHintCount(nextHints);
            if (res.focusIndex !== null) setSelectedCell(res.focusIndex);
            setHintMistakeCells(res.mistakeIndices);
            setIsHintMistakeBanner(res.isMistake);
            setStatusBanner(res.message);
            if (res.countAsHintClick) persistSlot(puzzle, board, elapsedSeconds, nextHints);
          }}
          className="min-h-[44px] px-2.5 rounded-[10px] text-[13px] font-medium inline-flex items-center gap-1.5 disabled:opacity-35"
          style={{ color: colors.inkBold }}
        >
          <Lightbulb className="w-4 h-4" style={{ color: colors.teal }} /> {hintCount > 0 ? `Hint · ${hintCount}` : 'Hint'}
        </button>
        <button
          type="button"
          onClick={() => startNew(n)}
          className="min-h-[44px] px-3 rounded-[10px] text-[13px] font-semibold inline-flex items-center gap-1.5"
          style={{ backgroundColor: 'rgba(13, 148, 136, 0.14)', color: colors.tealDark }}
        >
          <RefreshCw className="w-3.5 h-3.5" /> New
        </button>
      </div>

      {!isSolved && (
        <div className="flex flex-wrap justify-center gap-1.5">
          {Array.from({ length: n }, (_, i) => i + 1).map((num) => (
            <button
              key={num}
              type="button"
              onClick={() => placeDigit(num)}
              className="min-w-[48px] min-h-[48px] rounded-[10px] border text-base font-semibold"
              style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
            >
              {num}
            </button>
          ))}
        </div>
      )}

      {/* [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline toggle card is wanted. */}
    </div>
  );
};

// Fixed-height status slot prevents Action Bar & Keypad from jumping when messages appear or clear
const RelatedStatusBanner: React.FC<{ message: string | null; isError: boolean }> = ({ message, isError }) => {
  const { colors } = useTheme();
  return (
    <div role="status" aria-live="polite" className="h-[46px] flex items-center">
      {message && (
        <div
          className="w-full rounded-[10px] px-3 py-1.5 flex items-center gap-2 text-xs font-medium"
          style={{
            backgroundColor: isError ? 'rgba(220, 38, 38, 0.08)' : 'rgba(13, 148, 136, 0.10)',
            color: colors.inkBold,
          }}
        >
          {isError ? (
            <AlertCircle className="w-4 h-4 shrink-0" style={{ color: colors.red }} />
          ) : (
            <CheckCircle2 className="w-4 h-4 shrink-0" style={{ color: colors.tealDark }} />
          )}
          <span className="line-clamp-2 leading-snug">{message}</span>
        </div>
      )}
    </div>
  );
};

/*
// [DEPRECATED 2026-12-17] Reason: Replaced per-game bottom Highlight Conflicts card with Guided Mode inside BrainLabIosPreferencesSheet. Restore if: per-game bottom toggle cards are ever requested again.
const RelatedConflictCard: React.FC<{ checked: boolean; onChange: (v: boolean) => void }> = ({
  checked,
  onChange,
}) => {
  const { colors } = useTheme();
  return (
    <IosInsetGroupCard>
      <div className="flex items-center justify-between gap-3 px-3.5 py-2.5">
        <span className="text-[13.5px] font-medium" style={{ color: colors.inkBold }}>
          Highlight Conflicts
        </span>
        <IosGreenSwitch checked={checked} onChange={onChange} ariaLabel="Highlight Conflicts" />
      </div>
    </IosInsetGroupCard>
  );
};
*/
