package com.example.model

import com.example.util.CalcOp
import com.example.util.CalcudokuCage
import com.example.util.CalcudokuPuzzle
import com.example.util.FutoshikiPuzzle
import com.example.util.InequalityOp
import com.example.util.KillerCage
import com.example.util.SudokuDifficulty
import com.example.util.SudokuPuzzle
import com.example.util.SudokuVariant
import com.example.util.TakuzuPuzzle
import org.json.JSONArray
import org.json.JSONObject

private const val LOGIC_GAMES_SCHEMA_VERSION = 1
private const val MAX_ELAPSED_SECONDS = 86_400L * 30L
private const val MAX_HINT_COUNT = 10_000

data class SudokuSavedSession(
    val variant: SudokuVariant,
    val difficulty: SudokuDifficulty,
    val givens: List<Int>,
    val solution: List<Int>,
    val cages: List<KillerCage>,
    val board: List<Int>,
    val notes: List<Set<Int>>,
    val elapsedSeconds: Long = 0L,
    val hintCount: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    fun hasUserProgress(): Boolean {
        if (hintCount > 0) return true
        for (i in board.indices) {
            if (board[i] != givens[i]) return true
        }
        return notes.any { it.isNotEmpty() }
    }

    fun toPuzzle(): SudokuPuzzle = SudokuPuzzle(
        variant = variant,
        difficulty = difficulty,
        size = variant.size,
        boxRows = variant.boxRows,
        boxCols = variant.boxCols,
        isDiagonal = variant.isDiagonal,
        givens = givens.toIntArray(),
        solution = solution.toIntArray(),
        cages = cages
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("variant", variant.name)
        put("difficulty", difficulty.name)
        put("givens", intListToJson(givens))
        put("solution", intListToJson(solution))
        put("cages", JSONArray().apply {
            cages.forEach { cage ->
                put(JSONObject().apply {
                    put("id", cage.id)
                    put("cells", intArrayToJson(cage.cells))
                    put("targetSum", cage.targetSum)
                })
            }
        })
        put("board", intListToJson(board))
        put("notes", JSONArray().apply {
            notes.forEach { cellSet ->
                put(JSONArray().apply {
                    cellSet.sorted().forEach { put(it) }
                })
            }
        })
        put("elapsedSeconds", elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS))
        put("hintCount", hintCount.coerceIn(0, MAX_HINT_COUNT))
        put("updatedAtMillis", updatedAtMillis.coerceAtLeast(0L))
    }

    companion object {
        fun slotKey(variant: SudokuVariant, difficulty: SudokuDifficulty): String =
            "${variant.name}_${difficulty.name}"

        fun fromPuzzle(
            puzzle: SudokuPuzzle,
            board: List<Int>,
            notes: List<Set<Int>>,
            elapsedSeconds: Long,
            hintCount: Int,
            updatedAtMillis: Long
        ): SudokuSavedSession = SudokuSavedSession(
            variant = puzzle.variant,
            difficulty = puzzle.difficulty,
            givens = puzzle.givens.toList(),
            solution = puzzle.solution.toList(),
            cages = puzzle.cages,
            board = board.toList(),
            notes = notes.map { it.toSet() },
            elapsedSeconds = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS),
            hintCount = hintCount.coerceIn(0, MAX_HINT_COUNT),
            updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
        )

        fun fromJson(obj: JSONObject?): SudokuSavedSession? {
            if (obj == null) return null
            val variant = SudokuVariant.entries.firstOrNull { it.name == obj.optString("variant") } ?: return null
            val difficulty = SudokuDifficulty.entries.firstOrNull { it.name == obj.optString("difficulty") } ?: return null
            val n = variant.size
            val total = n * n

            val givens = readIntList(obj.optJSONArray("givens"), total, 0, n) ?: return null
            val solution = readIntList(obj.optJSONArray("solution"), total, 1, n) ?: return null
            val boardRaw = readIntList(obj.optJSONArray("board"), total, 0, n) ?: return null

            for (i in 0 until total) {
                if (givens[i] != 0 && givens[i] != solution[i]) return null
            }

            val cages = parseKillerCages(obj.optJSONArray("cages"), total, variant.isKiller) ?: return null

            val notesArr = obj.optJSONArray("notes") ?: return null
            if (notesArr.length() != total) return null
            val notes = MutableList<Set<Int>>(total) { emptySet() }
            for (i in 0 until total) {
                val cellArr = notesArr.optJSONArray(i) ?: return null
                val set = linkedSetOf<Int>()
                for (j in 0 until cellArr.length()) {
                    val v = cellArr.optInt(j, -1)
                    if (v in 1..n) set.add(v)
                }
                notes[i] = set
            }

            // Enforce fixed givens immutability
            val board = boardRaw.toMutableList()
            for (i in 0 until total) {
                if (givens[i] != 0) {
                    board[i] = givens[i]
                    notes[i] = emptySet()
                } else if (board[i] != 0) {
                    notes[i] = emptySet()
                }
            }

            return SudokuSavedSession(
                variant = variant,
                difficulty = difficulty,
                givens = givens,
                solution = solution,
                cages = cages,
                board = board,
                notes = notes,
                elapsedSeconds = obj.optLong("elapsedSeconds", 0L).coerceIn(0L, MAX_ELAPSED_SECONDS),
                hintCount = obj.optInt("hintCount", 0).coerceIn(0, MAX_HINT_COUNT),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class SudokuSavedSection(
    val lastVariant: SudokuVariant = SudokuVariant.CLASSIC_9X9,
    val lastDifficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM,
    // [DEPRECATED 2026-12-17] Reason: Live conflict highlighting is governed by LogicGamesSavedStore.guidedMode (default false). Kept for backward JSON compatibility. Restore if: per-game conflict toggles are ever re-enabled.
    val showConflicts: Boolean = false,
    val showTimer: Boolean = false,
    val highlightSelectedNumber: Boolean = true,
    val slots: Map<String, SudokuSavedSession> = emptyMap()
) {
    fun hasAnyProgress(): Boolean = slots.values.any { it.hasUserProgress() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("lastVariant", lastVariant.name)
        put("lastDifficulty", lastDifficulty.name)
        put("showConflicts", showConflicts)
        put("showTimer", showTimer)
        put("highlightSelectedNumber", highlightSelectedNumber)
        put("slots", JSONObject().apply {
            slots.forEach { (k, v) -> put(k, v.toJson()) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject?): SudokuSavedSection {
            if (obj == null) return SudokuSavedSection()
            val lastVariant = SudokuVariant.entries.firstOrNull { it.name == obj.optString("lastVariant") }
                ?: SudokuVariant.CLASSIC_9X9
            val lastDifficulty = SudokuDifficulty.entries.firstOrNull { it.name == obj.optString("lastDifficulty") }
                ?: SudokuDifficulty.MEDIUM
            val slotsObj = obj.optJSONObject("slots")
            val slots = linkedMapOf<String, SudokuSavedSession>()
            if (slotsObj != null) {
                val keys = slotsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsed = SudokuSavedSession.fromJson(slotsObj.optJSONObject(key))
                    if (parsed != null) {
                        slots[SudokuSavedSession.slotKey(parsed.variant, parsed.difficulty)] = parsed
                    }
                }
            }
            return SudokuSavedSection(
                lastVariant = lastVariant,
                lastDifficulty = lastDifficulty,
                showConflicts = obj.optBoolean("showConflicts", false),
                showTimer = obj.optBoolean("showTimer", false),
                highlightSelectedNumber = obj.optBoolean("highlightSelectedNumber", true),
                slots = slots
            )
        }
    }
}

data class FutoshikiSavedSession(
    val size: Int,
    val givens: List<Int>,
    val solution: List<Int>,
    val hOps: List<InequalityOp>,
    val vOps: List<InequalityOp>,
    val board: List<Int>,
    val elapsedSeconds: Long = 0L,
    val hintCount: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    fun hasUserProgress(): Boolean {
        if (hintCount > 0) return true
        for (i in board.indices) {
            if (board[i] != givens[i]) return true
        }
        return false
    }

    fun toPuzzle(): FutoshikiPuzzle = FutoshikiPuzzle(
        size = size,
        givens = givens.toIntArray(),
        solution = solution.toIntArray(),
        hOps = hOps,
        vOps = vOps
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("size", size)
        put("givens", intListToJson(givens))
        put("solution", intListToJson(solution))
        put("hOps", JSONArray().apply { hOps.forEach { put(it.name) } })
        put("vOps", JSONArray().apply { vOps.forEach { put(it.name) } })
        put("board", intListToJson(board))
        put("elapsedSeconds", elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS))
        put("hintCount", hintCount.coerceIn(0, MAX_HINT_COUNT))
        put("updatedAtMillis", updatedAtMillis.coerceAtLeast(0L))
    }

    companion object {
        fun fromPuzzle(
            puzzle: FutoshikiPuzzle,
            board: List<Int>,
            elapsedSeconds: Long,
            hintCount: Int,
            updatedAtMillis: Long
        ): FutoshikiSavedSession = FutoshikiSavedSession(
            size = puzzle.size,
            givens = puzzle.givens.toList(),
            solution = puzzle.solution.toList(),
            hOps = puzzle.hOps.toList(),
            vOps = puzzle.vOps.toList(),
            board = board.toList(),
            elapsedSeconds = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS),
            hintCount = hintCount.coerceIn(0, MAX_HINT_COUNT),
            updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
        )

        fun fromJson(obj: JSONObject?): FutoshikiSavedSession? {
            if (obj == null) return null
            val size = obj.optInt("size", -1)
            if (size != 4 && size != 5) return null
            val total = size * size
            val givens = readIntList(obj.optJSONArray("givens"), total, 0, size) ?: return null
            val solution = readIntList(obj.optJSONArray("solution"), total, 1, size) ?: return null
            val boardRaw = readIntList(obj.optJSONArray("board"), total, 0, size) ?: return null
            for (i in 0 until total) {
                if (givens[i] != 0 && givens[i] != solution[i]) return null
            }

            val hArr = obj.optJSONArray("hOps") ?: return null
            val vArr = obj.optJSONArray("vOps") ?: return null
            if (hArr.length() != size * (size - 1) || vArr.length() != (size - 1) * size) return null

            val hOps = MutableList(hArr.length()) { idx ->
                InequalityOp.entries.firstOrNull { it.name == hArr.optString(idx) } ?: return null
            }
            val vOps = MutableList(vArr.length()) { idx ->
                InequalityOp.entries.firstOrNull { it.name == vArr.optString(idx) } ?: return null
            }

            val board = boardRaw.toMutableList()
            for (i in 0 until total) {
                if (givens[i] != 0) board[i] = givens[i]
            }

            return FutoshikiSavedSession(
                size = size,
                givens = givens,
                solution = solution,
                hOps = hOps,
                vOps = vOps,
                board = board,
                elapsedSeconds = obj.optLong("elapsedSeconds", 0L).coerceIn(0L, MAX_ELAPSED_SECONDS),
                hintCount = obj.optInt("hintCount", 0).coerceIn(0, MAX_HINT_COUNT),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class FutoshikiSavedSection(
    val lastSize: Int = 4,
    val showConflicts: Boolean = false,
    val slots: Map<Int, FutoshikiSavedSession> = emptyMap()
) {
    fun hasAnyProgress(): Boolean = slots.values.any { it.hasUserProgress() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("lastSize", if (lastSize == 5) 5 else 4)
        put("showConflicts", showConflicts)
        put("slots", JSONObject().apply {
            slots.forEach { (k, v) -> put(k.toString(), v.toJson()) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject?): FutoshikiSavedSection {
            if (obj == null) return FutoshikiSavedSection()
            val lastSize = if (obj.optInt("lastSize", 4) == 5) 5 else 4
            val slotsObj = obj.optJSONObject("slots")
            val slots = linkedMapOf<Int, FutoshikiSavedSession>()
            if (slotsObj != null) {
                val keys = slotsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsed = FutoshikiSavedSession.fromJson(slotsObj.optJSONObject(key))
                    if (parsed != null) slots[parsed.size] = parsed
                }
            }
            return FutoshikiSavedSection(
                lastSize = lastSize,
                showConflicts = obj.optBoolean("showConflicts", false),
                slots = slots
            )
        }
    }
}

data class TakuzuSavedSession(
    val size: Int,
    val givens: List<Int>,
    val solution: List<Int>,
    val board: List<Int>,
    val elapsedSeconds: Long = 0L,
    val hintCount: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    fun hasUserProgress(): Boolean {
        if (hintCount > 0) return true
        for (i in board.indices) {
            if (board[i] != givens[i]) return true
        }
        return false
    }

    fun toPuzzle(): TakuzuPuzzle = TakuzuPuzzle(
        size = size,
        givens = givens.toIntArray(),
        solution = solution.toIntArray()
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("size", size)
        put("givens", intListToJson(givens))
        put("solution", intListToJson(solution))
        put("board", intListToJson(board))
        put("elapsedSeconds", elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS))
        put("hintCount", hintCount.coerceIn(0, MAX_HINT_COUNT))
        put("updatedAtMillis", updatedAtMillis.coerceAtLeast(0L))
    }

    companion object {
        fun fromPuzzle(
            puzzle: TakuzuPuzzle,
            board: List<Int>,
            elapsedSeconds: Long,
            hintCount: Int,
            updatedAtMillis: Long
        ): TakuzuSavedSession = TakuzuSavedSession(
            size = puzzle.size,
            givens = puzzle.givens.toList(),
            solution = puzzle.solution.toList(),
            board = board.toList(),
            elapsedSeconds = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS),
            hintCount = hintCount.coerceIn(0, MAX_HINT_COUNT),
            updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
        )

        fun fromJson(obj: JSONObject?): TakuzuSavedSession? {
            if (obj == null) return null
            val size = obj.optInt("size", -1)
            if (size != 6 && size != 8) return null
            val total = size * size
            val givens = readIntList(obj.optJSONArray("givens"), total, -1, 1) ?: return null
            val solution = readIntList(obj.optJSONArray("solution"), total, 0, 1) ?: return null
            val boardRaw = readIntList(obj.optJSONArray("board"), total, -1, 1) ?: return null
            for (i in 0 until total) {
                if (givens[i] != -1 && givens[i] != solution[i]) return null
            }
            val board = boardRaw.toMutableList()
            for (i in 0 until total) {
                if (givens[i] != -1) board[i] = givens[i]
            }
            return TakuzuSavedSession(
                size = size,
                givens = givens,
                solution = solution,
                board = board,
                elapsedSeconds = obj.optLong("elapsedSeconds", 0L).coerceIn(0L, MAX_ELAPSED_SECONDS),
                hintCount = obj.optInt("hintCount", 0).coerceIn(0, MAX_HINT_COUNT),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class TakuzuSavedSection(
    val lastSize: Int = 6,
    val showConflicts: Boolean = false,
    val slots: Map<Int, TakuzuSavedSession> = emptyMap()
) {
    fun hasAnyProgress(): Boolean = slots.values.any { it.hasUserProgress() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("lastSize", if (lastSize == 8) 8 else 6)
        put("showConflicts", showConflicts)
        put("slots", JSONObject().apply {
            slots.forEach { (k, v) -> put(k.toString(), v.toJson()) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject?): TakuzuSavedSection {
            if (obj == null) return TakuzuSavedSection()
            val lastSize = if (obj.optInt("lastSize", 6) == 8) 8 else 6
            val slotsObj = obj.optJSONObject("slots")
            val slots = linkedMapOf<Int, TakuzuSavedSession>()
            if (slotsObj != null) {
                val keys = slotsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsed = TakuzuSavedSession.fromJson(slotsObj.optJSONObject(key))
                    if (parsed != null) slots[parsed.size] = parsed
                }
            }
            return TakuzuSavedSection(
                lastSize = lastSize,
                showConflicts = obj.optBoolean("showConflicts", false),
                slots = slots
            )
        }
    }
}

data class CalcudokuSavedSession(
    val size: Int,
    val solution: List<Int>,
    val cages: List<CalcudokuCage>,
    val board: List<Int>,
    val elapsedSeconds: Long = 0L,
    val hintCount: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    fun hasUserProgress(): Boolean {
        if (hintCount > 0) return true
        return board.any { it != 0 }
    }

    fun toPuzzle(): CalcudokuPuzzle = CalcudokuPuzzle(
        size = size,
        solution = solution.toIntArray(),
        cages = cages
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("size", size)
        put("solution", intListToJson(solution))
        put("cages", JSONArray().apply {
            cages.forEach { cage ->
                put(JSONObject().apply {
                    put("id", cage.id)
                    put("cells", intArrayToJson(cage.cells))
                    put("op", cage.op.name)
                    put("target", cage.target)
                })
            }
        })
        put("board", intListToJson(board))
        put("elapsedSeconds", elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS))
        put("hintCount", hintCount.coerceIn(0, MAX_HINT_COUNT))
        put("updatedAtMillis", updatedAtMillis.coerceAtLeast(0L))
    }

    companion object {
        fun fromPuzzle(
            puzzle: CalcudokuPuzzle,
            board: List<Int>,
            elapsedSeconds: Long,
            hintCount: Int,
            updatedAtMillis: Long
        ): CalcudokuSavedSession = CalcudokuSavedSession(
            size = puzzle.size,
            solution = puzzle.solution.toList(),
            cages = puzzle.cages,
            board = board.toList(),
            elapsedSeconds = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS),
            hintCount = hintCount.coerceIn(0, MAX_HINT_COUNT),
            updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
        )

        fun fromJson(obj: JSONObject?): CalcudokuSavedSession? {
            if (obj == null) return null
            val size = obj.optInt("size", -1)
            if (size != 4 && size != 5) return null
            val total = size * size
            val solution = readIntList(obj.optJSONArray("solution"), total, 1, size) ?: return null
            val board = readIntList(obj.optJSONArray("board"), total, 0, size) ?: return null

            val cagesArr = obj.optJSONArray("cages") ?: return null
            if (cagesArr.length() == 0) return null
            val seen = BooleanArray(total)
            val cages = mutableListOf<CalcudokuCage>()
            for (i in 0 until cagesArr.length()) {
                val cObj = cagesArr.optJSONObject(i) ?: return null
                val id = cObj.optInt("id", -1)
                val op = CalcOp.entries.firstOrNull { it.name == cObj.optString("op") } ?: return null
                val target = cObj.optInt("target", -1)
                val cellsArr = cObj.optJSONArray("cells") ?: return null
                if (id <= 0 || target < 0 || cellsArr.length() == 0) return null
                if (op == CalcOp.SINGLE && cellsArr.length() != 1) return null
                if ((op == CalcOp.SUB || op == CalcOp.DIV) && cellsArr.length() != 2) return null
                val cells = IntArray(cellsArr.length())
                for (j in 0 until cellsArr.length()) {
                    val cell = cellsArr.optInt(j, -1)
                    if (cell !in 0 until total || seen[cell]) return null
                    seen[cell] = true
                    cells[j] = cell
                }
                cells.sort()
                cages.add(CalcudokuCage(id = id, cells = cells, op = op, target = target))
            }
            if (seen.any { !it }) return null

            return CalcudokuSavedSession(
                size = size,
                solution = solution,
                cages = cages,
                board = board,
                elapsedSeconds = obj.optLong("elapsedSeconds", 0L).coerceIn(0L, MAX_ELAPSED_SECONDS),
                hintCount = obj.optInt("hintCount", 0).coerceIn(0, MAX_HINT_COUNT),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L).coerceAtLeast(0L)
            )
        }
    }
}

data class CalcudokuSavedSection(
    val lastSize: Int = 4,
    val showConflicts: Boolean = false,
    val slots: Map<Int, CalcudokuSavedSession> = emptyMap()
) {
    fun hasAnyProgress(): Boolean = slots.values.any { it.hasUserProgress() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("lastSize", if (lastSize == 5) 5 else 4)
        put("showConflicts", showConflicts)
        put("slots", JSONObject().apply {
            slots.forEach { (k, v) -> put(k.toString(), v.toJson()) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject?): CalcudokuSavedSection {
            if (obj == null) return CalcudokuSavedSection()
            val lastSize = if (obj.optInt("lastSize", 4) == 5) 5 else 4
            val slotsObj = obj.optJSONObject("slots")
            val slots = linkedMapOf<Int, CalcudokuSavedSession>()
            if (slotsObj != null) {
                val keys = slotsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parsed = CalcudokuSavedSession.fromJson(slotsObj.optJSONObject(key))
                    if (parsed != null) slots[parsed.size] = parsed
                }
            }
            return CalcudokuSavedSection(
                lastSize = lastSize,
                showConflicts = obj.optBoolean("showConflicts", false),
                slots = slots
            )
        }
    }
}

data class LogicGamesSavedStore(
    val schemaVersion: Int = LOGIC_GAMES_SCHEMA_VERSION,
    val guidedMode: Boolean = false,
    val sudoku: SudokuSavedSection = SudokuSavedSection(),
    val futoshiki: FutoshikiSavedSection = FutoshikiSavedSection(),
    val takuzu: TakuzuSavedSection = TakuzuSavedSection(),
    val calcudoku: CalcudokuSavedSection = CalcudokuSavedSection()
) {
    fun hasInProgress(activity: BrainLabActivity): Boolean = when (activity) {
        BrainLabActivity.SUDOKU_STUDIO -> sudoku.hasAnyProgress()
        BrainLabActivity.FUTOSHIKI_GRID -> futoshiki.hasAnyProgress()
        BrainLabActivity.TAKUZU_BINARY -> takuzu.hasAnyProgress()
        BrainLabActivity.CALCUDOKU_GRID -> calcudoku.hasAnyProgress()
        else -> false
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", LOGIC_GAMES_SCHEMA_VERSION)
        put("guidedMode", guidedMode)
        put("sudoku", sudoku.toJson())
        put("futoshiki", futoshiki.toJson())
        put("takuzu", takuzu.toJson())
        put("calcudoku", calcudoku.toJson())
    }

    companion object {
        fun fromJsonString(raw: String?): LogicGamesSavedStore {
            if (raw.isNullOrBlank()) return LogicGamesSavedStore()
            return runCatching { fromJson(JSONObject(raw)) }.getOrDefault(LogicGamesSavedStore())
        }

        fun fromJson(obj: JSONObject?): LogicGamesSavedStore {
            if (obj == null) return LogicGamesSavedStore()
            if (obj.optInt("schemaVersion", -1) != LOGIC_GAMES_SCHEMA_VERSION) {
                return LogicGamesSavedStore()
            }
            return LogicGamesSavedStore(
                schemaVersion = LOGIC_GAMES_SCHEMA_VERSION,
                guidedMode = obj.optBoolean("guidedMode", false),
                sudoku = SudokuSavedSection.fromJson(obj.optJSONObject("sudoku")),
                futoshiki = FutoshikiSavedSection.fromJson(obj.optJSONObject("futoshiki")),
                takuzu = TakuzuSavedSection.fromJson(obj.optJSONObject("takuzu")),
                calcudoku = CalcudokuSavedSection.fromJson(obj.optJSONObject("calcudoku"))
            )
        }
    }
}

private fun intListToJson(values: List<Int>): JSONArray = JSONArray().apply {
    values.forEach { put(it) }
}

private fun intArrayToJson(values: IntArray): JSONArray = JSONArray().apply {
    values.forEach { put(it) }
}

private fun readIntList(arr: JSONArray?, expectedLen: Int, minVal: Int, maxVal: Int): List<Int>? {
    if (arr == null || arr.length() != expectedLen) return null
    val list = ArrayList<Int>(expectedLen)
    for (i in 0 until expectedLen) {
        val raw = arr.opt(i)
        if (raw !is Number) return null
        val d = raw.toDouble()
        if (d % 1.0 != 0.0) return null
        val v = raw.toInt()
        if (v < minVal || v > maxVal) return null
        list.add(v)
    }
    return list
}

private fun parseKillerCages(arr: JSONArray?, totalCells: Int, isKiller: Boolean): List<KillerCage>? {
    if (!isKiller) return emptyList()
    if (arr == null || arr.length() == 0) return null
    val seen = BooleanArray(totalCells)
    val cages = mutableListOf<KillerCage>()
    for (i in 0 until arr.length()) {
        val cObj = arr.optJSONObject(i) ?: return null
        val id = cObj.optInt("id", -1)
        val targetSum = cObj.optInt("targetSum", -1)
        val cellsArr = cObj.optJSONArray("cells") ?: return null
        if (id <= 0 || targetSum <= 0 || cellsArr.length() == 0) return null
        val cells = IntArray(cellsArr.length())
        for (j in 0 until cellsArr.length()) {
            val cell = cellsArr.optInt(j, -1)
            if (cell !in 0 until totalCells || seen[cell]) return null
            seen[cell] = true
            cells[j] = cell
        }
        cells.sort()
        cages.add(KillerCage(id = id, cells = cells, targetSum = targetSum))
    }
    if (seen.any { !it }) return null
    return cages
}
