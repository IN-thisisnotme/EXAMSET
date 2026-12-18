package com.example.ui.screens.brainlab

import com.example.util.BrainLabCalmEngine
import com.example.util.CalcudokuPuzzle
import com.example.util.FutoshikiPuzzle
import com.example.util.InequalityOp
import com.example.util.RelatedLogicGamesEngine
import com.example.util.SudokuPuzzle
import com.example.util.TakuzuPuzzle

internal data class LogicPuzzleHintResult(
    val focusIndex: Int,
    val mistakeIndices: Set<Int>,
    val isMistake: Boolean,
    val countAsHintClick: Boolean,
    val message: String
)

internal object LogicPuzzleHintHelper {

    fun inspectSudoku(
        board: IntArray,
        puzzle: SudokuPuzzle,
        selectedCell: Int
    ): LogicPuzzleHintResult {
        val n = puzzle.size
        val mistakes = linkedSetOf<Int>()
        for (i in board.indices) {
            if (puzzle.givens[i] == 0 && board[i] != 0 && board[i] != puzzle.solution[i]) {
                mistakes.add(i)
            }
        }
        if (mistakes.isNotEmpty()) {
            val focus = if (selectedCell in mistakes) selectedCell else mistakes.first()
            val r = focus / n
            val c = focus % n
            val v = board[focus]
            val reason = sudokuMistakeReason(board, puzzle, r, c, v)
            val extra = if (mistakes.size > 1) " (${mistakes.size} mistakes)" else ""
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = mistakes,
                isMistake = true,
                countAsHintClick = true,
                message = "Mistake at R${r + 1} C${c + 1} ($v): $reason.$extra"
            )
        }

