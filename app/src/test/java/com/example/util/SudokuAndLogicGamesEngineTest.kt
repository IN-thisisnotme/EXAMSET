package com.example.util

import com.example.model.BrainLabActivity
import com.example.model.BrainLabPillar
import com.example.model.BrainLabStats
import com.example.model.CalcudokuSavedSection
import com.example.model.CalcudokuSavedSession
import com.example.model.FutoshikiSavedSection
import com.example.model.FutoshikiSavedSession
import com.example.model.LogicGamesSavedStore
import com.example.model.SudokuSavedSection
import com.example.model.SudokuSavedSession
import com.example.model.TakuzuSavedSection
import com.example.model.TakuzuSavedSession
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class SudokuAndLogicGamesEngineTest {

    @Test
    fun sudokuEngine_generatesUniqueValidPuzzles_acrossAllVariants() {
        val rng = Random(20261215)
        SudokuVariant.entries.forEach { variant ->
            val puzzle = SudokuPuzzleEngine.generatePuzzle(
                variant = variant,
                difficulty = SudokuDifficulty.MEDIUM,
                random = rng
            )
            val n = variant.size
            assertEquals(n * n, puzzle.givens.size)
            assertEquals(n * n, puzzle.solution.size)
            assertTrue(
                "Solution entries must stay within 1..$n for $variant",
                puzzle.solution.all { it in 1..n }
            )
            for (idx in puzzle.givens.indices) {
                val g = puzzle.givens[idx]
                if (g != 0) {
                    assertEquals("Given at $idx must match solution for $variant", puzzle.solution[idx], g)
                }
            }
            assertEquals(
                "Puzzle must have a unique solution for $variant",
                1,
                SudokuPuzzleEngine.countSolutions(
                    grid = puzzle.givens,
                    size = puzzle.size,
                    boxRows = puzzle.boxRows,
                    boxCols = puzzle.boxCols,
                    isDiagonal = puzzle.isDiagonal,
                    cages = puzzle.cages,
                    limit = 2
                )
            )
            assertTrue("Solution should validate cleanly for $variant", SudokuPuzzleEngine.isSolvedCorrectly(puzzle.solution, puzzle))
            assertTrue("Solution should have zero conflicts for $variant", SudokuPuzzleEngine.findConflicts(puzzle.solution, puzzle).isEmpty())

            val badBoard = puzzle.solution.copyOf()
            badBoard[0] = badBoard[1]
            assertTrue("Row duplicate must flag conflicts for $variant", SudokuPuzzleEngine.findConflicts(badBoard, puzzle).containsAll(listOf(0, 1)))
            assertFalse("Conflicted board must not pass solved check for $variant", SudokuPuzzleEngine.isSolvedCorrectly(badBoard, puzzle))
        }
    }

    @Test
    fun xSudokuAndKillerVariants_enforceDiagonalAndCageConstraints() {
        val rng = Random(9911)
        val xPuzzle = SudokuPuzzleEngine.generatePuzzle(SudokuVariant.X_SUDOKU_9X9, SudokuDifficulty.MEDIUM, rng)
        val mainDiag = (0 until 9).map { i -> xPuzzle.solution[i * 9 + i] }.toSet()
        val antiDiag = (0 until 9).map { i -> xPuzzle.solution[i * 9 + (8 - i)] }.toSet()
        assertEquals((1..9).toSet(), mainDiag)
        assertEquals((1..9).toSet(), antiDiag)

        // Cells (0, 0) and (3, 3) are on the main diagonal in different rows, columns, and 3x3 boxes.
        val diagConflictBoard = xPuzzle.solution.copyOf()
        diagConflictBoard[3 * 9 + 3] = diagConflictBoard[0]
        val diagConflicts = SudokuPuzzleEngine.findConflicts(diagConflictBoard, xPuzzle)
        assertTrue(diagConflicts.contains(0) && diagConflicts.contains(3 * 9 + 3))

        listOf(SudokuVariant.KILLER_4X4, SudokuVariant.KILLER_6X6).forEach { killerVariant ->
            val killer = SudokuPuzzleEngine.generatePuzzle(killerVariant, SudokuDifficulty.HARD, rng)
            val totalCells = killer.size * killer.size
            assertTrue(killer.cages.isNotEmpty())
            val covered = killer.cages.flatMap { it.cells.toList() }
            assertEquals(totalCells, covered.size)
            assertEquals((0 until totalCells).toSet(), covered.toSet())
            killer.cages.forEach { cage ->
                assertEquals(cage.targetSum, cage.cells.sumOf { killer.solution[it] })
            }
            val firstMultiCellCage = killer.cages.firstOrNull { it.cells.size >= 2 }
            if (firstMultiCellCage != null) {
                val sumConflictBoard = killer.solution.copyOf()
                val c0 = firstMultiCellCage.cells[0]
                val c1 = firstMultiCellCage.cells[1]
                sumConflictBoard[c0] = sumConflictBoard[c1]
                assertTrue(SudokuPuzzleEngine.findConflicts(sumConflictBoard, killer).containsAll(listOf(c0, c1)))
            }
        }
    }

    @Test
    fun futoshikiEngine_generatesUniqueLatinSquareWithInequalities() {
        val rng = Random(4401)
        listOf(4, 5).forEach { size ->
            val puzzle = RelatedLogicGamesEngine.generateFutoshikiPuzzle(size = size, random = rng)
            assertEquals(size, puzzle.size)
            assertEquals(size * (size - 1), puzzle.hOps.size)
            assertEquals((size - 1) * size, puzzle.vOps.size)
            assertEquals(
                1,
                RelatedLogicGamesEngine.countFutoshikiSolutions(
                    grid = puzzle.givens,
                    size = puzzle.size,
                    hOps = puzzle.hOps,
                    vOps = puzzle.vOps,
                    limit = 2
                )
            )
            assertTrue(RelatedLogicGamesEngine.isFutoshikiSolved(puzzle.solution, puzzle))

            val bad = puzzle.solution.copyOf()
            bad[0] = bad[1]
            assertTrue(RelatedLogicGamesEngine.findFutoshikiConflicts(bad, puzzle).containsAll(listOf(0, 1)))
            assertFalse(RelatedLogicGamesEngine.isFutoshikiSolved(bad, puzzle))
        }
    }

    @Test
    fun takuzuEngine_generatesBalancedUniqueBinaryGrids_andDetectsTriples() {
        val rng = Random(7702)
        listOf(6, 8).forEach { size ->
            val puzzle = RelatedLogicGamesEngine.generateTakuzuPuzzle(size = size, random = rng)
            assertEquals(size, puzzle.size)
            assertEquals(
                1,
                RelatedLogicGamesEngine.countTakuzuSolutions(puzzle.givens, puzzle.size, limit = 2)
            )
            assertTrue(RelatedLogicGamesEngine.isTakuzuSolved(puzzle.solution, puzzle))

            val half = size / 2
            val rowPatterns = mutableSetOf<String>()
            val colPatterns = mutableSetOf<String>()
            for (r in 0 until size) {
                val rowVals = (0 until size).map { c -> puzzle.solution[r * size + c] }
                assertEquals(half, rowVals.count { it == 0 })
                assertEquals(half, rowVals.count { it == 1 })
                assertTrue(rowPatterns.add(rowVals.joinToString("")))
            }
            for (c in 0 until size) {
                val colVals = (0 until size).map { r -> puzzle.solution[r * size + c] }
                assertEquals(half, colVals.count { it == 0 })
                assertEquals(half, colVals.count { it == 1 })
                assertTrue(colPatterns.add(colVals.joinToString("")))
            }

            val tripleBoard = puzzle.solution.copyOf()
            tripleBoard[0] = 0
            tripleBoard[1] = 0
            tripleBoard[2] = 0
            val conflicts = RelatedLogicGamesEngine.findTakuzuConflicts(tripleBoard, size)
            assertTrue(conflicts.containsAll(listOf(0, 1, 2)))
            assertFalse(RelatedLogicGamesEngine.isTakuzuSolved(tripleBoard, puzzle))
        }
    }

    @Test
    fun calcudokuEngine_coversAllCellsWithValidArithmeticCages() {
        val rng = Random(8803)
        listOf(4, 5).forEach { size ->
            val puzzle = RelatedLogicGamesEngine.generateCalcudokuPuzzle(size = size, random = rng)
            assertEquals(size, puzzle.size)
            val covered = puzzle.cages.flatMap { it.cells.toList() }
            assertEquals(size * size, covered.size)
            assertEquals((0 until size * size).toSet(), covered.toSet())
            assertTrue(RelatedLogicGamesEngine.isCalcudokuSolved(puzzle.solution, puzzle))
            assertTrue(RelatedLogicGamesEngine.countCalcudokuSolutions(puzzle.cages, puzzle.size, limit = 2) >= 1)

            val broken = puzzle.solution.copyOf()
            broken[0] = broken[1]
            assertTrue(RelatedLogicGamesEngine.findCalcudokuConflicts(broken, puzzle).isNotEmpty())
            assertFalse(RelatedLogicGamesEngine.isCalcudokuSolved(broken, puzzle))
        }
    }

    @Test
    fun logicGamesModelsAndStats_registerAllActivities_andMergeBackwardCompatibly() {
        val logicActivities = BrainLabActivity.entries.filter { it.pillar == BrainLabPillar.LOGIC_GAMES }
        assertEquals(
            setOf(
                BrainLabActivity.SUDOKU_STUDIO,
                BrainLabActivity.FUTOSHIKI_GRID,
                BrainLabActivity.TAKUZU_BINARY,
                BrainLabActivity.CALCUDOKU_GRID
            ),
            logicActivities.toSet()
        )

        val defaultFromNull = BrainLabStats.fromJson(null)
        assertEquals(0, defaultFromNull.sudokuSolved)
        assertEquals(0, defaultFromNull.relatedLogicSolved)

        val existing = BrainLabStats(sudokuSolved = 4, relatedLogicSolved = 7, lastUpdatedAtMillis = 100L)
        val incoming = BrainLabStats(sudokuSolved = 9, relatedLogicSolved = 5, lastUpdatedAtMillis = 200L)
        val merged = BrainLabStats.mergeForRestore(existing, incoming)
        assertEquals(9, merged.sudokuSolved)
        assertEquals(7, merged.relatedLogicSolved)
    }

    @Test
    fun sudokuEngine_extremeAndTortureLevels_generateUniqueValidPuzzles() {
        val rng = Random(20261217)
        listOf(SudokuDifficulty.EXTREME, SudokuDifficulty.TORTURE).forEach { difficulty ->
            SudokuVariant.entries.forEach { variant ->
                val puzzle = SudokuPuzzleEngine.generatePuzzle(
                    variant = variant,
                    difficulty = difficulty,
                    random = rng
                )
                assertEquals(difficulty, puzzle.difficulty)
                assertEquals(variant.size * variant.size, puzzle.givens.size)
                assertEquals(
                    "Expected unique solution for $variant $difficulty",
                    1,
                    SudokuPuzzleEngine.countSolutions(
                        grid = puzzle.givens,
                        size = puzzle.size,
                        boxRows = puzzle.boxRows,
                        boxCols = puzzle.boxCols,
                        isDiagonal = puzzle.isDiagonal,
                        cages = puzzle.cages,
                        limit = 2
                    )
                )
                assertTrue(SudokuPuzzleEngine.isSolvedCorrectly(puzzle.solution, puzzle))
            }
        }
        assertEquals("Torture (Supreme Extreme)", SudokuDifficulty.TORTURE.fullTitle)
    }

    @Test
    fun logicGamesSavedStore_roundTripsAllFourGames_andSanitizesTamperedJson() {
        val rng = Random(31415)
        val classic = SudokuPuzzleEngine.generatePuzzle(SudokuVariant.CLASSIC_9X9, SudokuDifficulty.TORTURE, rng)
        val killer = SudokuPuzzleEngine.generatePuzzle(SudokuVariant.KILLER_6X6, SudokuDifficulty.EXTREME, rng)
        val futoshiki = RelatedLogicGamesEngine.generateFutoshikiPuzzle(4, rng)
        val takuzu = RelatedLogicGamesEngine.generateTakuzuPuzzle(6, rng)
        val calcudoku = RelatedLogicGamesEngine.generateCalcudokuPuzzle(4, rng)

        val classicBoard = classic.givens.toMutableList()
        val emptyIdx = classicBoard.indexOfFirst { it == 0 }
        assertTrue(emptyIdx >= 0)
        classicBoard[emptyIdx] = classic.solution[emptyIdx]
        val classicNotes = MutableList<Set<Int>>(81) { emptySet() }
        val noteIdx = classicBoard.indexOfFirst { it == 0 }
        if (noteIdx >= 0) classicNotes[noteIdx] = setOf(2, 8)

        val futBoard = futoshiki.givens.toMutableList()
        val futEmpty = futBoard.indexOfFirst { it == 0 }
        if (futEmpty >= 0) futBoard[futEmpty] = futoshiki.solution[futEmpty]

        val takBoard = takuzu.givens.toMutableList()
        val takEmpty = takBoard.indexOfFirst { it == -1 }
        if (takEmpty >= 0) takBoard[takEmpty] = takuzu.solution[takEmpty]

        val calcBoard = MutableList(16) { 0 }
        calcBoard[0] = calcudoku.solution[0]

        val classicKey = SudokuSavedSession.slotKey(SudokuVariant.CLASSIC_9X9, SudokuDifficulty.TORTURE)
        val killerKey = SudokuSavedSession.slotKey(SudokuVariant.KILLER_6X6, SudokuDifficulty.EXTREME)

        assertFalse(LogicGamesSavedStore().guidedMode)

        val store = LogicGamesSavedStore(
            guidedMode = true,
            sudoku = SudokuSavedSection(
                lastVariant = SudokuVariant.CLASSIC_9X9,
                lastDifficulty = SudokuDifficulty.TORTURE,
                showConflicts = false,
                showTimer = true,
                highlightSelectedNumber = false,
                slots = mapOf(
                    classicKey to SudokuSavedSession.fromPuzzle(classic, classicBoard, classicNotes, 145L, 2, 1000L),
                    killerKey to SudokuSavedSession.fromPuzzle(killer, killer.givens.toList(), List(36) { emptySet() }, 10L, 0, 1001L)
                )
            ),
            futoshiki = FutoshikiSavedSection(
                lastSize = 4,
                showConflicts = false,
                slots = mapOf(4 to FutoshikiSavedSession.fromPuzzle(futoshiki, futBoard, 55L, 1, 1002L))
            ),
            takuzu = TakuzuSavedSection(
                lastSize = 6,
                showConflicts = true,
                slots = mapOf(6 to TakuzuSavedSession.fromPuzzle(takuzu, takBoard, 88L, 0, 1003L))
            ),
            calcudoku = CalcudokuSavedSection(
                lastSize = 4,
                showConflicts = true,
                slots = mapOf(4 to CalcudokuSavedSession.fromPuzzle(calcudoku, calcBoard, 64L, 3, 1004L))
            )
        )

        val restored = LogicGamesSavedStore.fromJsonString(store.toJson().toString())
        assertTrue(restored.guidedMode)
        assertEquals(SudokuVariant.CLASSIC_9X9, restored.sudoku.lastVariant)
        assertEquals(SudokuDifficulty.TORTURE, restored.sudoku.lastDifficulty)
        assertFalse(restored.sudoku.showConflicts)
        assertTrue(restored.sudoku.showTimer)
        assertFalse(restored.sudoku.highlightSelectedNumber)

        val restoredClassic = restored.sudoku.slots[classicKey]
        assertNotNull(restoredClassic)
        assertEquals(145L, restoredClassic!!.elapsedSeconds)
        assertEquals(2, restoredClassic.hintCount)
        assertEquals(classic.solution[emptyIdx], restoredClassic.board[emptyIdx])
        if (noteIdx >= 0) assertEquals(setOf(2, 8), restoredClassic.notes[noteIdx])
        assertTrue(restoredClassic.hasUserProgress())

        // Untouched killer slot has no user progress
        val restoredKiller = restored.sudoku.slots[killerKey]
        assertNotNull(restoredKiller)
        assertFalse(restoredKiller!!.hasUserProgress())
        assertEquals(killer.cages.size, restoredKiller.toPuzzle().cages.size)

        assertTrue(restored.hasInProgress(BrainLabActivity.SUDOKU_STUDIO))
        assertTrue(restored.hasInProgress(BrainLabActivity.FUTOSHIKI_GRID))
        assertTrue(restored.hasInProgress(BrainLabActivity.TAKUZU_BINARY))
        assertTrue(restored.hasInProgress(BrainLabActivity.CALCUDOKU_GRID))
        assertFalse(restored.hasInProgress(BrainLabActivity.ZEN_LOGIC_GRID))

        // Corrupt JSON & wrong schemaVersion fall back safely
        assertEquals(LogicGamesSavedStore(), LogicGamesSavedStore.fromJsonString("{broken"))
        assertEquals(LogicGamesSavedStore(), LogicGamesSavedStore.fromJsonString("""{"schemaVersion":99}"""))

        // Legacy payload with showConflicts=true and no guidedMode must keep guidedMode OFF
        val legacyRestored = LogicGamesSavedStore.fromJsonString(
            """{"schemaVersion":1,"sudoku":{"showConflicts":true},"futoshiki":{"showConflicts":true},"takuzu":{"showConflicts":true},"calcudoku":{"showConflicts":true}}"""
        )
        assertFalse(legacyRestored.guidedMode)

        // Tampered given cell in saved JSON is forced back to given value
        val mini = SudokuPuzzleEngine.generatePuzzle(SudokuVariant.MINI_4X4, SudokuDifficulty.EASY, rng)
        val givenIdx = mini.givens.indexOfFirst { it != 0 }
        assertTrue(givenIdx >= 0)
        val tamperedBoard = mini.givens.toMutableList()
        tamperedBoard[givenIdx] = (mini.givens[givenIdx] % 4) + 1
        val tamperedNotes = MutableList<Set<Int>>(16) { emptySet() }
        tamperedNotes[givenIdx] = setOf(1, 2)
        val tamperedJson = SudokuSavedSession.fromPuzzle(mini, tamperedBoard, tamperedNotes, -10L, 999_999, 50L).toJson()
        val sanitized = SudokuSavedSession.fromJson(tamperedJson)
        assertNotNull(sanitized)
        assertEquals(mini.givens[givenIdx], sanitized!!.board[givenIdx])
        assertTrue(sanitized.notes[givenIdx].isEmpty())
        assertEquals(0L, sanitized.elapsedSeconds)
        assertEquals(10_000, sanitized.hintCount)

        // Incomplete Calcudoku cage coverage is rejected
        val badCalc = JSONObject("""{"size":4,"solution":[1,2,3,4,2,3,4,1,3,4,1,2,4,1,2,3],"board":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0],"cages":[{"id":1,"cells":[0],"op":"SINGLE","target":1}]}""")
        assertNull(CalcudokuSavedSession.fromJson(badCalc))
    }
}
