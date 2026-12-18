package com.example.util

import kotlin.random.Random

// =========================================================================
// 1. Futoshiki (Inequality Latin Square: 4x4 & 5x5)
// =========================================================================

enum class InequalityOp {
    NONE,
    LESS,    // left < right  or  top < bottom
    GREATER  // left > right  or  top > bottom
}

data class FutoshikiPuzzle(
    val size: Int,
    val givens: IntArray,
    val solution: IntArray,
    val hOps: List<InequalityOp>, // size * (size - 1): between (r, c) and (r, c + 1)
    val vOps: List<InequalityOp>  // (size - 1) * size: between (r, c) and (r + 1, c)
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FutoshikiPuzzle) return false
        return size == other.size &&
            givens.contentEquals(other.givens) &&
            solution.contentEquals(other.solution) &&
            hOps == other.hOps &&
            vOps == other.vOps
    }

    override fun hashCode(): Int {
        var result = size
        result = 31 * result + givens.contentHashCode()
        result = 31 * result + solution.contentHashCode()
        result = 31 * result + hOps.hashCode()
        result = 31 * result + vOps.hashCode()
        return result
    }
}

// =========================================================================
// 2. Takuzu / Binairo (Binary Logic Grid: 6x6 & 8x8)
// =========================================================================

data class TakuzuPuzzle(
    val size: Int,     // 6 or 8
    val givens: IntArray, // -1 = blank, 0 or 1 = fixed clue
    val solution: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TakuzuPuzzle) return false
        return size == other.size &&
            givens.contentEquals(other.givens) &&
            solution.contentEquals(other.solution)
    }

    override fun hashCode(): Int {
        var result = size
        result = 31 * result + givens.contentHashCode()
        result = 31 * result + solution.contentHashCode()
        return result
    }
}

// =========================================================================
// 3. Calcudoku / KenKen (Caged Arithmetic Latin Square: 4x4 & 5x5)
// =========================================================================

enum class CalcOp(val symbol: String) {
    SINGLE(""),
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷")
}

data class CalcudokuCage(
    val id: Int,
    val cells: IntArray,
    val op: CalcOp,
    val target: Int
) {
    val label: String get() = if (op == CalcOp.SINGLE) target.toString() else "$target${op.symbol}"

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CalcudokuCage) return false
        return id == other.id && op == other.op && target == other.target && cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + cells.contentHashCode()
        result = 31 * result + op.hashCode()
        result = 31 * result + target
        return result
    }
}