        val empties = board.indices.filter { board[it] == 0 }
        if (empties.isEmpty()) {
            return LogicPuzzleHintResult(
                focusIndex = selectedCell,
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "Board is already complete."
            )
        }
        if (empties.size <= 3) {
            val focus = if (selectedCell in empties) selectedCell else empties.first()
            val noun = if (empties.size == 1) "cell" else "cells"
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "All entries so far are right — ${empties.size} $noun left to finish."
            )
        }

        val candidatesByIdx = empties.associateWith { idx ->
            countSudokuCandidates(board, n, puzzle.boxRows, puzzle.boxCols, puzzle.isDiagonal, idx)
        }
        val minCand = candidatesByIdx.values.minOrNull() ?: n
        val focus = if (selectedCell in empties && (candidatesByIdx[selectedCell] ?: n) <= minCand + 1) {
            selectedCell
        } else {
            empties.minByOrNull { candidatesByIdx[it] ?: n } ?: empties.first()
        }
        val cand = (candidatesByIdx[focus] ?: 1).coerceAtLeast(1)
        val r = focus / n + 1
        val c = focus % n + 1
        val optWord = if (cand == 1) "1 valid digit" else "$cand candidates"
        return LogicPuzzleHintResult(
            focusIndex = focus,
            mistakeIndices = emptySet(),
            isMistake = false,
            countAsHintClick = true,
            message = "No mistakes yet — check R$r C$c ($optWord from row, col & box)."
        )
    }

    private fun sudokuMistakeReason(
        board: IntArray,
        puzzle: SudokuPuzzle,
        r: Int,
        c: Int,
        v: Int
    ): String {
        val n = puzzle.size
        val idx = r * n + c
        for (cc in 0 until n) {
            if (cc != c && board[r * n + cc] == v) return "duplicate $v in row ${r + 1}"
        }
        for (rr in 0 until n) {
            if (rr != r && board[rr * n + c] == v) return "duplicate $v in column ${c + 1}"
        }
        val br = (r / puzzle.boxRows) * puzzle.boxRows
        val bc = (c / puzzle.boxCols) * puzzle.boxCols
        for (dr in 0 until puzzle.boxRows) {
            for (dc in 0 until puzzle.boxCols) {
                val bIdx = (br + dr) * n + (bc + dc)
                if (bIdx != idx && board[bIdx] == v) return "duplicate $v in its box"
            }
        }
        if (puzzle.isDiagonal) {
            if (r == c && (0 until n).any { it != r && board[it * n + it] == v }) {
                return "duplicate $v on main diagonal"
            }
            if (r + c == n - 1 && (0 until n).any { it != r && board[it * n + (n - 1 - it)] == v }) {
                return "duplicate $v on diagonal"
            }
        }
        val cgIdx = puzzle.cageIndexByCell.getOrElse(idx) { -1 }
        if (cgIdx >= 0) {
            val cage = puzzle.cages[cgIdx]
            if (cage.cells.any { it != idx && board[it] == v }) return "duplicate $v in cage"
            val filled = cage.cells.map { board[it] }.filter { it > 0 }
            if (filled.sum() > cage.targetSum || (filled.size == cage.cells.size && filled.sum() != cage.targetSum)) {
                return "breaks cage sum ${cage.targetSum}"
            }
        }
        return "doesn't fit the unique solution"
    }

    private fun countSudokuCandidates(
        board: IntArray,
        n: Int,
        boxRows: Int,
        boxCols: Int,
        isDiagonal: Boolean,
        idx: Int
    ): Int {
        val r = idx / n
        val c = idx % n
        val br = (r / boxRows) * boxRows
        val bc = (c / boxCols) * boxCols
        var usedMask = 0
        for (k in 0 until n) {
            val rv = board[r * n + k]
            if (rv in 1..n) usedMask = usedMask or (1 shl rv)
            val cv = board[k * n + c]
            if (cv in 1..n) usedMask = usedMask or (1 shl cv)
        }
        for (dr in 0 until boxRows) {
            for (dc in 0 until boxCols) {
                val bv = board[(br + dr) * n + (bc + dc)]
                if (bv in 1..n) usedMask = usedMask or (1 shl bv)
            }
        }
        if (isDiagonal) {
            if (r == c) {
                for (k in 0 until n) {
                    val dv = board[k * n + k]
                    if (dv in 1..n) usedMask = usedMask or (1 shl dv)
                }
            }
            if (r + c == n - 1) {
                for (k in 0 until n) {
                    val dv = board[k * n + (n - 1 - k)]
                    if (dv in 1..n) usedMask = usedMask or (1 shl dv)
                }
            }
        }
        var count = 0
        for (d in 1..n) {
            if (((usedMask shr d) and 1) == 0) count++
        }
        return count
    }

    fun inspectZenGrid(
        board: IntArray,
        puzzle: BrainLabCalmEngine.ZenLogicPuzzle,
        selectedCell: Int
    ): LogicPuzzleHintResult {
        val n = puzzle.size
        val mistakes = linkedSetOf<Int>()
        for (i in board.indices) {
            if (puzzle.givens[i] == 0 && board[i] != 0 && board[i] != puzzle.solution[i]) {
                mistakes.add(i)
            }
        }
        if (mistakes.isNotEmpty()) {
            val focus = if (selectedCell in mistakes) selectedCell else mistakes.first()
            val r = focus / n
            val c = focus % n
            val v = board[focus]
            val reason = when {
                (0 until n).any { it != c && board[r * n + it] == v } -> "duplicate $v in row ${r + 1}"
                (0 until n).any { it != r && board[it * n + c] == v } -> "duplicate $v in column ${c + 1}"
                else -> "doesn't fit this region or unique grid"
            }
            val extra = if (mistakes.size > 1) " (${mistakes.size} mistakes)" else ""
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = mistakes,
                isMistake = true,
                countAsHintClick = true,
                message = "Mistake at R${r + 1} C${c + 1} ($v): $reason.$extra"
            )
        }
        val empties = board.indices.filter { board[it] == 0 }
        if (empties.isEmpty()) {
            return LogicPuzzleHintResult(selectedCell, emptySet(), false, false, "Grid is already complete.")
        }
        if (empties.size <= 3) {
            val focus = if (selectedCell in empties) selectedCell else empties.first()
            val noun = if (empties.size == 1) "cell" else "cells"
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "All entries so far are right — ${empties.size} $noun left to finish."
            )
        }
        val cands = empties.associateWith {
            countSudokuCandidates(board, n, puzzle.boxRows, puzzle.boxCols, isDiagonal = false, idx = it)
        }
        val focus = empties.minByOrNull { cands[it] ?: n } ?: empties.first()
        val count = (cands[focus] ?: 1).coerceAtLeast(1)
        return LogicPuzzleHintResult(
            focusIndex = focus,
            mistakeIndices = emptySet(),
            isMistake = false,
            countAsHintClick = true,
            message = "No mistakes yet — check R${focus / n + 1} C${focus % n + 1} ($count options left)."
        )
    }

    fun inspectFutoshiki(
        board: IntArray,
        puzzle: FutoshikiPuzzle,
        selectedCell: Int
    ): LogicPuzzleHintResult {
        val n = puzzle.size
        val mistakes = linkedSetOf<Int>()
        for (i in board.indices) {
            if (puzzle.givens[i] == 0 && board[i] != 0 && board[i] != puzzle.solution[i]) {
                mistakes.add(i)
            }
        }
        if (mistakes.isNotEmpty()) {
            val focus = if (selectedCell in mistakes) selectedCell else mistakes.first()
            val r = focus / n
            val c = focus % n
            val v = board[focus]
            val conflicts = RelatedLogicGamesEngine.findFutoshikiConflicts(board, puzzle)
            val reason = when {
                (0 until n).any { it != c && board[r * n + it] == v } -> "duplicate $v in row ${r + 1}"
                (0 until n).any { it != r && board[it * n + c] == v } -> "duplicate $v in column ${c + 1}"
                focus in conflicts -> "breaks an inequality sign"
                else -> "doesn't fit the inequality chain"
            }
            val extra = if (mistakes.size > 1) " (${mistakes.size} mistakes)" else ""
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = mistakes,
                isMistake = true,
                countAsHintClick = true,
                message = "Mistake at R${r + 1} C${c + 1} ($v): $reason.$extra"
            )
        }
        val empties = board.indices.filter { board[it] == 0 }
        if (empties.isEmpty()) {
            return LogicPuzzleHintResult(selectedCell, emptySet(), false, false, "Puzzle is complete.")
        }
        if (empties.size <= 3) {
            val focus = if (selectedCell in empties) selectedCell else empties.first()
            val noun = if (empties.size == 1) "cell" else "cells"
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "All entries so far are right — ${empties.size} $noun left to finish."
            )
        }
        val cands = empties.associateWith { idx -> countFutoshikiCandidates(board, puzzle, idx) }
        val minCand = cands.values.minOrNull() ?: n
        val focus = if (selectedCell in empties && (cands[selectedCell] ?: n) <= minCand + 1) {
            selectedCell
        } else {
            empties.minByOrNull { cands[it] ?: n } ?: empties.first()
        }
        val count = (cands[focus] ?: 1).coerceAtLeast(1)
        return LogicPuzzleHintResult(
            focusIndex = focus,
            mistakeIndices = emptySet(),
            isMistake = false,
            countAsHintClick = true,
            message = "No mistakes yet — check R${focus / n + 1} C${focus % n + 1} ($count options with < / > rules)."
        )
    }

    private fun countFutoshikiCandidates(board: IntArray, puzzle: FutoshikiPuzzle, idx: Int): Int {
        val n = puzzle.size
        val r = idx / n
        val c = idx % n
        var count = 0
        for (d in 1..n) {
            if ((0 until n).any { it != c && board[r * n + it] == d }) continue
            if ((0 until n).any { it != r && board[it * n + c] == d }) continue
            var ok = true
            if (c > 0 && board[r * n + c - 1] != 0) {
                val lv = board[r * n + c - 1]
                when (puzzle.hOps[r * (n - 1) + c - 1]) {
                    InequalityOp.LESS -> if (lv >= d) ok = false
                    InequalityOp.GREATER -> if (lv <= d) ok = false
                    InequalityOp.NONE -> Unit
                }
            }
            if (ok && c < n - 1 && board[r * n + c + 1] != 0) {
                val rv = board[r * n + c + 1]
                when (puzzle.hOps[r * (n - 1) + c]) {
                    InequalityOp.LESS -> if (d >= rv) ok = false
                    InequalityOp.GREATER -> if (d <= rv) ok = false
                    InequalityOp.NONE -> Unit
                }
            }
            if (ok && r > 0 && board[(r - 1) * n + c] != 0) {
                val tv = board[(r - 1) * n + c]
                when (puzzle.vOps[(r - 1) * n + c]) {
                    InequalityOp.LESS -> if (tv >= d) ok = false
                    InequalityOp.GREATER -> if (tv <= d) ok = false
                    InequalityOp.NONE -> Unit
                }
            }
            if (ok && r < n - 1 && board[(r + 1) * n + c] != 0) {
                val bv = board[(r + 1) * n + c]
                when (puzzle.vOps[r * n + c]) {
                    InequalityOp.LESS -> if (d >= bv) ok = false
                    InequalityOp.GREATER -> if (d <= bv) ok = false
                    InequalityOp.NONE -> Unit
                }
            }
            if (ok) count++
        }
        return count
    }

    fun inspectTakuzu(
        board: IntArray,
        puzzle: TakuzuPuzzle
    ): LogicPuzzleHintResult {
        val n = puzzle.size
        val mistakes = linkedSetOf<Int>()
        for (i in board.indices) {
            if (puzzle.givens[i] == -1 && board[i] != -1 && board[i] != puzzle.solution[i]) {
                mistakes.add(i)
            }
        }
        if (mistakes.isNotEmpty()) {
            val focus = mistakes.first()
            val r = focus / n
            val c = focus % n
            val v = board[focus]
            val conflicts = RelatedLogicGamesEngine.findTakuzuConflicts(board, n)
            val reason = if (focus in conflicts) {
                "breaks 3-in-a-row, equal ${n / 2} count, or unique line"
            } else {
                "doesn't fit the unique binary grid"
            }
            val extra = if (mistakes.size > 1) " (${mistakes.size} mistakes)" else ""
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = mistakes,
                isMistake = true,
                countAsHintClick = true,
                message = "Mistake at R${r + 1} C${c + 1} ($v): $reason.$extra"
            )
        }
        val empties = board.indices.filter { board[it] == -1 }
        if (empties.isEmpty()) {
            return LogicPuzzleHintResult(-1, emptySet(), false, false, "Grid is complete.")
        }
        if (empties.size <= 3) {
            val noun = if (empties.size == 1) "cell" else "cells"
            return LogicPuzzleHintResult(
                focusIndex = empties.first(),
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "All entries so far are right — ${empties.size} $noun left to finish."
            )
        }
        val focus = empties.maxByOrNull { idx ->
            val r = idx / n
            val c = idx % n
            val rowFilled = (0 until n).count { board[r * n + it] != -1 }
            val colFilled = (0 until n).count { board[it * n + c] != -1 }
            maxOf(rowFilled, colFilled)
        } ?: empties.first()
        return LogicPuzzleHintResult(
            focusIndex = focus,
            mistakeIndices = emptySet(),
            isMistake = false,
            countAsHintClick = true,
            message = "No mistakes yet — inspect R${focus / n + 1} C${focus % n + 1} (check pairs & ${n / 2}-per-line balance)."
        )
    }

    fun inspectCalcudoku(
        board: IntArray,
        puzzle: CalcudokuPuzzle,
        selectedCell: Int
    ): LogicPuzzleHintResult {
        val n = puzzle.size
        val mistakes = linkedSetOf<Int>()
        for (i in board.indices) {
            if (board[i] != 0 && board[i] != puzzle.solution[i]) {
                mistakes.add(i)
            }
        }
        if (mistakes.isNotEmpty()) {
            val focus = if (selectedCell in mistakes) selectedCell else mistakes.first()
            val r = focus / n
            val c = focus % n
            val v = board[focus]
            val cage = puzzle.cages[puzzle.cageIndexByCell[focus]]
            val reason = when {
                (0 until n).any { it != c && board[r * n + it] == v } -> "duplicate $v in row ${r + 1}"
                (0 until n).any { it != r && board[it * n + c] == v } -> "duplicate $v in column ${c + 1}"
                cage.cells.all { board[it] != 0 } -> "breaks cage ${cage.label}"
                else -> "breaks cage ${cage.label} or later row/col"
            }
            val extra = if (mistakes.size > 1) " (${mistakes.size} mistakes)" else ""
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = mistakes,
                isMistake = true,
                countAsHintClick = true,
                message = "Mistake at R${r + 1} C${c + 1} ($v): $reason.$extra"
            )
        }
        val empties = board.indices.filter { board[it] == 0 }
        if (empties.isEmpty()) {
            return LogicPuzzleHintResult(selectedCell, emptySet(), false, false, "Puzzle is complete.")
        }
        if (empties.size <= 3) {
            val focus = if (selectedCell in empties) selectedCell else empties.first()
            val noun = if (empties.size == 1) "cell" else "cells"
            return LogicPuzzleHintResult(
                focusIndex = focus,
                mistakeIndices = emptySet(),
                isMistake = false,
                countAsHintClick = false,
                message = "All entries so far are right — ${empties.size} $noun left to finish."
            )
        }
        val focus = empties.minByOrNull { idx ->
            val r = idx / n
            val c = idx % n
            val rowLeft = (0 until n).count { board[r * n + it] == 0 }
            val colLeft = (0 until n).count { board[it * n + c] == 0 }
            val cage = puzzle.cages[puzzle.cageIndexByCell[idx]]
            val cageLeft = cage.cells.count { board[it] == 0 }
            minOf(cageLeft, minOf(rowLeft, colLeft))
        } ?: empties.first()
        val cage = puzzle.cages[puzzle.cageIndexByCell[focus]]
        return LogicPuzzleHintResult(
            focusIndex = focus,
            mistakeIndices = emptySet(),
            isMistake = false,
            countAsHintClick = true,
            message = "No mistakes yet — check R${focus / n + 1} C${focus % n + 1} (cage ${cage.label})."
        )
    }
}
