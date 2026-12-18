package com.example.ui.screens.brainlab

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.example.model.CalcudokuSavedSection
import com.example.model.CalcudokuSavedSession
import com.example.model.FutoshikiSavedSection
import com.example.model.FutoshikiSavedSession
import com.example.model.TakuzuSavedSection
import com.example.model.TakuzuSavedSession
import com.example.ui.theme.ExamTheme
import com.example.util.CalcudokuPuzzle
import com.example.util.FutoshikiPuzzle
import com.example.util.InequalityOp
import com.example.util.RelatedLogicGamesEngine
import com.example.util.TakuzuPuzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// =========================================================================
// 1. Futoshiki (Inequality Grid: 4x4 & 5x5)
// =========================================================================

@Composable
fun IosFutoshikiGameView(
    stats: BrainLabStats,
    guidedMode: Boolean = false,
    savedSection: FutoshikiSavedSection = FutoshikiSavedSection(),
    onUpdateSavedSection: ((FutoshikiSavedSection) -> FutoshikiSavedSection) -> Unit = {},
    onRecordSolved: (activeSeconds: Long) -> Unit
) {
    val colors = ExamTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestSavedSection by rememberUpdatedState(savedSection)
    val latestUpdateSavedSection by rememberUpdatedState(onUpdateSavedSection)

    var gridSize by remember { mutableIntStateOf(savedSection.lastSize) }
    var forceNewTrigger by remember { mutableIntStateOf(0) }
    var handledForceNewTrigger by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf<FutoshikiPuzzle?>(null) }
    val board = remember { mutableStateListOf<Int>() }
    val undoStack = remember { mutableStateListOf<IntArray>() }
    var selectedCell by remember { mutableIntStateOf(-1) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isSolved by remember { mutableStateOf(false) }
    var hintCount by remember { mutableIntStateOf(0) }
    var hintMistakeCells by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isHintMistakeBanner by remember { mutableStateOf(false) }

    fun persistSession(targetPuzzle: FutoshikiPuzzle, targetBoard: List<Int>, targetElapsed: Long, targetHints: Int) {
        val session = FutoshikiSavedSession.fromPuzzle(
            puzzle = targetPuzzle,
            board = targetBoard,
            elapsedSeconds = targetElapsed,
            hintCount = targetHints,
            updatedAtMillis = System.currentTimeMillis()
        )
        latestUpdateSavedSection { sec ->
            sec.copy(
                lastSize = targetPuzzle.size,
                slots = sec.slots + (targetPuzzle.size to session)
            )
        }
    }

    fun clearSavedSlot(size: Int) {
        latestUpdateSavedSection { sec ->
            if (size !in sec.slots) sec else sec.copy(slots = sec.slots - size)
        }
    }

    fun flushActiveSession() {
        val active = puzzle ?: return
        if (isSolved || board.size != active.size * active.size) return
        persistSession(active, board.toList(), elapsedSeconds, hintCount)
    }

    val latestFlush by rememberUpdatedState { flushActiveSession() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) latestFlush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestFlush()
        }
    }

    LaunchedEffect(gridSize, forceNewTrigger) {
        val forceNew = forceNewTrigger != handledForceNewTrigger
        if (forceNew) handledForceNewTrigger = forceNewTrigger
        isSolved = false
        selectedCell = -1
        undoStack.clear()
        hintMistakeCells = emptySet()
        isHintMistakeBanner = false

        val existing = if (!forceNew) latestSavedSection.slots[gridSize] else null
        if (existing != null) {
            val restored = existing.toPuzzle()
            puzzle = restored
            board.clear()
            board.addAll(existing.board)
            elapsedSeconds = existing.elapsedSeconds
            hintCount = existing.hintCount
            statusBanner = if (existing.hasUserProgress()) "Resumed your saved Futoshiki grid." else null
        } else {
            puzzle = null
            statusBanner = null
            hintCount = 0
            elapsedSeconds = 0L
            val generated = withContext(Dispatchers.Default) {
                RelatedLogicGamesEngine.generateFutoshikiPuzzle(gridSize)
            }
            puzzle = generated
            val initialBoard = generated.givens.toList()
            board.clear()
            board.addAll(initialBoard)
            persistSession(generated, initialBoard, 0L, 0)
        }
    }

    LaunchedEffect(puzzle, isSolved) {
        if (puzzle == null || isSolved) return@LaunchedEffect
        while (!isSolved) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val cur = puzzle
    val boardArr = remember(board.toList()) { board.toIntArray() }
    val conflicts = remember(boardArr, cur, guidedMode) {
        if (cur == null || !guidedMode) emptySet()
        else RelatedLogicGamesEngine.findFutoshikiConflicts(boardArr, cur)
    }

    fun placeValue(v: Int) {
        val active = cur ?: return
        if (isSolved || selectedCell !in board.indices || active.givens[selectedCell] != 0) return
        undoStack.add(board.toIntArray())
        board[selectedCell] = v
        statusBanner = null
        isHintMistakeBanner = false
        if (selectedCell in hintMistakeCells) {
            hintMistakeCells = hintMistakeCells - selectedCell
        }
        if (RelatedLogicGamesEngine.isFutoshikiSolved(board.toIntArray(), active)) {
            isSolved = true
            hintMistakeCells = emptySet()
            clearSavedSlot(active.size)
            onRecordSolved(elapsedSeconds.coerceIn(5L, 3600L))
        } else {
            persistSession(active, board.toList(), elapsedSeconds, hintCount)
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
        // [DEPRECATED 2026-12-16] Reason: Removed bulky top IosInsetGroupCard & filler subtitle to match clean native iOS layout. Restore if: card header is preferred.
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IosLogicSegmentedBar(
                options = listOf(4 to "4×4 Quick", 5 to "5×5 Classic"),
                selected = gridSize,
                onSelect = { next ->
                    if (next != gridSize) {
                        flushActiveSession()
                        gridSize = next
                        latestUpdateSavedSection { it.copy(lastSize = next) }
                    }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Futoshiki", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
                val hintLabel = if (hintCount == 1) "1 hint" else "$hintCount hints"
                Text("$hintLabel · ${stats.relatedLogicSolved} solved", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
            }
        }

        if (cur != null) {
            val n = cur.size
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 390.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (colors.isDark) colors.surfaceElevated else colors.surface)
                    .border(0.8.dp, colors.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                val cellDp = (maxWidth.value - 20f) / n
                val digitSp = ((cellDp * 0.44f) / fontScale).coerceIn(14f, 22f).sp
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until n) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until n) {
                                val idx = r * n + c
                                val value = board[idx]
                                val isGiven = cur.givens[idx] != 0
                                val isSelected = idx == selectedCell
                                val isConflict = idx in conflicts
                                val isHintMistake = idx in hintMistakeCells
                                // [DEPRECATED 2026-12-16] Reason: Removed background fills on given cells so native iOS board remains crisp.
                                val bg = when {
                                    isSolved -> colors.teal.copy(alpha = 0.12f)
                                    isHintMistake || isConflict -> colors.red.copy(alpha = 0.15f)
                                    isSelected -> colors.teal.copy(alpha = 0.18f)
                                    else -> Color.Transparent
                                }
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = bg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 0.7.dp,
                                        color = when {
                                            isSelected -> colors.teal
                                            isHintMistake || isConflict -> colors.red.copy(alpha = 0.6f)
                                            else -> colors.border.copy(alpha = 0.7f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(enabled = !isSolved) { selectedCell = idx }
                                        .semantics {
                                            contentDescription = "Row ${r + 1} Column ${c + 1}" +
                                                (if (value > 0) ", value $value" else ", empty") +
                                                if (isConflict) ", conflict" else ""
                                        }
                                        .testTag("futoshiki_cell_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (value != 0) {
                                            Text(
                                                text = value.toString(),
                                                fontSize = digitSp,
                                                fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isHintMistake || isConflict -> colors.red
                                                    isGiven -> colors.inkBold
                                                    else -> colors.tealDark
                                                }
                                            )
                                        }
                                    }
                                }
                                if (c < n - 1) {
                                    val hOp = cur.hOps[r * (n - 1) + c]
                                    Box(modifier = Modifier.width(18.dp), contentAlignment = Alignment.Center) {
                                        if (hOp != InequalityOp.NONE) {
                                            Text(
                                                text = if (hOp == InequalityOp.LESS) "<" else ">",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.amber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (r < n - 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (c in 0 until n) {
                                    val vOp = cur.vOps[r * n + c]
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        if (vOp != InequalityOp.NONE) {
                                            Text(
                                                text = if (vOp == InequalityOp.LESS) "∧" else "∨",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.amber
                                            )
                                        }
                                    }
                                    if (c < n - 1) Spacer(modifier = Modifier.width(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            LogicStatusBanner(
                message = if (isSolved) "Futoshiki solved!" else statusBanner,
                isError = !isSolved && isHintMistakeBanner
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    label = "Undo",
                    enabled = undoStack.isNotEmpty() && !isSolved,
                    onClick = {
                        val prev = undoStack.removeAt(undoStack.lastIndex)
                        board.clear()
                        board.addAll(prev.toList())
                        hintMistakeCells = emptySet()
                        statusBanner = null
                        isHintMistakeBanner = false
                        persistSession(cur, board.toList(), elapsedSeconds, hintCount)
                    }
                )
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    label = "Erase",
                    enabled = !isSolved && selectedCell in board.indices && cur.givens[selectedCell] == 0,
                    onClick = { placeValue(0) }
                )
                IosActionChipButton(
                    icon = Icons.Default.Lightbulb,
                    label = if (hintCount > 0) "Hint · $hintCount" else "Hint",
                    enabled = !isSolved,
                    modifier = Modifier.testTag("futoshiki_hint_btn"),
                    onClick = {
                        // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled cur.solution[idx] instead of pointing out mistakes and counting clicks.
                        val res = LogicPuzzleHintHelper.inspectFutoshiki(board.toIntArray(), cur, selectedCell)
                        if (res.countAsHintClick) {
                            hintCount++
                            persistSession(cur, board.toList(), elapsedSeconds, hintCount)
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
                    onClick = { forceNewTrigger++ }
                )
            }

            if (!isSolved) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (num in 1..n) {
                        Surface(
                            onClick = { placeValue(num) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (colors.isDark) colors.surfaceElevated else colors.surface,
                            border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.7f)),
                            modifier = Modifier.size(width = 50.dp, height = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(num.toString(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            }
                        }
                    }
                }
            }

            // [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline per-game toggle card is wanted.
        }
    }
}

// =========================================================================
// 2. Takuzu / Binairo (6x6 & 8x8 Binary Logic Grid)
// =========================================================================

@Composable
fun IosTakuzuGameView(
    stats: BrainLabStats,
    guidedMode: Boolean = false,
    savedSection: TakuzuSavedSection = TakuzuSavedSection(),
    onUpdateSavedSection: ((TakuzuSavedSection) -> TakuzuSavedSection) -> Unit = {},
    onRecordSolved: (activeSeconds: Long) -> Unit
) {
    val colors = ExamTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestSavedSection by rememberUpdatedState(savedSection)
    val latestUpdateSavedSection by rememberUpdatedState(onUpdateSavedSection)

    var gridSize by remember { mutableIntStateOf(savedSection.lastSize) }
    var forceNewTrigger by remember { mutableIntStateOf(0) }
    var handledForceNewTrigger by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf<TakuzuPuzzle?>(null) }
    val board = remember { mutableStateListOf<Int>() }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isSolved by remember { mutableStateOf(false) }
    var selectedCell by remember { mutableIntStateOf(-1) }
    var hintCount by remember { mutableIntStateOf(0) }
    var hintMistakeCells by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isHintMistakeBanner by remember { mutableStateOf(false) }

    fun persistSession(targetPuzzle: TakuzuPuzzle, targetBoard: List<Int>, targetElapsed: Long, targetHints: Int) {
        val session = TakuzuSavedSession.fromPuzzle(
            puzzle = targetPuzzle,
            board = targetBoard,
            elapsedSeconds = targetElapsed,
            hintCount = targetHints,
            updatedAtMillis = System.currentTimeMillis()
        )
        latestUpdateSavedSection { sec ->
            sec.copy(
                lastSize = targetPuzzle.size,
                slots = sec.slots + (targetPuzzle.size to session)
            )
        }
    }

    fun clearSavedSlot(size: Int) {
        latestUpdateSavedSection { sec ->
            if (size !in sec.slots) sec else sec.copy(slots = sec.slots - size)
        }
    }

    fun flushActiveSession() {
        val active = puzzle ?: return
        if (isSolved || board.size != active.size * active.size) return
        persistSession(active, board.toList(), elapsedSeconds, hintCount)
    }

    val latestFlush by rememberUpdatedState { flushActiveSession() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) latestFlush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestFlush()
        }
    }

    LaunchedEffect(gridSize, forceNewTrigger) {
        val forceNew = forceNewTrigger != handledForceNewTrigger
        if (forceNew) handledForceNewTrigger = forceNewTrigger
        isSolved = false
        selectedCell = -1
        hintMistakeCells = emptySet()
        isHintMistakeBanner = false

        val existing = if (!forceNew) latestSavedSection.slots[gridSize] else null
        if (existing != null) {
            val restored = existing.toPuzzle()
            puzzle = restored
            board.clear()
            board.addAll(existing.board)
            elapsedSeconds = existing.elapsedSeconds
            hintCount = existing.hintCount
            statusBanner = if (existing.hasUserProgress()) "Resumed your saved Takuzu grid." else null
        } else {
            puzzle = null
            statusBanner = null
            hintCount = 0
            elapsedSeconds = 0L
            val generated = withContext(Dispatchers.Default) {
                RelatedLogicGamesEngine.generateTakuzuPuzzle(gridSize)
            }
            puzzle = generated
            val initialBoard = generated.givens.toList()
            board.clear()
            board.addAll(initialBoard)
            persistSession(generated, initialBoard, 0L, 0)
        }
    }

    LaunchedEffect(puzzle, isSolved) {
        if (puzzle == null || isSolved) return@LaunchedEffect
        while (!isSolved) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val cur = puzzle
    val boardArr = remember(board.toList()) { board.toIntArray() }
    val conflicts = remember(boardArr, cur, guidedMode) {
        if (cur == null || !guidedMode) emptySet()
        else RelatedLogicGamesEngine.findTakuzuConflicts(boardArr, cur.size)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IosLogicSegmentedBar(
                options = listOf(6 to "6×6 Balanced", 8 to "8×8 Challenge"),
                selected = gridSize,
                onSelect = { next ->
                    if (next != gridSize) {
                        flushActiveSession()
                        gridSize = next
                        latestUpdateSavedSection { it.copy(lastSize = next) }
                    }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Takuzu (0 / 1)", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
                val hintLabel = if (hintCount == 1) "1 hint" else "$hintCount hints"
                Text("$hintLabel · ${stats.relatedLogicSolved} solved", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
            }
        }

        if (cur != null) {
            val n = cur.size
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (colors.isDark) colors.surfaceElevated else colors.surface)
                    .border(0.8.dp, colors.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(8.dp)
            ) {
                val cellDp = (maxWidth.value - 16f) / n
                val digitSp = (cellDp * 0.44f).coerceIn(13f, 20f).sp
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until n) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until n) {
                                val idx = r * n + c
                                val v = board[idx]
                                val isGiven = cur.givens[idx] != -1
                                val isSelected = idx == selectedCell
                                val isConflict = idx in conflicts
                                val isHintMistake = idx in hintMistakeCells
                                // [DEPRECATED 2026-12-16] Reason: Removed heavy tealLight/amberLight background fills on every 0 and 1 cell for clean native iOS look.
                                val bg = when {
                                    isSolved -> colors.teal.copy(alpha = 0.12f)
                                    isHintMistake || isConflict -> colors.red.copy(alpha = 0.15f)
                                    isSelected -> colors.teal.copy(alpha = 0.16f)
                                    else -> Color.Transparent
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else if (isGiven) 1.1.dp else 0.6.dp,
                                        color = when {
                                            isSelected -> colors.teal
                                            isHintMistake || isConflict -> colors.red.copy(alpha = 0.6f)
                                            isGiven -> colors.inkBold.copy(alpha = 0.35f)
                                            else -> colors.border.copy(alpha = 0.65f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(enabled = !isGiven && !isSolved) {
                                            selectedCell = idx
                                            statusBanner = null
                                            isHintMistakeBanner = false
                                            if (idx in hintMistakeCells) {
                                                hintMistakeCells = hintMistakeCells - idx
                                            }
                                            val nextVal = when (board[idx]) {
                                                -1 -> 0
                                                0 -> 1
                                                else -> -1
                                            }
                                            board[idx] = nextVal
                                            if (RelatedLogicGamesEngine.isTakuzuSolved(board.toIntArray(), cur)) {
                                                isSolved = true
                                                hintMistakeCells = emptySet()
                                                clearSavedSlot(cur.size)
                                                onRecordSolved(elapsedSeconds.coerceIn(5L, 3600L))
                                            } else {
                                                persistSession(cur, board.toList(), elapsedSeconds, hintCount)
                                            }
                                        }
                                        .semantics {
                                            contentDescription = "Cell ${idx + 1}: " +
                                                (if (v == -1) "empty" else v.toString()) +
                                                if (isConflict) ", conflict" else ""
                                        }
                                        .testTag("takuzu_cell_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (v != -1) {
                                            Text(
                                                text = v.toString(),
                                                fontSize = digitSp,
                                                fontWeight = if (isGiven) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = when {
                                                    isHintMistake || isConflict -> colors.red
                                                    v == 0 -> colors.tealDark
                                                    else -> colors.amber
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LogicStatusBanner(
                message = if (isSolved) "Binary grid balanced!" else statusBanner,
                isError = !isSolved && isHintMistakeBanner
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IosActionChipButton(
                    icon = Icons.Default.Lightbulb,
                    label = if (hintCount > 0) "Hint · $hintCount" else "Hint",
                    enabled = !isSolved,
                    modifier = Modifier.testTag("takuzu_hint_btn"),
                    onClick = {
                        // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled cur.solution[idx] instead of reporting mistakes and hint clicks.
                        val res = LogicPuzzleHintHelper.inspectTakuzu(board.toIntArray(), cur)
                        if (res.countAsHintClick) {
                            hintCount++
                            persistSession(cur, board.toList(), elapsedSeconds, hintCount)
                        }
                        if (res.focusIndex >= 0) selectedCell = res.focusIndex
                        hintMistakeCells = res.mistakeIndices
                        isHintMistakeBanner = res.isMistake
                        statusBanner = res.message
                    }
                )
                IosActionChipButton(
                    icon = Icons.Default.Refresh,
                    label = "New Grid",
                    active = true,
                    onClick = { forceNewTrigger++ }
                )
            }

            // [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline per-game toggle card is wanted.
        }
    }
}

// =========================================================================
// 3. Calcudoku / KenKen (4x4 & 5x5 Caged Arithmetic Grid)
// =========================================================================

@Composable
fun IosCalcudokuGameView(
    stats: BrainLabStats,
    guidedMode: Boolean = false,
    savedSection: CalcudokuSavedSection = CalcudokuSavedSection(),
    onUpdateSavedSection: ((CalcudokuSavedSection) -> CalcudokuSavedSection) -> Unit = {},
    onRecordSolved: (activeSeconds: Long) -> Unit
) {
    val colors = ExamTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestSavedSection by rememberUpdatedState(savedSection)
    val latestUpdateSavedSection by rememberUpdatedState(onUpdateSavedSection)

    var gridSize by remember { mutableIntStateOf(savedSection.lastSize) }
    var forceNewTrigger by remember { mutableIntStateOf(0) }
    var handledForceNewTrigger by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf<CalcudokuPuzzle?>(null) }
    val board = remember { mutableStateListOf<Int>() }
    val undoStack = remember { mutableStateListOf<IntArray>() }
    var selectedCell by remember { mutableIntStateOf(-1) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isSolved by remember { mutableStateOf(false) }
    var hintCount by remember { mutableIntStateOf(0) }
    var hintMistakeCells by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isHintMistakeBanner by remember { mutableStateOf(false) }

    fun persistSession(targetPuzzle: CalcudokuPuzzle, targetBoard: List<Int>, targetElapsed: Long, targetHints: Int) {
        val session = CalcudokuSavedSession.fromPuzzle(
            puzzle = targetPuzzle,
            board = targetBoard,
            elapsedSeconds = targetElapsed,
            hintCount = targetHints,
            updatedAtMillis = System.currentTimeMillis()
        )
        latestUpdateSavedSection { sec ->
            sec.copy(
                lastSize = targetPuzzle.size,
                slots = sec.slots + (targetPuzzle.size to session)
            )
        }
    }

    fun clearSavedSlot(size: Int) {
        latestUpdateSavedSection { sec ->
            if (size !in sec.slots) sec else sec.copy(slots = sec.slots - size)
        }
    }

    fun flushActiveSession() {
        val active = puzzle ?: return
        if (isSolved || board.size != active.size * active.size) return
        persistSession(active, board.toList(), elapsedSeconds, hintCount)
    }

    val latestFlush by rememberUpdatedState { flushActiveSession() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) latestFlush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestFlush()
        }
    }

    LaunchedEffect(gridSize, forceNewTrigger) {
        val forceNew = forceNewTrigger != handledForceNewTrigger
        if (forceNew) handledForceNewTrigger = forceNewTrigger
        isSolved = false
        selectedCell = -1
        undoStack.clear()
        hintMistakeCells = emptySet()
        isHintMistakeBanner = false

        val existing = if (!forceNew) latestSavedSection.slots[gridSize] else null
        if (existing != null) {
            val restored = existing.toPuzzle()
            puzzle = restored
            board.clear()
            board.addAll(existing.board)
            elapsedSeconds = existing.elapsedSeconds
            hintCount = existing.hintCount
            statusBanner = if (existing.hasUserProgress()) "Resumed your saved Calcudoku grid." else null
        } else {
            puzzle = null
            statusBanner = null
            hintCount = 0
            elapsedSeconds = 0L
            val generated = withContext(Dispatchers.Default) {
                RelatedLogicGamesEngine.generateCalcudokuPuzzle(gridSize)
            }
            puzzle = generated
            val initialBoard = List(generated.size * generated.size) { 0 }
            board.clear()
            board.addAll(initialBoard)
            persistSession(generated, initialBoard, 0L, 0)
        }
    }

    LaunchedEffect(puzzle, isSolved) {
        if (puzzle == null || isSolved) return@LaunchedEffect
        while (!isSolved) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val cur = puzzle
    val boardArr = remember(board.toList()) { board.toIntArray() }
    val conflicts = remember(boardArr, cur, guidedMode) {
        if (cur == null || !guidedMode) emptySet()
        else RelatedLogicGamesEngine.findCalcudokuConflicts(boardArr, cur)
    }

    fun placeDigit(v: Int) {
        val active = cur ?: return
        if (isSolved || selectedCell !in board.indices) return
        undoStack.add(board.toIntArray())
        board[selectedCell] = v
        statusBanner = null
        isHintMistakeBanner = false
        if (selectedCell in hintMistakeCells) {
            hintMistakeCells = hintMistakeCells - selectedCell
        }
        if (RelatedLogicGamesEngine.isCalcudokuSolved(board.toIntArray(), active)) {
            isSolved = true
            hintMistakeCells = emptySet()
            clearSavedSlot(active.size)
            onRecordSolved(elapsedSeconds.coerceIn(5L, 3600L))
        } else {
            persistSession(active, board.toList(), elapsedSeconds, hintCount)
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
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IosLogicSegmentedBar(
                options = listOf(4 to "4×4 Quick", 5 to "5×5 Classic"),
                selected = gridSize,
                onSelect = { next ->
                    if (next != gridSize) {
                        flushActiveSession()
                        gridSize = next
                        latestUpdateSavedSection { it.copy(lastSize = next) }
                    }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Calcudoku", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
                val hintLabel = if (hintCount == 1) "1 hint" else "$hintCount hints"
                Text("$hintLabel · ${stats.relatedLogicSolved} solved", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.inkMuted)
            }
        }

        if (cur != null) {
            val n = cur.size
            val cageMap = cur.cageIndexByCell
            val strongBorder = colors.inkBold.copy(alpha = 0.65f)
            val hairline = colors.border.copy(alpha = 0.45f)

            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (colors.isDark) colors.surfaceElevated else colors.surface)
                    .border(1.5.dp, strongBorder, RoundedCornerShape(14.dp))
                    .padding(2.dp)
            ) {
                val cellDp = (maxWidth.value - 4f) / n
                val digitSp = (cellDp * 0.42f).coerceIn(14f, 22f).sp
                val labelSp = (cellDp * 0.18f).coerceIn(9f, 12f).sp
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until n) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0 until n) {
                                val idx = r * n + c
                                val cageIdx = cageMap[idx]
                                val cage = cur.cages[cageIdx]
                                val isCageHead = cage.cells.firstOrNull() == idx
                                val isSelected = idx == selectedCell
                                val isConflict = idx in conflicts
                                val isHintMistake = idx in hintMistakeCells
                                val value = board[idx]
                                val diffRight = c < n - 1 && cageMap[r * n + (c + 1)] != cageIdx
                                val diffBottom = r < n - 1 && cageMap[(r + 1) * n + c] != cageIdx

                                val bg = when {
                                    isSolved -> colors.teal.copy(alpha = 0.12f)
                                    isHintMistake || isConflict -> colors.red.copy(alpha = 0.15f)
                                    isSelected -> colors.teal.copy(alpha = 0.18f)
                                    else -> Color.Transparent
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(bg)
                                        .drawBehind {
                                            if (c < n - 1) {
                                                drawLine(
                                                    color = if (diffRight) strongBorder else hairline,
                                                    start = Offset(size.width, 0f),
                                                    end = Offset(size.width, size.height),
                                                    strokeWidth = (if (diffRight) 1.8.dp else 0.5.dp).toPx()
                                                )
                                            }
                                            if (r < n - 1) {
                                                drawLine(
                                                    color = if (diffBottom) strongBorder else hairline,
                                                    start = Offset(0f, size.height),
                                                    end = Offset(size.width, size.height),
                                                    strokeWidth = (if (diffBottom) 1.8.dp else 0.5.dp).toPx()
                                                )
                                            }
                                        }
                                        .clickable(enabled = !isSolved) { selectedCell = idx }
                                        .semantics {
                                            contentDescription = "Row ${r + 1} Column ${c + 1}" +
                                                (if (isCageHead) ", cage ${cage.label}" else "") +
                                                (if (value > 0) ", value $value" else ", empty") +
                                                if (isConflict) ", conflict" else ""
                                        }
                                        .testTag("calcudoku_cell_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCageHead) {
                                        Text(
                                            text = cage.label,
                                            fontSize = labelSp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 4.dp, top = 2.dp)
                                        )
                                    }
                                    if (value != 0) {
                                        Text(
                                            text = value.toString(),
                                            fontSize = digitSp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isHintMistake || isConflict) colors.red else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LogicStatusBanner(
                message = if (isSolved) "Calcudoku solved!" else statusBanner,
                isError = !isSolved && isHintMistakeBanner
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    label = "Undo",
                    enabled = undoStack.isNotEmpty() && !isSolved,
                    onClick = {
                        val prev = undoStack.removeAt(undoStack.lastIndex)
                        board.clear()
                        board.addAll(prev.toList())
                        hintMistakeCells = emptySet()
                        statusBanner = null
                        isHintMistakeBanner = false
                        persistSession(cur, board.toList(), elapsedSeconds, hintCount)
                    }
                )
                IosActionChipButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    label = "Erase",
                    enabled = !isSolved && selectedCell in board.indices,
                    onClick = { placeDigit(0) }
                )
                IosActionChipButton(
                    icon = Icons.Default.Lightbulb,
                    label = if (hintCount > 0) "Hint · $hintCount" else "Hint",
                    enabled = !isSolved,
                    modifier = Modifier.testTag("calcudoku_hint_btn"),
                    onClick = {
                        // [DEPRECATED 2026-12-16] Reason: Previous Hint auto-filled cur.solution[idx] instead of pointing out mistakes and tracking count.
                        val res = LogicPuzzleHintHelper.inspectCalcudoku(board.toIntArray(), cur, selectedCell)
                        if (res.countAsHintClick) {
                            hintCount++
                            persistSession(cur, board.toList(), elapsedSeconds, hintCount)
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
                    onClick = { forceNewTrigger++ }
                )
            }

            if (!isSolved) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (num in 1..n) {
                        Surface(
                            onClick = { placeDigit(num) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (colors.isDark) colors.surfaceElevated else colors.surface,
                            border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.7f)),
                            modifier = Modifier.size(width = 50.dp, height = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(num.toString(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            }
                        }
                    }
                }
            }

            // [DEPRECATED 2026-12-17] Reason: Moved Guided Mode toggle into BrainLabIosPreferencesSheet. Restore if: inline per-game toggle card is wanted.
        }
    }
}

// Fixed-height status slot prevents Action Strip & Keypad from jumping when hints, errors, resume, or solved banners appear
@Composable
private fun LogicStatusBanner(message: String?, isError: Boolean) {
    val colors = ExamTheme.colors
    Box(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        if (message != null) {
            val bg = if (isError) colors.red.copy(alpha = 0.08f) else colors.teal.copy(alpha = 0.10f)
            val tint = if (isError) colors.red else colors.tealDark
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = bg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/*
// [DEPRECATED 2026-12-17] Reason: Replaced per-game bottom Highlight Conflicts card with Guided Mode inside BrainLabIosPreferencesSheet. Restore if: per-game bottom toggle cards are ever requested again.
@Composable
private fun LogicConflictToggleCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExamTheme.colors
    IosInsetGroupCard(modifier = Modifier.widthIn(max = 560.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Highlight Conflicts",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.inkBold,
                modifier = Modifier.weight(1f)
            )
            IosGreenSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
*/
