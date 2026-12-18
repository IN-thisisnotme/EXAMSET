package com.example.util

import kotlin.random.Random

enum class SudokuVariant(
    val title: String,
    val shortTitle: String,
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val isDiagonal: Boolean,
    val isKiller: Boolean,
    val subtitle: String
) {
    CLASSIC_9X9(
        title = "Classic 9×9",
        shortTitle = "9×9",
        size = 9,
        boxRows = 3,
        boxCols = 3,
        isDiagonal = false,
        isKiller = false,
        subtitle = "Digits 1–9 once in every row, column, and 3×3 region."
    ),
    MINI_6X6(
        title = "Mini 6×6",
        shortTitle = "6×6",
        size = 6,
        boxRows = 2,
        boxCols = 3,
        isDiagonal = false,
        isKiller = false,
        subtitle = "Fast 6×6 warmup with 2×3 blocks."
    ),
    MINI_4X4(
        title = "Mini 4×4",
        shortTitle = "4×4",
        size = 4,
        boxRows = 2,
        boxCols = 2,
        isDiagonal = false,
        isKiller = false,
        subtitle = "Bite-size 4×4 focus grid with 2×2 blocks."
    ),
    X_SUDOKU_9X9(
        title = "X-Sudoku 9×9",
        shortTitle = "X-9×9",
        size = 9,
        boxRows = 3,
        boxCols = 3,
        isDiagonal = true,
        isKiller = false,
        subtitle = "Standard 9×9 rules plus both main diagonals contain 1–9."
    ),
    KILLER_6X6(
        title = "Killer 6×6",
        shortTitle = "Kill 6",
        size = 6,
        boxRows = 2,
        boxCols = 3,
        isDiagonal = false,
        isKiller = true,
        subtitle = "6×6 grid where dashed cages sum to their target without repeats."
    ),
    KILLER_4X4(
        title = "Killer 4×4",
        shortTitle = "Kill 4",
        size = 4,
        boxRows = 2,
        boxCols = 2,
        isDiagonal = false,
        isKiller = true,
        subtitle = "4×4 grid where dashed cages sum to their target without repeats."
    )
}

enum class SudokuDifficulty(val label: String, val fullTitle: String = label) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
    EXTREME("Extreme"),
    TORTURE("Torture", "Torture (Supreme Extreme)")
}

data class KillerCage(
    val id: Int,
    val cells: IntArray,
    val targetSum: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KillerCage) return false
        return id == other.id && targetSum == other.targetSum && cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + cells.contentHashCode()
        result = 31 * result + targetSum
        return result
    }
}

