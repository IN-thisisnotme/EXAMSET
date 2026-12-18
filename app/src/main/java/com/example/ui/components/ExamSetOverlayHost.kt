package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
// [DEPRECATED 2026-12-01] Reason: WindowInsets.safeDrawing includes IME height, latching keyboard height permanently into floorBottom (~23% bottom black void). Replaced with systemBars.union(displayCutout). Restore if: IME inset is ever desired inside safeDrawing.
// import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.ui.theme.ExamTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Stable
class ExamSetOverlayHostState {
    internal data class Entry(
        val key: String,
        val visible: Boolean,
        val testTag: String?,
        val onDismiss: () -> Unit,
        val content: @Composable (PaddingValues) -> Unit
    )

    internal val entries = mutableStateMapOf<String, Entry>()
    internal var order by mutableStateOf<List<String>>(emptyList())
        private set

    fun updateSheet(
        key: String,
        visible: Boolean,
        testTag: String? = null,
        onDismiss: () -> Unit,
        content: @Composable (PaddingValues) -> Unit
    ) {
        val existing = entries[key]
        // Do not allocate or retain overlay entries for sheets that have never been opened.
        if (!visible && existing == null) {
            if (key in order) {
                order = order - key
            }
            return
        }
        entries[key] = Entry(
            key = key,
            visible = visible,
            testTag = testTag,
            onDismiss = onDismiss,
            content = content
        )
        if (visible) {
            if (key !in order) {
                order = order + key
            } else if (existing?.visible == false) {
                // Move newly opened sheet to top of overlay stack
                order = (order - key) + key
            }
        }
        // [DEPRECATED 2026-12-02] Reason: Unconditional else-branch registered closed sheets into order on initial composition. Restore if: closed sheets need pre-warmed order entries.
        // else if (key !in order) { order = order + key }
    }

    fun remove(key: String) {
        entries.remove(key)
        order = order - key
    }

    internal fun pruneHidden(activeKey: String?) {
        val hiddenKeys = entries.filterValues { !it.visible && it.key != activeKey }.keys.toList()
        hiddenKeys.forEach { k ->
            entries.remove(k)
            order = order - k
        }
    }

    internal fun topVisibleEntry(): Entry? {
        for (i in order.lastIndex downTo 0) {
            val e = entries[order[i]]
            if (e != null && e.visible) return e
        }
        return null
    }
}

val LocalExamSetOverlayHost = compositionLocalOf<ExamSetOverlayHostState?> { null }

/**
 * In-window overlay host rendered directly inside the Activity Compose hierarchy
 * so side sheets inherit native system-bar/cutout insets (avoiding HyperOS/MIUI
 * Dialog inset suppression and IME latch), prevent accidental stacking, and
 * support finger-tracking right-swipe dismissal with spring recovery.
 */
