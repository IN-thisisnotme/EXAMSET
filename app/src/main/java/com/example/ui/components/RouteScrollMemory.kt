package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Immutable scroll & item-anchor snapshot for a logical navigation route.
 * Stored in [RouteScrollMemoryStore] on MainViewModel so snapshots survive both
 * composable disposal (tab switch / drill-down) and Activity recreation (rotation).
 */
data class RouteScrollSnapshot(
    val anchorKey: String? = null,
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0,
    val rawScrollValue: Int = 0,
    val rawMaxValue: Int = 0,
    val filterSignature: String = "",
    val updatedAtMillis: Long = 0L
)

/**
 * In-memory LRU store for route scroll snapshots.
 * Tracks explicit forward navigation (which clears stale child snapshots so drill-down starts at top)
 * vs back / rotation restoration (which preserves parent & active snapshots).
 */
class RouteScrollMemoryStore(
    private val maxEntries: Int = 96
) {
    private val lock = Any()
    private val snapshots = object : LinkedHashMap<String, RouteScrollSnapshot>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RouteScrollSnapshot>?): Boolean {
            return size > maxEntries
        }
    }
    private val forceTopRoutes = mutableSetOf<String>()

    fun save(routeKey: String, snapshot: RouteScrollSnapshot) {
        if (routeKey.isBlank()) return
        synchronized(lock) {
            forceTopRoutes.remove(routeKey)
            snapshots[routeKey] = snapshot
        }
    }

    fun getSnapshot(routeKey: String): RouteScrollSnapshot? {
        if (routeKey.isBlank()) return null
        synchronized(lock) {
            return snapshots[routeKey]
        }
    }

    fun getForRestore(routeKey: String, currentFilterSignature: String = ""): RouteScrollSnapshot? {
        if (routeKey.isBlank()) return null
        synchronized(lock) {
            if (forceTopRoutes.remove(routeKey)) {
                snapshots.remove(routeKey)
                return null
            }
            val existing = snapshots[routeKey] ?: return null
            if (existing.filterSignature != currentFilterSignature) {
                snapshots.remove(routeKey)
                return null
            }
            return existing
        }
    }

    /**
     * Marks a child route as freshly entered via forward navigation so any stale scroll position
     * from a previous visit is discarded and the child opens cleanly at (0, 0).
     */
    fun markForward(childRouteKey: String) {
        if (childRouteKey.isBlank()) return
        synchronized(lock) {
            snapshots.remove(childRouteKey)
            forceTopRoutes.add(childRouteKey)
        }
    }

    /**
     * Marks all child routes under [childPrefix] as freshly entered via forward navigation.
     */
    fun markForwardPrefix(childPrefix: String) {
        if (childPrefix.isBlank()) return
        synchronized(lock) {
            snapshots.keys.removeAll { it.startsWith(childPrefix) }
            forceTopRoutes.removeAll { it.startsWith(childPrefix) }
        }
    }

    /**
     * Marks [parentRouteKey] for back restoration (cancelling any pending force-top flag).
     */
    fun markBack(parentRouteKey: String) {
        if (parentRouteKey.isBlank()) return
        synchronized(lock) {
            forceTopRoutes.remove(parentRouteKey)
        }
    }

    fun clear(routeKey: String) {
        if (routeKey.isBlank()) return
        synchronized(lock) {
            snapshots.remove(routeKey)
            forceTopRoutes.remove(routeKey)
        }
    }

    fun clearByPrefix(prefix: String) {
        if (prefix.isBlank()) return
        synchronized(lock) {
            snapshots.keys.removeAll { it.startsWith(prefix) }
            forceTopRoutes.removeAll { it.startsWith(prefix) }
        }
    }

    fun clearAll() {
        synchronized(lock) {
            snapshots.clear()
            forceTopRoutes.clear()
        }
    }

    fun size(): Int = synchronized(lock) { snapshots.size }
}

/**
 * Builds a canonical pipe-delimited row key for chunked multi-column LazyColumn rows
 * so Portrait (1-col) <-> Landscape (2-col) transitions can always resolve any item inside the row.
 */
fun compositeRowKey(itemKeys: List<String>): String =
    if (itemKeys.size == 1) itemKeys.first() else "row|" + itemKeys.joinToString("|")

/**
 * Extracts individual semantic anchor tokens from a single item key or a composite row key.
 */
