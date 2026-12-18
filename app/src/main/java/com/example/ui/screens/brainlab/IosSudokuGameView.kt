package com.example.ui.screens.brainlab

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.BrainLabStats
import com.example.model.SudokuSavedSection
import com.example.model.SudokuSavedSession
import com.example.ui.theme.ExamTheme
import com.example.util.SudokuDifficulty
import com.example.util.SudokuPuzzle
import com.example.util.SudokuPuzzleEngine
import com.example.util.SudokuVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class SudokuMoveSnapshot(
    val board: IntArray,
    val notes: List<Set<Int>>
)

@Composable
internal fun <T> IosLogicSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val colors = ExamTheme.colors
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceVariant.copy(alpha = 0.72f))
        .padding(2.5.dp)
        .let { if (scrollable) it.horizontalScroll(rememberScrollState()) else it }

    Row(
        modifier = modifier.then(rowModifier),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (id, label) ->
            val isSelected = id == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (colors.isDark) colors.surfaceElevated else colors.surface
                } else {
                    Color.Transparent
                },
                label = "iosSegBg"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .then(if (scrollable) Modifier else Modifier.weight(1f))
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor, RoundedCornerShape(8.dp))
                    .clickable(role = Role.Tab) { onSelect(id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.inkBold else colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun IosSudokuGameView(
    stats: BrainLabStats,
    guidedMode: Boolean = false,
    savedSection: SudokuSavedSection = SudokuSavedSection(),
    onUpdateSavedSection: ((SudokuSavedSection) -> SudokuSavedSection) -> Unit = {},
    onRecordSudokuSolved: (activeSeconds: Long) -> Unit
) {
    val colors = ExamTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestSavedSection by rememberUpdatedState(savedSection)
    val latestUpdateSavedSection by rememberUpdatedState(onUpdateSavedSection)

    val showTimer = savedSection.showTimer
    val highlightSelectedNumber = savedSection.highlightSelectedNumber

    var variant by remember { mutableStateOf(savedSection.lastVariant) }
    var difficulty by remember { mutableStateOf(savedSection.lastDifficulty) }
    var forceNewTrigger by remember { mutableIntStateOf(0) }
    var handledForceNewTrigger by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf<SudokuPuzzle?>(null) }

    val board = remember { mutableStateListOf<Int>() }
    val notes = remember { mutableStateListOf<Set<Int>>() }
    val undoStack = remember { mutableStateListOf<SudokuMoveSnapshot>() }

    var selectedCell by remember { mutableIntStateOf(-1) }
    var noteMode by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isSolved by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isHintMistakeBanner by remember { mutableStateOf(false) }
    var hintCount by remember { mutableIntStateOf(0) }
    var hintMistakeCells by remember { mutableStateOf<Set<Int>>(emptySet()) }

    fun persistSession(
        targetPuzzle: SudokuPuzzle,
        targetBoard: List<Int>,
        targetNotes: List<Set<Int>>,
        targetElapsed: Long,
        targetHints: Int
    ) {
        val slotKey = SudokuSavedSession.slotKey(targetPuzzle.variant, targetPuzzle.difficulty)
        val session = SudokuSavedSession.fromPuzzle(
            puzzle = targetPuzzle,
            board = targetBoard,
            notes = targetNotes,
            elapsedSeconds = targetElapsed,
            hintCount = targetHints,
            updatedAtMillis = System.currentTimeMillis()
        )
        latestUpdateSavedSection { sec ->
            sec.copy(
                lastVariant = targetPuzzle.variant,
                lastDifficulty = targetPuzzle.difficulty,
                slots = sec.slots + (slotKey to session)
            )
        }
    }

    fun clearSavedSlot(targetVariant: SudokuVariant, targetDifficulty: SudokuDifficulty) {
        val slotKey = SudokuSavedSession.slotKey(targetVariant, targetDifficulty)
        latestUpdateSavedSection { sec ->
            if (slotKey !in sec.slots) sec else sec.copy(slots = sec.slots - slotKey)
        }
    }

    fun flushActiveSession() {
        val active = puzzle ?: return
        if (isSolved) return
        val expectedCells = active.size * active.size
        if (board.size != expectedCells || notes.size != expectedCells) return
        persistSession(
            targetPuzzle = active,
            targetBoard = board.toList(),
            targetNotes = notes.map { it.toSet() },
            targetElapsed = elapsedSeconds,
            targetHints = hintCount
        )
    }

    val latestFlush by rememberUpdatedState { flushActiveSession() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                latestFlush()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestFlush()
        }
    }

    LaunchedEffect(variant, difficulty, forceNewTrigger) {
        val forceNew = forceNewTrigger != handledForceNewTrigger
        if (forceNew) {
            handledForceNewTrigger = forceNewTrigger
        }
        isSolved = false
        selectedCell = -1
        undoStack.clear()
        isHintMistakeBanner = false
        hintMistakeCells = emptySet()

        val slotKey = SudokuSavedSession.slotKey(variant, difficulty)
        val existing = if (!forceNew) latestSavedSection.slots[slotKey] else null
        if (existing != null) {
            val restored = existing.toPuzzle()
            puzzle = restored
            board.clear()
            board.addAll(existing.board)
            notes.clear()
            notes.addAll(existing.notes)
            elapsedSeconds = existing.elapsedSeconds
            hintCount = existing.hintCount
            statusBanner = if (existing.hasUserProgress()) "Resumed your saved puzzle." else null
        } else {
            puzzle = null
            statusBanner = null
            hintCount = 0
            elapsedSeconds = 0L
            val generated = withContext(Dispatchers.Default) {
                SudokuPuzzleEngine.generatePuzzle(variant, difficulty)
            }
            puzzle = generated
            val initialBoard = generated.givens.toList()
            val initialNotes = List(generated.size * generated.size) { emptySet<Int>() }
            board.clear()
            board.addAll(initialBoard)
            notes.clear()
            notes.addAll(initialNotes)
            persistSession(
                targetPuzzle = generated,
                targetBoard = initialBoard,
                targetNotes = initialNotes,
                targetElapsed = 0L,
                targetHints = 0
            )
        }
    }

    LaunchedEffect(puzzle, isSolved) {
        if (puzzle == null || isSolved) return@LaunchedEffect
        while (!isSolved) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val currentPuzzle = puzzle
    val boardArray = remember(board.toList()) { board.toIntArray() }
    val conflicts = remember(boardArray, currentPuzzle, guidedMode) {
        if (currentPuzzle == null || !guidedMode) emptySet()
        else SudokuPuzzleEngine.findConflicts(boardArray, currentPuzzle)
    }

    fun pushUndo() {
        undoStack.add(
            SudokuMoveSnapshot(
                board = board.toIntArray(),
                notes = notes.map { it.toSet() }
            )
        )
        if (undoStack.size > 40) undoStack.removeAt(0)
    }

    fun applyDigit(digit: Int) {
        val activePuzzle = currentPuzzle ?: return
        if (isSolved || selectedCell !in board.indices) return
        if (activePuzzle.givens[selectedCell] != 0) return

        pushUndo()
        statusBanner = null
        isHintMistakeBanner = false
        if (selectedCell in hintMistakeCells) {
            hintMistakeCells = hintMistakeCells - selectedCell
        }

        if (noteMode && digit > 0) {
            val nextNotes = notes[selectedCell].toMutableSet()
            if (digit in nextNotes) nextNotes.remove(digit) else nextNotes.add(digit)
            notes[selectedCell] = nextNotes
            board[selectedCell] = 0
            persistSession(
                targetPuzzle = activePuzzle,
                targetBoard = board.toList(),
                targetNotes = notes.map { it.toSet() },
                targetElapsed = elapsedSeconds,
                targetHints = hintCount
            )
            return
        }

        board[selectedCell] = digit
        notes[selectedCell] = emptySet()

        if (digit > 0) {
            val n = activePuzzle.size
            val r = selectedCell / n
            val c = selectedCell % n
            val br = (r / activePuzzle.boxRows) * activePuzzle.boxRows
            val bc = (c / activePuzzle.boxCols) * activePuzzle.boxCols
            for (k in 0 until n) {
                val rIdx = r * n + k
                val cIdx = k * n + c
                if (digit in notes[rIdx]) notes[rIdx] = notes[rIdx] - digit
                if (digit in notes[cIdx]) notes[cIdx] = notes[cIdx] - digit
            }
            for (dr in 0 until activePuzzle.boxRows) {
                for (dc in 0 until activePuzzle.boxCols) {
                    val bIdx = (br + dr) * n + (bc + dc)
                    if (digit in notes[bIdx]) notes[bIdx] = notes[bIdx] - digit
                }
            }
        }

        val updated = board.toIntArray()
        if (SudokuPuzzleEngine.isSolvedCorrectly(updated, activePuzzle)) {
            isSolved = true
            hintMistakeCells = emptySet()
            statusBanner = "Solved cleanly in ${elapsedSeconds / 60}:${"%02d".format(elapsedSeconds % 60)}."
            clearSavedSlot(activePuzzle.variant, activePuzzle.difficulty)
            onRecordSudokuSolved(elapsedSeconds.coerceIn(5L, 3600L))
        } else {
            persistSession(
                targetPuzzle = activePuzzle,
                targetBoard = board.toList(),
                targetNotes = notes.map { it.toSet() },
                targetElapsed = elapsedSeconds,
                targetHints = hintCount
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // [DEPRECATED 2026-12-16] Reason: Nested top IosInsetGroupCard + explanatory subtitle + pill badge added unnecessary chrome/filling over a native iOS puzzle layout. Restore if: full card header is desired.
        // IosInsetGroupCard(modifier = Modifier.widthIn(max = 580.dp), contentPadding = PaddingValues(14.dp)) { ... }
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IosLogicSegmentedBar(
                options = SudokuVariant.entries.map { it to it.shortTitle },
                selected = variant,
                onSelect = { next ->
                    if (next != variant) {
                        flushActiveSession()
                        variant = next
                        latestUpdateSavedSection { it.copy(lastVariant = next) }
                    }
                },
                scrollable = true,
                modifier = Modifier.testTag("sudoku_variant_selector")
            )
            IosLogicSegmentedBar(
                options = SudokuDifficulty.entries.map { it to it.label },
                selected = difficulty,
                onSelect = { next ->
                    if (next != difficulty) {
                        flushActiveSession()
                        difficulty = next
                        latestUpdateSavedSection { it.copy(lastDifficulty = next) }
                    }
                },
                scrollable = true,
                modifier = Modifier.testTag("sudoku_difficulty_selector")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${variant.title} · ${difficulty.fullTitle}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                )
                val metaParts = buildList {
                    if (showTimer) add("${elapsedSeconds / 60}:${"%02d".format(elapsedSeconds % 60)}")
                    add(if (hintCount == 1) "1 hint" else "$hintCount hints")
                    add("${stats.sudokuSolved} solved")
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("sudoku_meta_summary")
                )
            }
        }

        // Board Surface
        if (currentPuzzle == null) {
            Box(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Generating puzzle…", fontSize = 14.sp, color = colors.inkMuted)
            }
        } else {
            val n = currentPuzzle.size
            val selectedVal = if (selectedCell in board.indices) board[selectedCell] else 0
            val cageMap = currentPuzzle.cageIndexByCell

            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val boardContainerColor = if (colors.isDark) colors.surfaceElevated else colors.surface
            val strongBorderColor = colors.inkBold.copy(alpha = 0.55f)
            val hairlineColor = colors.border.copy(alpha = 0.55f)
            val cageDashColor = colors.teal.copy(alpha = 0.65f)

            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(boardContainerColor)
                    .border(1.2.dp, strongBorderColor, RoundedCornerShape(14.dp))
                    .padding(2.dp)
            ) {
                val cellDp = (maxWidth.value - 4f) / n
                val digitSp = ((cellDp * if (n == 9) 0.52f else 0.48f) / fontScale).coerceIn(13f, 22f).sp
                val noteSp = ((cellDp * 0.23f) / fontScale).coerceIn(6.5f, 10f).sp
                val cageSp = ((cellDp * 0.22f) / fontScale).coerceIn(7f, 10f).sp

                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until n) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0 until n) {
                                val idx = r * n + c
                                val value = board[idx]
                                val isGiven = currentPuzzle.givens[idx] != 0
                                val isSelected = idx == selectedCell
                                val isConflict = idx in conflicts
                                val isHintMistake = idx in hintMistakeCells
                                val isDiagonalCell = currentPuzzle.isDiagonal && (r == c || r + c == n - 1)
                                val isMatchingDigit = highlightSelectedNumber && selectedVal > 0 && value == selectedVal && !isSelected

                                val cageIdx = cageMap[idx]
                                val cage = if (cageIdx >= 0) currentPuzzle.cages[cageIdx] else null
                                val showCageSum = cage != null && cage.cells.firstOrNull() == idx

                                // [DEPRECATED 2026-12-16] Reason: Multi-tone cell fills on givens, peers, and diagonals created visual clutter. Native iOS board keeps empty/given cells crisp and unfilled. Restore if: peer row/col shading is wanted.
                                // val cellBg = when { isSolved -> colors.tealLight.copy(alpha = 0.55f); isSelected -> colors.teal.copy(alpha = 0.24f); isConflict -> colors.red.copy(alpha = 0.16f); isMatchingDigit -> colors.teal.copy(alpha = 0.15f); isPeer -> colors.surfaceVariant.copy(alpha = 0.85f); isDiagonalCell -> colors.tealLight.copy(alpha = 0.35f); isGiven -> colors.surfaceVariant.copy(alpha = 0.45f); else -> Color.Transparent }
                                val cellBg = when {
                                    isSolved -> colors.teal.copy(alpha = 0.12f)
                                    isHintMistake || isConflict -> colors.red.copy(alpha = 0.15f)
                                    isSelected -> colors.teal.copy(alpha = 0.18f)
                                    isMatchingDigit -> colors.teal.copy(alpha = 0.08f)
                                    else -> Color.Transparent
                                }

                                val rightThick = c < n - 1 && (c + 1) % currentPuzzle.boxCols == 0
                                val bottomThick = r < n - 1 && (r + 1) % currentPuzzle.boxRows == 0
                                val cageTopEdge = cageIdx >= 0 && (r == 0 || cageMap[(r - 1) * n + c] != cageIdx)
                                val cageBottomEdge = cageIdx >= 0 && (r == n - 1 || cageMap[(r + 1) * n + c] != cageIdx)
                                val cageLeftEdge = cageIdx >= 0 && (c == 0 || cageMap[r * n + (c - 1)] != cageIdx)
                                val cageRightEdge = cageIdx >= 0 && (c == n - 1 || cageMap[r * n + (c + 1)] != cageIdx)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(cellBg)
                                        .drawBehind {
                                            if (isDiagonalCell && !isSelected && !isSolved) {
                                                val dotR = 1.6.dp.toPx()
                                                drawCircle(
                                                    color = colors.teal.copy(alpha = 0.35f),
                                                    radius = dotR,
                                                    center = Offset(size.width - dotR * 2.4f, dotR * 2.4f)
                                                )
                                            }
                                            if (c < n - 1) {
                                                drawLine(
                                                    color = if (rightThick) strongBorderColor else hairlineColor,
                                                    start = Offset(size.width, 0f),
                                                    end = Offset(size.width, size.height),
                                                    strokeWidth = (if (rightThick) 1.5.dp else 0.5.dp).toPx()
                                                )
                                            }
                                            if (r < n - 1) {
                                                drawLine(
                                                    color = if (bottomThick) strongBorderColor else hairlineColor,
                                                    start = Offset(0f, size.height),
                                                    end = Offset(size.width, size.height),
                                                    strokeWidth = (if (bottomThick) 1.5.dp else 0.5.dp).toPx()
                                                )
                                            }
                                            if (cageIdx >= 0) {
                                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                                                val inset = 2.5.dp.toPx()
                                                val strokePx = 1.dp.toPx()
                                                if (cageTopEdge) drawLine(cageDashColor, Offset(inset, inset), Offset(size.width - inset, inset), strokePx, pathEffect = dashEffect)
                                                if (cageBottomEdge) drawLine(cageDashColor, Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset), strokePx, pathEffect = dashEffect)
                                                if (cageLeftEdge) drawLine(cageDashColor, Offset(inset, inset), Offset(inset, size.height - inset), strokePx, pathEffect = dashEffect)
                                                if (cageRightEdge) drawLine(cageDashColor, Offset(size.width - inset, inset), Offset(size.width - inset, size.height - inset), strokePx, pathEffect = dashEffect)
                                            }
                                        }
                                        .clickable(enabled = !isSolved) { selectedCell = idx }
                                        .semantics {
                                            contentDescription = "Row ${r + 1} Column ${c + 1}" +
                                                (if (value > 0) ", value $value" else ", empty") +
                                                if (isConflict) ", conflict" else ""
                                        }
                                        .testTag("sudoku_cell_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (showCageSum) {
                                        Text(
                                            text = cage.targetSum.toString(),
                                            fontSize = cageSp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 3.dp, top = 1.dp)
                                        )
                                    }

                                    if (value != 0) {
                                        Text(
                                            text = value.toString(),
                                            fontSize = digitSp,
                                            fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isHintMistake || isConflict -> colors.red
                                                isGiven -> colors.inkBold
                                                else -> colors.tealDark
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else {
                                        val cellNotes = notes.getOrNull(idx).orEmpty()
                                        if (cellNotes.isNotEmpty()) {
                                            val colsPerNoteRow = if (n <= 4) 2 else 3
                                            val rowsCount = (n + colsPerNoteRow - 1) / colsPerNoteRow
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(3.dp),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                for (nr in 0 until rowsCount) {
                                                    Row(modifier = Modifier.fillMaxWidth()) {
                                                        for (nc in 0 until colsPerNoteRow) {
                                                            val candidate = nr * colsPerNoteRow + nc + 1
                                                            Box(
                                                                modifier = Modifier.weight(1f),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (candidate <= n && candidate in cellNotes) {
                                                                    Text(
                                                                        text = candidate.toString(),
                                                                        fontSize = noteSp,
                                                                        lineHeight = noteSp,
                                                                        color = colors.inkMuted
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fixed-height status slot prevents Action Strip & Keypad from jumping when hints, errors, resume, or solved banners appear
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSolved || statusBanner != null) {
                    val isErrorNote = !isSolved && isHintMistakeBanner
                    val pillBg = if (isErrorNote) colors.red.copy(alpha = 0.08f) else colors.teal.copy(alpha = 0.10f)
                    val pillTint = if (isErrorNote) colors.red else colors.tealDark
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pillBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isErrorNote) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = pillTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusBanner ?: "Puzzle solved!",
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.inkBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("sudoku_status_banner")
                            )
                        }
                    }
                }
            }

            // Minimal iOS Action Strip: Undo, Notes, Erase, Hint (with count), New
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    label = "Undo",
                    enabled = undoStack.isNotEmpty() && !isSolved,
                    onClick = {
                        val snap = undoStack.removeAt(undoStack.lastIndex)
                        board.clear()
                        board.addAll(snap.board.toList())
                        notes.clear()
                        notes.addAll(snap.notes)
                        hintMistakeCells = emptySet()
                        statusBanner = null
                        isHintMistakeBanner = false
                        persistSession(
                            targetPuzzle = currentPuzzle,
                            targetBoard = board.toList(),
                            targetNotes = notes.map { it.toSet() },
                            targetElapsed = elapsedSeconds,
                            targetHints = hintCount
                        )
                    }
                )
                IosActionChipButton(
                    icon = Icons.Default.Edit,
                    label = if (noteMode) "Notes On" else "Notes",
                    active = noteMode,
                    enabled = !isSolved,
                    onClick = { noteMode = !noteMode }
                )
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    label = "Erase",
                    enabled = !isSolved && selectedCell in board.indices && currentPuzzle.givens[selectedCell] == 0,
                    onClick = { applyDigit(0) }
                )
                IosActionChipButton(
                    icon = Icons.Default.Lightbulb,
                    label = if (hintCount > 0) "Hint · $hintCount" else "Hint",
                    enabled = !isSolved,
                    modifier = Modifier.testTag("sudoku_hint_btn"),
                    onClick = {
                        // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled board[targetIdx] = solution[targetIdx], bypassing memory-building deduction and hiding mistakes. Restore if: auto-solve hint is ever requested.
                        // board[targetIdx] = currentPuzzle.solution[targetIdx]
                        val res = LogicPuzzleHintHelper.inspectSudoku(
                            board = board.toIntArray(),
                            puzzle = currentPuzzle,
                            selectedCell = selectedCell
                        )
                        if (res.countAsHintClick) {
                            hintCount++
                            persistSession(
                                targetPuzzle = currentPuzzle,
                                targetBoard = board.toList(),
                                targetNotes = notes.map { it.toSet() },
                                targetElapsed = elapsedSeconds,
                                targetHints = hintCount
                            )
                        }
                        if (res.focusIndex >= 0) selectedCell = res.focusIndex
                        hintMistakeCells = res.mistakeIndices
                        isHintMistakeBanner = res.isMistake
                        statusBanner = res.message
                    }
                )
                IosActionChipButton(
                    icon = Icons.Default.Refresh,
                    label = "New",
                    active = true,
                    modifier = Modifier.testTag("sudoku_new_btn"),
                    onClick = { forceNewTrigger++ }
                )
            }

            // Clean iOS Numeric Keypad (48dp+ touch targets, no heavy fills)
            if (!isSolved) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                ) {
                    for (num in 1..n) {
                        val countPlaced = board.count { it == num }
                        val complete = countPlaced >= n
                        Surface(
                            onClick = { applyDigit(num) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (complete) Color.Transparent
                            else if (colors.isDark) colors.surfaceElevated else colors.surface,
                            border = BorderStroke(0.6.dp, colors.border.copy(alpha = if (complete) 0.35f else 0.7f)),
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .heightIn(min = 48.dp)
                                .testTag("sudoku_pad_$num")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = num.toString(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (complete) colors.inkMuted.copy(alpha = 0.55f) else colors.inkBold
                                )
                                Text(
                                    text = (n - countPlaced).coerceAtLeast(0).toString(),
                                    fontSize = 9.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }

            // [DEPRECATED 2026-12-17] Reason: Moved Guided Mode (replaces Highlight Conflicts), Highlight Selected Number, and Elapsed Timer toggles into BrainLabIosPreferencesSheet to declutter gameplay. Restore if: inline toggle card below keypad is requested again.
            /*
            IosInsetGroupCard(modifier = Modifier.widthIn(max = 560.dp)) {
                Highlight Conflicts / Highlight Selected Number / Elapsed Timer switches
            }
            */
        }
    }
}

@Composable
internal fun IosActionChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = when {
            active -> colors.teal.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> colors.inkMuted.copy(alpha = 0.4f)
                    active -> colors.tealDark
                    else -> colors.teal
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    !enabled -> colors.inkMuted.copy(alpha = 0.4f)
                    active -> colors.tealDark
                    else -> colors.inkBold
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