@Composable
fun ExamSetOverlayHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hostState = remember { ExamSetOverlayHostState() }
    val safePadding = rememberStableSafeDrawingPadding()
    val tokens = ExamTheme.tokens
    val coroutineScope = rememberCoroutineScope()
    val fadeMs = tokens.motionDurationMs(180)
    val slideExitMs = tokens.motionDurationMs(180)
    val topVisible = hostState.topVisibleEntry()

    LaunchedEffect(topVisible?.key, hostState.order.size) {
        if (hostState.entries.values.any { !it.visible }) {
            delay((slideExitMs + 60).toLong())
            hostState.pruneHidden(activeKey = hostState.topVisibleEntry()?.key)
        }
    }

    CompositionLocalProvider(LocalExamSetOverlayHost provides hostState) {
        Box(modifier = modifier.fillMaxSize()) {
            content()

            val orderedKeys = hostState.order
            orderedKeys.forEach { key ->
                val entry = hostState.entries[key]
                // Prevent unintended overlay stacking: only the top-most active overlay shows visibly.
                val isEntryVisible = entry != null && entry.visible && key == topVisible?.key
                if (entry != null) {
                    AnimatedVisibility(
                        visible = isEntryVisible,
                        enter = fadeIn(animationSpec = tween(fadeMs)),
                        exit = fadeOut(animationSpec = tween(fadeMs)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.52f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = entry.onDismiss
                                )
                        )
                    }

                    AnimatedVisibility(
                        visible = isEntryVisible,
                        enter = slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = if (fadeMs == 0) tween(0) else spring(stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(animationSpec = tween(fadeMs)),
                        exit = slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(slideExitMs)
                        ) + fadeOut(animationSpec = tween(fadeMs)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        var isDragging by remember(key) { mutableStateOf(false) }
                        var dragOffsetPx by remember(key) { mutableFloatStateOf(0f) }
                        val snapBackOffset = remember(key) { Animatable(0f) }
                        var panelWidthPx by remember(key) { mutableFloatStateOf(0f) }
                        LaunchedEffect(isEntryVisible) {
                            if (isEntryVisible) {
                                isDragging = false
                                dragOffsetPx = 0f
                                snapBackOffset.snapTo(0f)
                            }
                        }
                        val activeOffsetPx = if (isDragging) dragOffsetPx else snapBackOffset.value
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { sz -> panelWidthPx = sz.width.toFloat().coerceAtLeast(1f) }
                                .offset { IntOffset(activeOffsetPx.roundToInt().coerceAtLeast(0), 0) }
                                .draggable(
                                    orientation = Orientation.Horizontal,
                                    enabled = isEntryVisible,
                                    onDragStarted = {
                                        isDragging = true
                                        dragOffsetPx = snapBackOffset.value.coerceAtLeast(0f)
                                    },
                                    state = rememberDraggableState { delta ->
                                        // Synchronous offset tracking without spawning per-delta coroutines
                                        dragOffsetPx = (dragOffsetPx + delta).coerceAtLeast(0f)
                                    },
                                    onDragStopped = { velocity ->
                                        val finalOffset = dragOffsetPx
                                        val dismissThreshold = (panelWidthPx * 0.28f).coerceAtLeast(140f)
                                        if (finalOffset > dismissThreshold || velocity > 750f) {
                                            isDragging = false
                                            dragOffsetPx = 0f
                                            entry.onDismiss()
                                        } else {
                                            coroutineScope.launch {
                                                snapBackOffset.snapTo(finalOffset)
                                                isDragging = false
                                                dragOffsetPx = 0f
                                                if (fadeMs == 0) {
                                                    snapBackOffset.snapTo(0f)
                                                } else {
                                                    snapBackOffset.animateTo(
                                                        0f,
                                                        spring(stiffness = Spring.StiffnessMediumLow)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            entry.content(safePadding)
                        }
                    }
                }
            }

            BackHandler(enabled = topVisible != null) {
                topVisible?.onDismiss?.invoke()
            }
        }
    }
}

/**
 * Remembers per-orientation non-zero WindowInsets.safeDrawing top/bottom floors
 * backed by Activity decorView root window insets so transient zero-inset frames
 * during overlay mounts, Dialog windows, rotation, or OEM updates never collapse clearance.
 */
@Composable
fun rememberStableSafeDrawingPadding(): PaddingValues {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    // [DEPRECATED 2026-12-01] Reason: WindowInsets.safeDrawing merges IME keyboard height into bottom inset, permanently latching ~260dp bottom void into floorBottom. Restore if: IME inset is needed in floor calculation.
    // val composeSafe = WindowInsets.safeDrawing.asPaddingValues()
    val composeSafe = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

    val rootView = remember(view) {
        var ctx: Context? = view.context
        var activity: Activity? = null
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                activity = ctx
                break
            }
            ctx = ctx.baseContext
        }
        activity?.window?.decorView ?: view
    }

    var insetTick by remember(view, rootView) { mutableIntStateOf(0) }
    DisposableEffect(view, rootView) {
        val layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            insetTick++
        }
        val attachListener = object : android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) {
                ViewCompat.requestApplyInsets(v)
                insetTick++
            }
            override fun onViewDetachedFromWindow(v: android.view.View) = Unit
        }
        view.addOnLayoutChangeListener(layoutListener)
        view.addOnAttachStateChangeListener(attachListener)
        if (rootView !== view) {
            rootView.addOnLayoutChangeListener(layoutListener)
        }
        onDispose {
            view.removeOnLayoutChangeListener(layoutListener)
            view.removeOnAttachStateChangeListener(attachListener)
            if (rootView !== view) {
                rootView.removeOnLayoutChangeListener(layoutListener)
            }
        }
    }
    LaunchedEffect(view) {
        ViewCompat.requestApplyInsets(view)
        insetTick++
    }

    val refW = if (rootView.width > 0) rootView.width else view.width
    val refH = if (rootView.height > 0) rootView.height else view.height
    val isLandscape = refW > 0 && refH > 0 && refW > refH

    // [DEPRECATED 2026-12-01] Reason: Static remember(view, isLandscape, view.width, view.height) could miss post-attach/layout rootWindowInsets updates on Frame 1. Replaced with insetTick-backed decorView query. Restore if: reverting to static remember.
    val hostInsets = remember(view, rootView, isLandscape, insetTick) {
        ViewCompat.getRootWindowInsets(rootView)?.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
    }

    val hostTop = hostInsets?.let { with(density) { it.top.toDp() } } ?: 0.dp
    val hostBottom = hostInsets?.let { with(density) { it.bottom.toDp() } } ?: 0.dp
    val hostLeft = hostInsets?.let { with(density) { it.left.toDp() } } ?: 0.dp
    val hostRight = hostInsets?.let { with(density) { it.right.toDp() } } ?: 0.dp

    val hostStart = if (layoutDirection == LayoutDirection.Rtl) hostRight else hostLeft
    val hostEnd = if (layoutDirection == LayoutDirection.Rtl) hostLeft else hostRight

    val liveStart = maxOf(composeSafe.calculateStartPadding(layoutDirection), hostStart)
    val liveTop = maxOf(composeSafe.calculateTopPadding(), hostTop)
    val liveEnd = maxOf(composeSafe.calculateEndPadding(layoutDirection), hostEnd)
    val liveBottom = maxOf(composeSafe.calculateBottomPadding(), hostBottom)

    var floorTop by remember(isLandscape) { mutableStateOf(0.dp) }
    var floorBottom by remember(isLandscape) { mutableStateOf(0.dp) }
    var floorStart by remember(isLandscape) { mutableStateOf(0.dp) }
    var floorEnd by remember(isLandscape) { mutableStateOf(0.dp) }

    // [DEPRECATED 2026-12-02] Reason: Mutating MutableState directly inside composition is a Compose anti-pattern; deferred to SideEffect while maxOf() keeps returned PaddingValues up-to-date on frame 1. Restore if: immediate synchronous mutation is ever needed.
    SideEffect {
        if (liveTop > floorTop) floorTop = liveTop
        if (liveBottom > floorBottom) floorBottom = liveBottom
        if (liveStart > floorStart) floorStart = liveStart
        if (liveEnd > floorEnd) floorEnd = liveEnd
    }

    return PaddingValues(
        start = maxOf(liveStart, floorStart),
        top = maxOf(liveTop, floorTop),
        end = maxOf(liveEnd, floorEnd),
        bottom = maxOf(liveBottom, floorBottom)
    )
}