data class CalcudokuPuzzle(
    val size: Int,
    val solution: IntArray,
    val cages: List<CalcudokuCage>
) {
    val cageIndexByCell: IntArray by lazy {
        IntArray(size * size) { -1 }.also { map ->
            cages.forEachIndexed { idx, cage ->
                for (cell in cage.cells) {
                    if (cell in map.indices) map[cell] = idx
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CalcudokuPuzzle) return false
        return size == other.size && solution.contentEquals(other.solution) && cages == other.cages
    }

    override fun hashCode(): Int {
        var result = size
        result = 31 * result + solution.contentHashCode()
        result = 31 * result + cages.hashCode()
        return result
    }
}

object RelatedLogicGamesEngine {

    private fun generateLatinSquare(size: Int, random: Random): IntArray {
        val base = IntArray(size * size) { idx ->
            val r = idx / size
            val c = idx % size
            ((r + c) % size) + 1
        }
        val rows = (0 until size).shuffled(random)
        val cols = (0 until size).shuffled(random)
        val syms = (1..size).shuffled(random)
        return IntArray(size * size) { idx ->
            val r = idx / size
            val c = idx % size
            syms[base[rows[r] * size + cols[c]] - 1]
        }
    }

    // ---------------------------------------------------------------------
    // Futoshiki Generator & Validator
    // ---------------------------------------------------------------------

    fun generateFutoshikiPuzzle(size: Int = 4, random: Random = Random.Default): FutoshikiPuzzle {
        val n = if (size == 5) 5 else 4
        val solution = generateLatinSquare(n, random)

        val hOps = MutableList(n * (n - 1)) { InequalityOp.NONE }
        val vOps = MutableList((n - 1) * n) { InequalityOp.NONE }

        val hIndices = hOps.indices.shuffled(random)
        val targetH = if (n == 4) 4 else 6
        for (i in 0 until minOf(targetH, hIndices.size)) {
            val edge = hIndices[i]
            val r = edge / (n - 1)
            val c = edge % (n - 1)
            val left = solution[r * n + c]
            val right = solution[r * n + c + 1]
            hOps[edge] = if (left < right) InequalityOp.LESS else InequalityOp.GREATER
        }

        val vIndices = vOps.indices.shuffled(random)
        val targetV = if (n == 4) 4 else 6
        for (i in 0 until minOf(targetV, vIndices.size)) {
            val edge = vIndices[i]
            val r = edge / n
            val c = edge % n
            val top = solution[r * n + c]
            val bottom = solution[(r + 1) * n + c]
            vOps[edge] = if (top < bottom) InequalityOp.LESS else InequalityOp.GREATER
        }

        val givens = solution.copyOf()
        val targetRemaining = if (n == 4) 3 else 5
        var remaining = n * n
        for (idx in (0 until n * n).shuffled(random)) {
            if (remaining <= targetRemaining) break
            val backup = givens[idx]
            givens[idx] = 0
            if (countFutoshikiSolutions(givens, n, hOps, vOps, limit = 2) == 1) {
                remaining--
            } else {
                givens[idx] = backup
            }
        }

        return FutoshikiPuzzle(
            size = n,
            givens = givens,
            solution = solution,
            hOps = hOps,
            vOps = vOps
        )
    }

    fun countFutoshikiSolutions(
        grid: IntArray,
        size: Int,
        hOps: List<InequalityOp>,
        vOps: List<InequalityOp>,
        limit: Int = 2
    ): Int {
        val work = grid.copyOf()
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        for (idx in work.indices) {
            val v = work[idx]
            if (v in 1..size) {
                val bit = 1 shl v
                val r = idx / size
                val c = idx % size
                if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0) return 0
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
            }
        }
        var solutions = 0

        fun isEdgeConsistent(r: Int, c: Int, v: Int): Boolean {
            if (c > 0) {
                val left = work[r * size + (c - 1)]
                val op = hOps[r * (size - 1) + (c - 1)]
                if (left != 0 && ((op == InequalityOp.LESS && left >= v) || (op == InequalityOp.GREATER && left <= v))) {
                    return false
                }
            }
            if (c + 1 < size) {
                val right = work[r * size + (c + 1)]
                val op = hOps[r * (size - 1) + c]
                if (right != 0 && ((op == InequalityOp.LESS && v >= right) || (op == InequalityOp.GREATER && v <= right))) {
                    return false
                }
            }
            if (r > 0) {
                val top = work[(r - 1) * size + c]
                val op = vOps[(r - 1) * size + c]
                if (top != 0 && ((op == InequalityOp.LESS && top >= v) || (op == InequalityOp.GREATER && top <= v))) {
                    return false
                }
            }
            if (r + 1 < size) {
                val bottom = work[(r + 1) * size + c]
                val op = vOps[r * size + c]
                if (bottom != 0 && ((op == InequalityOp.LESS && v >= bottom) || (op == InequalityOp.GREATER && v <= bottom))) {
                    return false
                }
            }
            return true
        }

        fun solve() {
            if (solutions >= limit) return
            var bestIdx = -1
            var bestCands = emptyList<Int>()
            var bestCount = Int.MAX_VALUE

            for (idx in work.indices) {
                if (work[idx] != 0) continue
                val r = idx / size
                val c = idx % size
                val used = rowMask[r] or colMask[c]
                val cands = (1..size).filter { ((used shr it) and 1) == 0 && isEdgeConsistent(r, c, it) }
                if (cands.isEmpty()) return
                if (cands.size < bestCount) {
                    bestCount = cands.size
                    bestIdx = idx
                    bestCands = cands
                    if (bestCount == 1) break
                }
            }
            if (bestIdx == -1) {
                solutions++
                return
            }
            val r = bestIdx / size
            val c = bestIdx % size
            for (v in bestCands) {
                val bit = 1 shl v
                work[bestIdx] = v
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                solve()
                work[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                if (solutions >= limit) return
            }
        }

        solve()
        return solutions
    }

    fun findFutoshikiConflicts(board: IntArray, puzzle: FutoshikiPuzzle): Set<Int> {
        val n = puzzle.size
        if (board.size != n * n) return emptySet()
        val conflicts = mutableSetOf<Int>()

        for (r in 0 until n) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (c in 0 until n) {
                val idx = r * n + c
                val v = board[idx]
                if (v in 1..n) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { conflicts.addAll(it) }
        }
        for (c in 0 until n) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (r in 0 until n) {
                val idx = r * n + c
                val v = board[idx]
                if (v in 1..n) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { conflicts.addAll(it) }
        }
        for (r in 0 until n) {
            for (c in 0 until n - 1) {
                val op = puzzle.hOps[r * (n - 1) + c]
                val aIdx = r * n + c
                val bIdx = r * n + c + 1
                val a = board[aIdx]
                val b = board[bIdx]
                if (a in 1..n && b in 1..n) {
                    if ((op == InequalityOp.LESS && a >= b) || (op == InequalityOp.GREATER && a <= b)) {
                        conflicts.add(aIdx)
                        conflicts.add(bIdx)
                    }
                }
            }
        }
        for (r in 0 until n - 1) {
            for (c in 0 until n) {
                val op = puzzle.vOps[r * n + c]
                val aIdx = r * n + c
                val bIdx = (r + 1) * n + c
                val a = board[aIdx]
                val b = board[bIdx]
                if (a in 1..n && b in 1..n) {
                    if ((op == InequalityOp.LESS && a >= b) || (op == InequalityOp.GREATER && a <= b)) {
                        conflicts.add(aIdx)
                        conflicts.add(bIdx)
                    }
                }
            }
        }
        return conflicts
    }

    fun isFutoshikiSolved(board: IntArray, puzzle: FutoshikiPuzzle): Boolean {
        val n = puzzle.size
        if (board.size != n * n || board.any { it !in 1..n }) return false
        return findFutoshikiConflicts(board, puzzle).isEmpty()
    }

    // ---------------------------------------------------------------------
    // Takuzu / Binairo Generator & Validator
    // ---------------------------------------------------------------------

    fun generateTakuzuPuzzle(size: Int = 6, random: Random = Random.Default): TakuzuPuzzle {
        val n = if (size == 8) 8 else 6
        val solution = generateSolvedTakuzu(n, random)
        val givens = solution.copyOf()
        val targetGivens = if (n == 6) 13 else 24
        var remaining = n * n

        for (idx in (0 until n * n).shuffled(random)) {
            if (remaining <= targetGivens) break
            val backup = givens[idx]
            givens[idx] = -1
            if (countTakuzuSolutions(givens, n, limit = 2) == 1) {
                remaining--
            } else {
                givens[idx] = backup
            }
        }
        return TakuzuPuzzle(size = n, givens = givens, solution = solution)
    }

    private fun generateSolvedTakuzu(size: Int, random: Random): IntArray {
        val grid = IntArray(size * size) { -1 }

        fun backtrack(pos: Int): Boolean {
            if (pos == size * size) {
                return hasUniqueRowsAndCols(grid, size)
            }
            val r = pos / size
            val c = pos % size
            val digits = if (random.nextBoolean()) intArrayOf(0, 1) else intArrayOf(1, 0)
            for (d in digits) {
                if (canPlaceTakuzu(grid, size, r, c, d)) {
                    grid[pos] = d
                    if (backtrack(pos + 1)) return true
                    grid[pos] = -1
                }
            }
            return false
        }

        backtrack(0)
        return grid
    }

    private fun canPlaceTakuzu(grid: IntArray, size: Int, r: Int, c: Int, d: Int): Boolean {
        val half = size / 2
        var rowCount = 1
        for (cc in 0 until size) {
            if (cc != c && grid[r * size + cc] == d) rowCount++
        }
        if (rowCount > half) return false

        var colCount = 1
        for (rr in 0 until size) {
            if (rr != r && grid[rr * size + c] == d) colCount++
        }
        if (colCount > half) return false

        fun valAt(rr: Int, cc: Int): Int = if (rr == r && cc == c) d else grid[rr * size + cc]

        for (startC in maxOf(0, c - 2)..minOf(size - 3, c)) {
            if (valAt(r, startC) == d && valAt(r, startC + 1) == d && valAt(r, startC + 2) == d) return false
        }
        for (startR in maxOf(0, r - 2)..minOf(size - 3, r)) {
            if (valAt(startR, c) == d && valAt(startR + 1, c) == d && valAt(startR + 2, c) == d) return false
        }

        // Check completed row uniqueness
        var rowFull = true
        for (cc in 0 until size) {
            if (valAt(r, cc) == -1) {
                rowFull = false
                break
            }
        }
        if (rowFull) {
            for (otherR in 0 until size) {
                if (otherR == r) continue
                var same = true
                for (cc in 0 until size) {
                    val ov = grid[otherR * size + cc]
                    if (ov == -1 || ov != valAt(r, cc)) {
                        same = false
                        break
                    }
                }
                if (same) return false
            }
        }

        // Check completed column uniqueness
        var colFull = true
        for (rr in 0 until size) {
            if (valAt(rr, c) == -1) {
                colFull = false
                break
            }
        }
        if (colFull) {
            for (otherC in 0 until size) {
                if (otherC == c) continue
                var same = true
                for (rr in 0 until size) {
                    val ov = grid[rr * size + otherC]
                    if (ov == -1 || ov != valAt(rr, c)) {
                        same = false
                        break
                    }
                }
                if (same) return false
            }
        }

        return true
    }

    private fun hasUniqueRowsAndCols(grid: IntArray, size: Int): Boolean {
        val rows = HashSet<String>()
        for (r in 0 until size) {
            val sb = StringBuilder(size)
            for (c in 0 until size) sb.append(grid[r * size + c])
            if (!rows.add(sb.toString())) return false
        }
        val cols = HashSet<String>()
        for (c in 0 until size) {
            val sb = StringBuilder(size)
            for (r in 0 until size) sb.append(grid[r * size + c])
            if (!cols.add(sb.toString())) return false
        }
        return true
    }

    fun countTakuzuSolutions(grid: IntArray, size: Int, limit: Int = 2, maxNodes: Int = 20_000): Int {
        val work = grid.copyOf()
        var solutions = 0
        var nodes = 0

        fun solve() {
            if (solutions >= limit) return
            nodes++
            if (nodes > maxNodes) {
                solutions = limit
                return
            }

            var bestIdx = -1
            var bestChoices = 0
            var bestCount = Int.MAX_VALUE

            for (idx in work.indices) {
                if (work[idx] != -1) continue
                val r = idx / size
                val c = idx % size
                val allow0 = canPlaceTakuzu(work, size, r, c, 0)
                val allow1 = canPlaceTakuzu(work, size, r, c, 1)
                val cnt = (if (allow0) 1 else 0) + (if (allow1) 1 else 0)
                if (cnt == 0) return
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestIdx = idx
                    bestChoices = (if (allow0) 1 else 0) or (if (allow1) 2 else 0)
                    if (cnt == 1) break
                }
            }
            if (bestIdx == -1) {
                if (hasUniqueRowsAndCols(work, size)) solutions++
                return
            }
            for (d in 0..1) {
                if (((bestChoices shr d) and 1) == 0) continue
                work[bestIdx] = d
                solve()
                work[bestIdx] = -1
                if (solutions >= limit) return
            }
        }

        solve()
        return solutions
    }

    fun findTakuzuConflicts(board: IntArray, size: Int): Set<Int> {
        if (board.size != size * size) return emptySet()
        val half = size / 2
        val conflicts = mutableSetOf<Int>()

        for (r in 0 until size) {
            val zeros = mutableListOf<Int>()
            val ones = mutableListOf<Int>()
            for (c in 0 until size) {
                val idx = r * size + c
                when (board[idx]) {
                    0 -> zeros.add(idx)
                    1 -> ones.add(idx)
                }
                if (c + 2 < size) {
                    val v0 = board[idx]
                    if (v0 != -1 && v0 == board[idx + 1] && v0 == board[idx + 2]) {
                        conflicts.add(idx); conflicts.add(idx + 1); conflicts.add(idx + 2)
                    }
                }
            }
            if (zeros.size > half) conflicts.addAll(zeros)
            if (ones.size > half) conflicts.addAll(ones)
        }

        for (c in 0 until size) {
            val zeros = mutableListOf<Int>()
            val ones = mutableListOf<Int>()
            for (r in 0 until size) {
                val idx = r * size + c
                when (board[idx]) {
                    0 -> zeros.add(idx)
                    1 -> ones.add(idx)
                }
                if (r + 2 < size) {
                    val v0 = board[idx]
                    if (v0 != -1 && v0 == board[(r + 1) * size + c] && v0 == board[(r + 2) * size + c]) {
                        conflicts.add(idx); conflicts.add((r + 1) * size + c); conflicts.add((r + 2) * size + c)
                    }
                }
            }
            if (zeros.size > half) conflicts.addAll(zeros)
            if (ones.size > half) conflicts.addAll(ones)
        }

        // Duplicate complete rows
        val fullRows = HashMap<String, MutableList<Int>>()
        for (r in 0 until size) {
            val rowVals = (0 until size).map { board[r * size + it] }
            if (rowVals.none { it == -1 }) {
                fullRows.getOrPut(rowVals.joinToString("")) { mutableListOf() }.add(r)
            }
        }
        fullRows.values.filter { it.size > 1 }.flatten().forEach { r ->
            for (c in 0 until size) conflicts.add(r * size + c)
        }

        // Duplicate complete columns
        val fullCols = HashMap<String, MutableList<Int>>()
        for (c in 0 until size) {
            val colVals = (0 until size).map { board[it * size + c] }
            if (colVals.none { it == -1 }) {
                fullCols.getOrPut(colVals.joinToString("")) { mutableListOf() }.add(c)
            }
        }
        fullCols.values.filter { it.size > 1 }.flatten().forEach { c ->
            for (r in 0 until size) conflicts.add(r * size + c)
        }

        return conflicts
    }

    fun isTakuzuSolved(board: IntArray, puzzle: TakuzuPuzzle): Boolean {
        val n = puzzle.size
        if (board.size != n * n || board.any { it != 0 && it != 1 }) return false
        return findTakuzuConflicts(board, n).isEmpty()
    }

    // ---------------------------------------------------------------------
    // Calcudoku / KenKen Generator & Validator
    // ---------------------------------------------------------------------

    fun generateCalcudokuPuzzle(size: Int = 4, random: Random = Random.Default): CalcudokuPuzzle {
        val n = if (size == 5) 5 else 4
        var fallback: CalcudokuPuzzle? = null

        repeat(24) {
            val solution = generateLatinSquare(n, random)
            val cages = partitionCalcudokuCages(solution, n, random)
            val puzzle = CalcudokuPuzzle(size = n, solution = solution, cages = cages)
            if (fallback == null) fallback = puzzle
            if (countCalcudokuSolutions(cages, n, limit = 2) == 1) {
                return puzzle
            }
        }
        return fallback!!
    }

    private fun partitionCalcudokuCages(
        solution: IntArray,
        size: Int,
        random: Random
    ): List<CalcudokuCage> {
        val assigned = BooleanArray(size * size)
        val cages = mutableListOf<CalcudokuCage>()
        var cageId = 1
        val order = (0 until size * size).shuffled(random)

        for (start in order) {
            if (assigned[start]) continue
            assigned[start] = true
            val cells = mutableListOf(start)
            val desiredLen = when (random.nextInt(10)) {
                0 -> 1
                in 1..6 -> 2
                else -> 3
            }

            while (cells.size < desiredLen) {
                val neighbors = cells.flatMap { cell ->
                    val r = cell / size
                    val c = cell % size
                    listOfNotNull(
                        if (r > 0) (r - 1) * size + c else null,
                        if (r + 1 < size) (r + 1) * size + c else null,
                        if (c > 0) r * size + (c - 1) else null,
                        if (c + 1 < size) r * size + (c + 1) else null
                    )
                }.distinct().filter { !assigned[it] }
                if (neighbors.isEmpty()) break
                val pick = neighbors[random.nextInt(neighbors.size)]
                assigned[pick] = true
                cells.add(pick)
            }
            cells.sort()
            val vals = cells.map { solution[it] }
            val (op, target) = chooseCalcOp(vals, random)
            cages.add(CalcudokuCage(id = cageId++, cells = cells.toIntArray(), op = op, target = target))
        }
        return cages
    }

    private fun chooseCalcOp(vals: List<Int>, random: Random): Pair<CalcOp, Int> {
        if (vals.size == 1) return CalcOp.SINGLE to vals[0]
        if (vals.size == 2) {
            val hi = maxOf(vals[0], vals[1])
            val lo = minOf(vals[0], vals[1])
            val options = mutableListOf<Pair<CalcOp, Int>>()
            if (lo > 0 && hi % lo == 0) options.add(CalcOp.DIV to (hi / lo))
            options.add(CalcOp.SUB to (hi - lo))
            options.add(CalcOp.MUL to (hi * lo))
            options.add(CalcOp.ADD to (hi + lo))
            return options[random.nextInt(options.size)]
        }
        return if (random.nextBoolean()) {
            CalcOp.ADD to vals.sum()
        } else {
            CalcOp.MUL to vals.fold(1) { acc, v -> acc * v }
        }
    }

    private fun isCageSatisfied(values: List<Int>, op: CalcOp, target: Int): Boolean =
        when (op) {
            CalcOp.SINGLE -> values.size == 1 && values[0] == target
            CalcOp.ADD -> values.sum() == target
            CalcOp.MUL -> values.fold(1) { acc, v -> acc * v } == target
            CalcOp.SUB -> values.size == 2 && kotlin.math.abs(values[0] - values[1]) == target
            CalcOp.DIV -> {
                if (values.size != 2) false
                else {
                    val hi = maxOf(values[0], values[1])
                    val lo = minOf(values[0], values[1])
                    lo > 0 && hi % lo == 0 && hi / lo == target
                }
            }
        }

    fun countCalcudokuSolutions(
        cages: List<CalcudokuCage>,
        size: Int,
        limit: Int = 2,
        maxNodes: Int = 20_000
    ): Int {
        val work = IntArray(size * size)
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        val cageByCell = IntArray(size * size) { -1 }
        cages.forEachIndexed { idx, cage ->
            for (cell in cage.cells) cageByCell[cell] = idx
        }
        var solutions = 0
        var nodes = 0

        fun isCageStillFeasible(cageIdx: Int): Boolean {
            val cage = cages[cageIdx]
            val filled = mutableListOf<Int>()
            for (cell in cage.cells) {
                val v = work[cell]
                if (v != 0) filled.add(v)
            }
            if (filled.size == cage.cells.size) {
                return isCageSatisfied(filled, cage.op, cage.target)
            }
            return when (cage.op) {
                CalcOp.ADD -> filled.sum() < cage.target
                CalcOp.MUL -> {
                    val prod = filled.fold(1) { a, b -> a * b }
                    prod <= cage.target && cage.target % prod == 0
                }
                else -> true
            }
        }

        fun solve() {
            if (solutions >= limit) return
            nodes++
            if (nodes > maxNodes) {
                solutions = limit
                return
            }
            var bestIdx = -1
            var bestCands = emptyList<Int>()
            var bestCount = Int.MAX_VALUE

            for (idx in work.indices) {
                if (work[idx] != 0) continue
                val r = idx / size
                val c = idx % size
                val used = rowMask[r] or colMask[c]
                val cands = (1..size).filter { ((used shr it) and 1) == 0 }
                if (cands.isEmpty()) return
                if (cands.size < bestCount) {
                    bestCount = cands.size
                    bestIdx = idx
                    bestCands = cands
                    if (bestCount == 1) break
                }
            }
            if (bestIdx == -1) {
                solutions++
                return
            }
            val r = bestIdx / size
            val c = bestIdx % size
            val cg = cageByCell[bestIdx]
            for (v in bestCands) {
                val bit = 1 shl v
                work[bestIdx] = v
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                if (cg < 0 || isCageStillFeasible(cg)) {
                    solve()
                }
                work[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                if (solutions >= limit) return
            }
        }

        solve()
        return solutions
    }

    fun findCalcudokuConflicts(board: IntArray, puzzle: CalcudokuPuzzle): Set<Int> {
        val n = puzzle.size
        if (board.size != n * n) return emptySet()
        val conflicts = mutableSetOf<Int>()

        for (r in 0 until n) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (c in 0 until n) {
                val idx = r * n + c
                val v = board[idx]
                if (v in 1..n) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { conflicts.addAll(it) }
        }
        for (c in 0 until n) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (r in 0 until n) {
                val idx = r * n + c
                val v = board[idx]
                if (v in 1..n) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { conflicts.addAll(it) }
        }
        for (cage in puzzle.cages) {
            val vals = cage.cells.map { board[it] }
            if (vals.all { it in 1..n } && !isCageSatisfied(vals, cage.op, cage.target)) {
                conflicts.addAll(cage.cells.toList())
            }
        }
        return conflicts
    }

    fun isCalcudokuSolved(board: IntArray, puzzle: CalcudokuPuzzle): Boolean {
        val n = puzzle.size
        if (board.size != n * n || board.any { it !in 1..n }) return false
        return findCalcudokuConflicts(board, puzzle).isEmpty()
    }
}