data class SudokuPuzzle(
    val variant: SudokuVariant,
    val difficulty: SudokuDifficulty,
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val isDiagonal: Boolean,
    val givens: IntArray,
    val solution: IntArray,
    val cages: List<KillerCage>
) {
    val cageIndexByCell: IntArray by lazy {
        IntArray(size * size) { -1 }.also { map ->
            cages.forEachIndexed { cageIdx, cage ->
                for (cell in cage.cells) {
                    if (cell in map.indices) map[cell] = cageIdx
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SudokuPuzzle) return false
        return variant == other.variant &&
            difficulty == other.difficulty &&
            size == other.size &&
            givens.contentEquals(other.givens) &&
            solution.contentEquals(other.solution) &&
            cages == other.cages
    }

    override fun hashCode(): Int {
        var result = variant.hashCode()
        result = 31 * result + difficulty.hashCode()
        result = 31 * result + size
        result = 31 * result + givens.contentHashCode()
        result = 31 * result + solution.contentHashCode()
        result = 31 * result + cages.hashCode()
        return result
    }
}

object SudokuPuzzleEngine {

    fun generatePuzzle(
        variant: SudokuVariant,
        difficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM,
        random: Random = Random.Default
    ): SudokuPuzzle {
        val candidatePasses = when (difficulty) {
            SudokuDifficulty.EXTREME -> 3
            SudokuDifficulty.TORTURE -> 6
            else -> 1
        }
        val solverNodeBudget = when (difficulty) {
            SudokuDifficulty.TORTURE -> 45_000
            SudokuDifficulty.EXTREME -> 35_000
            else -> 25_000
        }

        var bestPuzzle: SudokuPuzzle? = null
        var bestScore = Long.MIN_VALUE

        repeat(candidatePasses) {
            val candidate = generateSingleCandidate(variant, difficulty, random, solverNodeBudget)
            if (candidatePasses == 1) return candidate
            val score = measureHardnessScore(candidate, solverNodeBudget)
            if (bestPuzzle == null || score > bestScore) {
                bestPuzzle = candidate
                bestScore = score
            }
        }
        return bestPuzzle!!
    }

    private fun generateSingleCandidate(
        variant: SudokuVariant,
        difficulty: SudokuDifficulty,
        random: Random,
        solverNodeBudget: Int
    ): SudokuPuzzle {
        val n = variant.size
        val br = variant.boxRows
        val bc = variant.boxCols
        val solution = if (variant.isDiagonal) {
            generateSolvedDiagonalGrid(n, br, bc, random)
        } else {
            generateSolvedStandardGrid(n, br, bc, random)
        }

        val cages = if (variant.isKiller) {
            generateKillerCages(solution, n, random, difficulty)
        } else {
            emptyList()
        }

        val puzzle = solution.copyOf()
        val targetGivens = targetClueCount(variant, difficulty)
        val indices = (0 until n * n).shuffled(random)
        var remaining = n * n

        for (idx in indices) {
            if (remaining <= targetGivens) break
            val backup = puzzle[idx]
            puzzle[idx] = 0
            if (countSolutions(puzzle, n, br, bc, variant.isDiagonal, cages, limit = 2, maxNodes = solverNodeBudget) == 1) {
                remaining--
            } else {
                puzzle[idx] = backup
            }
        }

        return SudokuPuzzle(
            variant = variant,
            difficulty = difficulty,
            size = n,
            boxRows = br,
            boxCols = bc,
            isDiagonal = variant.isDiagonal,
            givens = puzzle,
            solution = solution,
            cages = cages
        )
    }

    private fun measureHardnessScore(puzzle: SudokuPuzzle, maxNodes: Int): Long {
        val emptyCells = puzzle.givens.count { it == 0 }
        val metrics = solveMetrics(
            grid = puzzle.givens,
            size = puzzle.size,
            boxRows = puzzle.boxRows,
            boxCols = puzzle.boxCols,
            isDiagonal = puzzle.isDiagonal,
            cages = puzzle.cages,
            maxNodes = maxNodes
        )
        val multiCellCageBonus = if (puzzle.cages.isNotEmpty()) {
            puzzle.cages.count { it.cells.size >= 4 } * 120L + puzzle.cages.count { it.cells.size == 3 } * 40L
        } else {
            0L
        }
        return metrics.branchChoices * 250L + metrics.visitedNodes * 20L + emptyCells * 100L + multiCellCageBonus
    }

    private fun targetClueCount(variant: SudokuVariant, difficulty: SudokuDifficulty): Int =
        when (variant) {
            SudokuVariant.MINI_4X4 -> when (difficulty) {
                SudokuDifficulty.EASY -> 8
                SudokuDifficulty.MEDIUM -> 6
                SudokuDifficulty.HARD -> 5
                SudokuDifficulty.EXTREME -> 4
                SudokuDifficulty.TORTURE -> 4
            }
            SudokuVariant.MINI_6X6 -> when (difficulty) {
                SudokuDifficulty.EASY -> 18
                SudokuDifficulty.MEDIUM -> 14
                SudokuDifficulty.HARD -> 11
                SudokuDifficulty.EXTREME -> 9
                SudokuDifficulty.TORTURE -> 7
            }
            SudokuVariant.CLASSIC_9X9 -> when (difficulty) {
                SudokuDifficulty.EASY -> 40
                SudokuDifficulty.MEDIUM -> 32
                SudokuDifficulty.HARD -> 26
                SudokuDifficulty.EXTREME -> 22
                SudokuDifficulty.TORTURE -> 17
            }
            SudokuVariant.X_SUDOKU_9X9 -> when (difficulty) {
                SudokuDifficulty.EASY -> 36
                SudokuDifficulty.MEDIUM -> 29
                SudokuDifficulty.HARD -> 23
                SudokuDifficulty.EXTREME -> 19
                SudokuDifficulty.TORTURE -> 15
            }
            SudokuVariant.KILLER_4X4 -> when (difficulty) {
                SudokuDifficulty.EASY -> 5
                SudokuDifficulty.MEDIUM -> 2
                SudokuDifficulty.HARD -> 0
                SudokuDifficulty.EXTREME -> 0
                SudokuDifficulty.TORTURE -> 0
            }
            SudokuVariant.KILLER_6X6 -> when (difficulty) {
                SudokuDifficulty.EASY -> 13
                SudokuDifficulty.MEDIUM -> 7
                SudokuDifficulty.HARD -> 2
                SudokuDifficulty.EXTREME -> 0
                SudokuDifficulty.TORTURE -> 0
            }
        }

    private fun generateSolvedStandardGrid(
        size: Int,
        boxRows: Int,
        boxCols: Int,
        random: Random
    ): IntArray {
        val base = IntArray(size * size)
        for (r in 0 until size) {
            for (c in 0 until size) {
                base[r * size + c] = ((r * boxCols + r / boxRows + c) % size) + 1
            }
        }
        val symbols = (1..size).shuffled(random)
        for (i in base.indices) {
            base[i] = symbols[base[i] - 1]
        }

        val numBands = size / boxRows
        val rowMap = (0 until numBands).shuffled(random).flatMap { band ->
            (0 until boxRows).map { band * boxRows + it }.shuffled(random)
        }
        val numStacks = size / boxCols
        val colMap = (0 until numStacks).shuffled(random).flatMap { stack ->
            (0 until boxCols).map { stack * boxCols + it }.shuffled(random)
        }

        return IntArray(size * size) { idx ->
            val r = idx / size
            val c = idx % size
            base[rowMap[r] * size + colMap[c]]
        }
    }

    private fun generateSolvedDiagonalGrid(
        size: Int,
        boxRows: Int,
        boxCols: Int,
        random: Random
    ): IntArray {
        val grid = IntArray(size * size)
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        val boxMask = IntArray(size)
        var mainDiagMask = 0
        var antiDiagMask = 0

        fun boxId(r: Int, c: Int): Int = (r / boxRows) * (size / boxCols) + (c / boxCols)

        fun backtrack(): Boolean {
            var bestIdx = -1
            var bestCandidates = 0
            var bestCount = Int.MAX_VALUE
            val fullMask = ((1 shl size) - 1) shl 1

            for (idx in grid.indices) {
                if (grid[idx] != 0) continue
                val r = idx / size
                val c = idx % size
                val b = boxId(r, c)
                var used = rowMask[r] or colMask[c] or boxMask[b]
                if (r == c) used = used or mainDiagMask
                if (r + c == size - 1) used = used or antiDiagMask
                val avail = fullMask and used.inv()
                val cnt = Integer.bitCount(avail)
                if (cnt == 0) return false
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestIdx = idx
                    bestCandidates = avail
                    if (cnt == 1) break
                }
            }
            if (bestIdx == -1) return true

            val r = bestIdx / size
            val c = bestIdx % size
            val b = boxId(r, c)
            val candidates = (1..size).filter { ((bestCandidates shr it) and 1) == 1 }.shuffled(random)
            for (v in candidates) {
                val bit = 1 shl v
                grid[bestIdx] = v
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (r == c) mainDiagMask = mainDiagMask or bit
                if (r + c == size - 1) antiDiagMask = antiDiagMask or bit

                if (backtrack()) return true

                grid[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
                if (r == c) mainDiagMask = mainDiagMask and bit.inv()
                if (r + c == size - 1) antiDiagMask = antiDiagMask and bit.inv()
            }
            return false
        }

        backtrack()
        return grid
    }

    private data class SolveMetrics(
        val solutions: Int,
        val visitedNodes: Int,
        val branchChoices: Int
    )

    private fun generateKillerCages(
        solution: IntArray,
        size: Int,
        random: Random,
        difficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM
    ): List<KillerCage> {
        val total = size * size
        val assigned = BooleanArray(total)
        val cages = mutableListOf<KillerCage>()
        val maxCageSize = if (difficulty == SudokuDifficulty.EXTREME || difficulty == SudokuDifficulty.TORTURE) 4 else 3
        val order = (0 until total).shuffled(random)
        var cageId = 1

        for (start in order) {
            if (assigned[start]) continue
            assigned[start] = true
            val cells = mutableListOf(start)
            val usedValues = mutableSetOf(solution[start])
            val roll = random.nextFloat()
            val desiredLen = when (difficulty) {
                SudokuDifficulty.TORTURE -> when {
                    roll < 0.35f -> 4
                    roll < 0.85f -> 3
                    else -> 2
                }
                SudokuDifficulty.EXTREME -> when {
                    roll < 0.20f -> 4
                    roll < 0.65f -> 3
                    else -> 2
                }
                else -> if (roll < 0.35f) 3 else 2
            }

            while (cells.size < desiredLen && cells.size < maxCageSize) {
                val neighbors = cells.flatMap { cell ->
                    val r = cell / size
                    val c = cell % size
                    listOfNotNull(
                        if (r > 0) (r - 1) * size + c else null,
                        if (r + 1 < size) (r + 1) * size + c else null,
                        if (c > 0) r * size + (c - 1) else null,
                        if (c + 1 < size) r * size + (c + 1) else null
                    )
                }.distinct().filter { !assigned[it] && solution[it] !in usedValues }

                if (neighbors.isEmpty()) break
                val pick = neighbors[random.nextInt(neighbors.size)]
                assigned[pick] = true
                cells.add(pick)
                usedValues.add(solution[pick])
            }

            cells.sort()
            val sum = cells.sumOf { solution[it] }
            cages.add(KillerCage(id = cageId++, cells = cells.toIntArray(), targetSum = sum))
        }
        return cages
    }

    fun countSolutions(
        grid: IntArray,
        size: Int,
        boxRows: Int,
        boxCols: Int,
        isDiagonal: Boolean,
        cages: List<KillerCage>,
        limit: Int = 2,
        maxNodes: Int = 60_000
    ): Int = solveMetrics(grid, size, boxRows, boxCols, isDiagonal, cages, limit, maxNodes).solutions

    private fun solveMetrics(
        grid: IntArray,
        size: Int,
        boxRows: Int,
        boxCols: Int,
        isDiagonal: Boolean,
        cages: List<KillerCage>,
        limit: Int = 2,
        maxNodes: Int = 60_000
    ): SolveMetrics {
        val work = grid.copyOf()
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        val boxMask = IntArray(size)
        var mainDiagMask = 0
        var antiDiagMask = 0
        val cageMask = IntArray(cages.size)
        val cageRemainingSum = IntArray(cages.size) { cages[it].targetSum }
        val cageEmptyCount = IntArray(cages.size) { cages[it].cells.size }
        val cageByCell = IntArray(size * size) { -1 }

        cages.forEachIndexed { cIdx, cage ->
            for (cell in cage.cells) {
                cageByCell[cell] = cIdx
            }
        }

        fun boxId(r: Int, c: Int): Int = (r / boxRows) * (size / boxCols) + (c / boxCols)

        for (idx in work.indices) {
            val v = work[idx]
            if (v == 0) continue
            val bit = 1 shl v
            val r = idx / size
            val c = idx % size
            val b = boxId(r, c)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return SolveMetrics(0, 0, 0)
            }
            if (isDiagonal && r == c && (mainDiagMask and bit) != 0) return SolveMetrics(0, 0, 0)
            if (isDiagonal && r + c == size - 1 && (antiDiagMask and bit) != 0) return SolveMetrics(0, 0, 0)
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
            if (isDiagonal && r == c) mainDiagMask = mainDiagMask or bit
            if (isDiagonal && r + c == size - 1) antiDiagMask = antiDiagMask or bit

            val cg = cageByCell[idx]
            if (cg >= 0) {
                if ((cageMask[cg] and bit) != 0) return SolveMetrics(0, 0, 0)
                cageMask[cg] = cageMask[cg] or bit
                cageRemainingSum[cg] -= v
                cageEmptyCount[cg]--
                if (cageRemainingSum[cg] < 0) return SolveMetrics(0, 0, 0)
                if (cageEmptyCount[cg] == 0 && cageRemainingSum[cg] != 0) return SolveMetrics(0, 0, 0)
            }
        }

        val fullMask = ((1 shl size) - 1) shl 1
        var solutions = 0
        var visitedNodes = 0
        var branchChoices = 0

        fun solve() {
            if (solutions >= limit) return
            visitedNodes++
            if (visitedNodes > maxNodes) {
                solutions = limit
                return
            }

            var bestIdx = -1
            var bestAvail = 0
            var bestCount = Int.MAX_VALUE

            for (idx in work.indices) {
                if (work[idx] != 0) continue
                val r = idx / size
                val c = idx % size
                val b = boxId(r, c)
                var used = rowMask[r] or colMask[c] or boxMask[b]
                if (isDiagonal && r == c) used = used or mainDiagMask
                if (isDiagonal && r + c == size - 1) used = used or antiDiagMask
                val cg = cageByCell[idx]
                if (cg >= 0) used = used or cageMask[cg]

                var avail = fullMask and used.inv()
                if (cg >= 0) {
                    val remEmpty = cageEmptyCount[cg]
                    val remSum = cageRemainingSum[cg]
                    if (remEmpty == 1) {
                        avail = if (remSum in 1..size && ((avail shr remSum) and 1) == 1) {
                            1 shl remSum
                        } else {
                            0
                        }
                    } else if (remSum < remEmpty || remSum > remEmpty * size) {
                        avail = 0
                    }
                }

                val cnt = Integer.bitCount(avail)
                if (cnt == 0) return
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestIdx = idx
                    bestAvail = avail
                    if (cnt == 1) break
                }
            }

            if (bestIdx == -1) {
                solutions++
                return
            }

            if (bestCount > 1) {
                branchChoices += (bestCount - 1)
            }

            val r = bestIdx / size
            val c = bestIdx % size
            val b = boxId(r, c)
            val cg = cageByCell[bestIdx]

            for (v in 1..size) {
                if (((bestAvail shr v) and 1) == 0) continue
                val bit = 1 shl v
                work[bestIdx] = v
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (isDiagonal && r == c) mainDiagMask = mainDiagMask or bit
                if (isDiagonal && r + c == size - 1) antiDiagMask = antiDiagMask or bit
                if (cg >= 0) {
                    cageMask[cg] = cageMask[cg] or bit
                    cageRemainingSum[cg] -= v
                    cageEmptyCount[cg]--
                }

                solve()

                work[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
                if (isDiagonal && r == c) mainDiagMask = mainDiagMask and bit.inv()
                if (isDiagonal && r + c == size - 1) antiDiagMask = antiDiagMask and bit.inv()
                if (cg >= 0) {
                    cageMask[cg] = cageMask[cg] and bit.inv()
                    cageRemainingSum[cg] += v
                    cageEmptyCount[cg]++
                }
                if (solutions >= limit) return
            }
        }

        solve()
        return SolveMetrics(solutions, visitedNodes, branchChoices)
    }

    fun findConflicts(board: IntArray, puzzle: SudokuPuzzle): Set<Int> {
        val n = puzzle.size
        if (board.size != n * n) return emptySet()
        val conflicts = mutableSetOf<Int>()

        fun markDuplicates(cells: List<Int>) {
            val byVal = HashMap<Int, MutableList<Int>>()
            for (idx in cells) {
                val v = board[idx]
                if (v in 1..n) {
                    byVal.getOrPut(v) { mutableListOf() }.add(idx)
                }
            }
            byVal.values.forEach { list ->
                if (list.size > 1) conflicts.addAll(list)
            }
        }

        for (r in 0 until n) markDuplicates((0 until n).map { c -> r * n + c })
        for (c in 0 until n) markDuplicates((0 until n).map { r -> r * n + c })

        for (br in 0 until n step puzzle.boxRows) {
            for (bc in 0 until n step puzzle.boxCols) {
                val boxCells = buildList {
                    for (dr in 0 until puzzle.boxRows) {
                        for (dc in 0 until puzzle.boxCols) {
                            add((br + dr) * n + (bc + dc))
                        }
                    }
                }
                markDuplicates(boxCells)
            }
        }

        if (puzzle.isDiagonal) {
            markDuplicates((0 until n).map { i -> i * n + i })
            markDuplicates((0 until n).map { i -> i * n + (n - 1 - i) })
        }

        for (cage in puzzle.cages) {
            markDuplicates(cage.cells.toList())
            val vals = cage.cells.map { board[it] }
            val filled = vals.filter { it in 1..n }
            val sum = filled.sum()
            if (sum > cage.targetSum || (filled.size == cage.cells.size && sum != cage.targetSum)) {
                cage.cells.forEach { if (board[it] != 0) conflicts.add(it) }
            }
        }
        return conflicts
    }

    fun isSolvedCorrectly(board: IntArray, puzzle: SudokuPuzzle): Boolean {
        val n = puzzle.size
        if (board.size != n * n) return false
        if (board.any { it !in 1..n }) return false
        return findConflicts(board, puzzle).isEmpty()
    }
}