internal fun extractAnchorTokens(key: String?): Set<String> {
    if (key.isNullOrBlank()) return emptySet()
    val tokens = linkedSetOf(key)
    if (key.startsWith("row|")) {
        key.removePrefix("row|")
            .split('|')
            .filter { it.isNotBlank() }
            .forEach { tokens.add(it) }
    }
    return tokens
}

/**
 * Resolves the target LazyList/LazyGrid item index from a saved [RouteScrollSnapshot] against [itemKeys].
 * 1. Exact anchorKey match.
 * 2. Composite row token match (handles Portrait 1-col <-> Landscape 2-col chunking).
 * 3. Clamped fallback to [RouteScrollSnapshot.firstVisibleItemIndex].
 */
fun resolveRestoredItemIndex(
    snapshot: RouteScrollSnapshot,
    itemKeys: List<String>
): Int {
    if (itemKeys.isEmpty()) return 0
    val anchor = snapshot.anchorKey
    if (!anchor.isNullOrBlank()) {
        val exactIndex = itemKeys.indexOf(anchor)
        if (exactIndex >= 0) return exactIndex

        val savedTokens = extractAnchorTokens(anchor)
        if (savedTokens.isNotEmpty()) {
            val compositeMatch = itemKeys.indexOfFirst { candidateKey ->
                val candidateTokens = extractAnchorTokens(candidateKey)
                candidateTokens.any { it in savedTokens }
            }
            if (compositeMatch >= 0) return compositeMatch
        }
    }
    return snapshot.firstVisibleItemIndex.coerceIn(0, itemKeys.lastIndex)
}

/**
 * Resolves a proportional vertical scroll offset when viewport height/width changes across rotation.
 */
fun resolveRestoredScrollValue(
    snapshot: RouteScrollSnapshot,
    currentMaxValue: Int
): Int {
    if (currentMaxValue <= 0) return 0
    if (snapshot.rawMaxValue <= 0 || abs(snapshot.rawMaxValue - currentMaxValue) <= 64) {
        return snapshot.rawScrollValue.coerceIn(0, currentMaxValue)
    }
    val ratio = snapshot.rawScrollValue.toDouble() / snapshot.rawMaxValue.toDouble()
    return (ratio * currentMaxValue.toDouble()).roundToInt().coerceIn(0, currentMaxValue)
}

/**
 * Creates and coordinates a [LazyListState] backed by [RouteScrollMemoryStore].
 *
 * - Pass [itemKeys] for dynamic/multi-column lists so anchor resolution maps Portrait <-> Landscape cleanly.
 * - Leave [itemKeys] as `null` for fixed/static lists that restore directly via index + pixel offset.
 * - Changing [filterSignature] while mounted resets scroll to (0, 0), whereas Activity rotation
 *   recreation preserves [filterSignature] via `rememberSaveable` and restores the saved position.
 */