@Composable
fun rememberStableSafeDrawingTopDp(isLandscape: Boolean): Dp {
    val padding = rememberStableSafeDrawingPadding()
    val liveTop = padding.calculateTopPadding()
    var orientationTopFloor by remember(isLandscape) { mutableStateOf(0.dp) }
    SideEffect {
        if (liveTop > orientationTopFloor) {
            orientationTopFloor = liveTop
        }
    }
    return maxOf(liveTop, orientationTopFloor)
}

@Composable
fun rememberStableSafeDrawingTopDp(): Dp {
    val view = LocalView.current
    val isLandscape = view.width > 0 && view.height > 0 && view.width > view.height
    return rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
}

@Composable
fun rememberStableSafeDrawingBottomDp(isLandscape: Boolean): Dp {
    val padding = rememberStableSafeDrawingPadding()
    val liveBottom = padding.calculateBottomPadding()
    var orientationBottomFloor by remember(isLandscape) { mutableStateOf(0.dp) }
    SideEffect {
        if (liveBottom > orientationBottomFloor) {
            orientationBottomFloor = liveBottom
        }
    }
    return maxOf(liveBottom, orientationBottomFloor)
}

@Composable
fun rememberStableSafeDrawingBottomDp(): Dp {
    val view = LocalView.current
    val isLandscape = view.width > 0 && view.height > 0 && view.width > view.height
    return rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
}