@Composable
fun rememberRouteLazyListState(
    memory: RouteScrollMemoryStore,
    routeKey: String,
    itemKeys: List<String>? = null,
    filterSignature: String = ""
): LazyListState {
    var lastSavedFilterSignature by rememberSaveable(routeKey) { mutableStateOf(filterSignature) }
    val filterChangedWhileMounted = lastSavedFilterSignature != filterSignature
    if (filterChangedWhileMounted) {
        lastSavedFilterSignature = filterSignature
        memory.clear(routeKey)
    }

    val initialSnapshot = remember(routeKey, filterSignature) {
        if (filterChangedWhileMounted) null else memory.getForRestore(routeKey, filterSignature)
    }

    val canInitSynchronously = initialSnapshot != null && (itemKeys == null || itemKeys.isNotEmpty())
    val initialIndex = remember(routeKey, initialSnapshot, canInitSynchronously) {
        if (!canInitSynchronously || initialSnapshot == null) 0
        else if (itemKeys != null) resolveRestoredItemIndex(initialSnapshot, itemKeys)
        else initialSnapshot.firstVisibleItemIndex.coerceAtLeast(0)
    }
    val initialOffset = if (canInitSynchronously && initialSnapshot != null) {
        initialSnapshot.firstVisibleItemScrollOffset.coerceAtLeast(0)
    } else {
        0
    }

    val listState = remember(routeKey) {
        LazyListState(
            firstVisibleItemIndex = initialIndex,
            firstVisibleItemScrollOffset = initialOffset
        )
    }

    var hasRestored by remember(routeKey) {
        mutableStateOf(initialSnapshot == null || canInitSynchronously)
    }

    val currentItemKeys by rememberUpdatedState(itemKeys)
    val currentFilterSignature by rememberUpdatedState(filterSignature)
    val currentHasRestored by rememberUpdatedState(hasRestored)

    // Handle active filter change while staying on the same routeKey
    LaunchedEffect(routeKey, filterSignature) {
        if (filterChangedWhileMounted) {
            listState.scrollToItem(0, 0)
            hasRestored = true
        }
    }

    // Handle deferred async item loading restoration
    LaunchedEffect(routeKey, itemKeys?.size ?: -1) {
        if (!hasRestored && initialSnapshot != null) {
            val keys = currentItemKeys
            if (keys == null || keys.isNotEmpty()) {
                val targetIndex = if (keys != null) {
                    resolveRestoredItemIndex(initialSnapshot, keys)
                } else {
                    initialSnapshot.firstVisibleItemIndex.coerceAtLeast(0)
                }
                listState.scrollToItem(
                    index = targetIndex,
                    scrollOffset = initialSnapshot.firstVisibleItemScrollOffset.coerceAtLeast(0)
                )
                hasRestored = true
            }
        }
    }

    fun captureAndSave() {
        if (!currentHasRestored) return
        val layoutInfo = listState.layoutInfo
        if (layoutInfo.totalItemsCount <= 0) return
        val firstIdx = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        val visibleAnchor = layoutInfo.visibleItemsInfo.firstOrNull { it.index == firstIdx }?.key as? String
            ?: layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
            ?: currentItemKeys?.getOrNull(firstIdx)
        memory.save(
            routeKey,
            RouteScrollSnapshot(
                anchorKey = visibleAnchor,
                firstVisibleItemIndex = firstIdx,
                firstVisibleItemScrollOffset = firstOffset,
                filterSignature = currentFilterSignature,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    LaunchedEffect(listState, routeKey) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.layoutInfo.totalItemsCount
            )
        }
            .distinctUntilChanged()
            .collect { (_, _, totalCount) ->
                if (totalCount > 0 && currentHasRestored) {
                    captureAndSave()
                }
            }
    }

    DisposableEffect(listState, routeKey) {
        onDispose {
            captureAndSave()
        }
    }

    return listState
}

/**
 * Creates and coordinates a [LazyGridState] backed by [RouteScrollMemoryStore].
 */
@Composable
fun rememberRouteLazyGridState(
    memory: RouteScrollMemoryStore,
    routeKey: String,
    itemKeys: List<String>? = null,
    filterSignature: String = ""
): LazyGridState {
    var lastSavedFilterSignature by rememberSaveable(routeKey) { mutableStateOf(filterSignature) }
    val filterChangedWhileMounted = lastSavedFilterSignature != filterSignature
    if (filterChangedWhileMounted) {
        lastSavedFilterSignature = filterSignature
        memory.clear(routeKey)
    }

    val initialSnapshot = remember(routeKey, filterSignature) {
        if (filterChangedWhileMounted) null else memory.getForRestore(routeKey, filterSignature)
    }

    val canInitSynchronously = initialSnapshot != null && (itemKeys == null || itemKeys.isNotEmpty())
    val initialIndex = remember(routeKey, initialSnapshot, canInitSynchronously) {
        if (!canInitSynchronously || initialSnapshot == null) 0
        else if (itemKeys != null) resolveRestoredItemIndex(initialSnapshot, itemKeys)
        else initialSnapshot.firstVisibleItemIndex.coerceAtLeast(0)
    }
    val initialOffset = if (canInitSynchronously && initialSnapshot != null) {
        initialSnapshot.firstVisibleItemScrollOffset.coerceAtLeast(0)
    } else {
        0
    }

    val gridState = remember(routeKey) {
        LazyGridState(
            firstVisibleItemIndex = initialIndex,
            firstVisibleItemScrollOffset = initialOffset
        )
    }

    var hasRestored by remember(routeKey) {
        mutableStateOf(initialSnapshot == null || canInitSynchronously)
    }

    val currentItemKeys by rememberUpdatedState(itemKeys)
    val currentFilterSignature by rememberUpdatedState(filterSignature)
    val currentHasRestored by rememberUpdatedState(hasRestored)

    LaunchedEffect(routeKey, filterSignature) {
        if (filterChangedWhileMounted) {
            gridState.scrollToItem(0, 0)
            hasRestored = true
        }
    }

    LaunchedEffect(routeKey, itemKeys?.size ?: -1) {
        if (!hasRestored && initialSnapshot != null) {
            val keys = currentItemKeys
            if (keys == null || keys.isNotEmpty()) {
                val targetIndex = if (keys != null) {
                    resolveRestoredItemIndex(initialSnapshot, keys)
                } else {
                    initialSnapshot.firstVisibleItemIndex.coerceAtLeast(0)
                }
                gridState.scrollToItem(
                    index = targetIndex,
                    scrollOffset = initialSnapshot.firstVisibleItemScrollOffset.coerceAtLeast(0)
                )
                hasRestored = true
            }
        }
    }

    fun captureAndSave() {
        if (!currentHasRestored) return
        val layoutInfo = gridState.layoutInfo
        if (layoutInfo.totalItemsCount <= 0) return
        val firstIdx = gridState.firstVisibleItemIndex
        val firstOffset = gridState.firstVisibleItemScrollOffset
        val visibleAnchor = layoutInfo.visibleItemsInfo.firstOrNull { it.index == firstIdx }?.key as? String
            ?: layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
            ?: currentItemKeys?.getOrNull(firstIdx)
        memory.save(
            routeKey,
            RouteScrollSnapshot(
                anchorKey = visibleAnchor,
                firstVisibleItemIndex = firstIdx,
                firstVisibleItemScrollOffset = firstOffset,
                filterSignature = currentFilterSignature,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    LaunchedEffect(gridState, routeKey) {
        snapshotFlow {
            Triple(
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset,
                gridState.layoutInfo.totalItemsCount
            )
        }
            .distinctUntilChanged()
            .collect { (_, _, totalCount) ->
                if (totalCount > 0 && currentHasRestored) {
                    captureAndSave()
                }
            }
    }

    DisposableEffect(gridState, routeKey) {
        onDispose {
            captureAndSave()
        }
    }

    return gridState
}

/**
 * Creates and coordinates a [ScrollState] (for `Modifier.verticalScroll`) backed by [RouteScrollMemoryStore].
 * Supports proportional offset scaling if `maxValue` shifts across orientation changes.
 */
@Composable
fun rememberRouteScrollState(
    memory: RouteScrollMemoryStore,
    routeKey: String,
    filterSignature: String = ""
): ScrollState {
    var lastSavedFilterSignature by rememberSaveable(routeKey) { mutableStateOf(filterSignature) }
    val filterChangedWhileMounted = lastSavedFilterSignature != filterSignature
    if (filterChangedWhileMounted) {
        lastSavedFilterSignature = filterSignature
        memory.clear(routeKey)
    }

    val initialSnapshot = remember(routeKey, filterSignature) {
        if (filterChangedWhileMounted) null else memory.getForRestore(routeKey, filterSignature)
    }

    val scrollState = remember(routeKey) {
        ScrollState(initial = initialSnapshot?.rawScrollValue?.coerceAtLeast(0) ?: 0)
    }

    var hasAppliedProportionalRestore by remember(routeKey) {
        mutableStateOf(initialSnapshot == null)
    }
    val currentFilterSignature by rememberUpdatedState(filterSignature)
    val currentHasRestored by rememberUpdatedState(hasAppliedProportionalRestore)

    LaunchedEffect(routeKey, filterSignature) {
        if (filterChangedWhileMounted) {
            scrollState.scrollTo(0)
            hasAppliedProportionalRestore = true
        }
    }

    LaunchedEffect(scrollState, routeKey) {
        snapshotFlow { scrollState.maxValue }
            .distinctUntilChanged()
            .collect { maxVal ->
                if (!hasAppliedProportionalRestore && initialSnapshot != null && maxVal > 0) {
                    val target = resolveRestoredScrollValue(initialSnapshot, maxVal)
                    if (target != scrollState.value) {
                        scrollState.scrollTo(target)
                    }
                    hasAppliedProportionalRestore = true
                }
            }
    }

    fun captureAndSave() {
        if (!currentHasRestored) return
        if (scrollState.maxValue <= 0 && scrollState.value == 0) return
        memory.save(
            routeKey,
            RouteScrollSnapshot(
                rawScrollValue = scrollState.value,
                rawMaxValue = scrollState.maxValue,
                filterSignature = currentFilterSignature,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    LaunchedEffect(scrollState, routeKey) {
        snapshotFlow { scrollState.value to scrollState.maxValue }
            .distinctUntilChanged()
            .collect { (_, maxVal) ->
                if (maxVal > 0 && currentHasRestored) {
                    captureAndSave()
                }
            }
    }

    DisposableEffect(scrollState, routeKey) {
        onDispose {
            captureAndSave()
        }
    }

    return scrollState
}
