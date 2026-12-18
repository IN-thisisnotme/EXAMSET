package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private fun findActivityFromContext(context: Context): Activity? {
    var current: Context? = context
    var hops = 0
    while (current is ContextWrapper && hops < 16) {
        if (current is Activity) return current
        current = current.baseContext
        hops++
    }
    return current as? Activity
}

private fun findDialogWindowFromView(view: View): Window? {
    var current: Any? = view.parent
    var hops = 0
    while (current != null && hops < 12) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        current = (current as? View)?.parent
        hops++
    }
    return null
}

internal fun applyImmersiveSystemBars(
    window: Window,
    hostView: View,
    lightSystemBars: Boolean? = null,
    showStatusBar: Boolean = false,
    showNavigationBar: Boolean = false
) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = window.attributes
            if (attrs.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = attrs
            }
        }
        WindowCompat.getInsetsController(window, hostView).apply {
            val anyHidden = !showStatusBar || !showNavigationBar
            systemBarsBehavior = if (anyHidden) {
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            }
            if (lightSystemBars != null) {
                isAppearanceLightStatusBars = lightSystemBars
                isAppearanceLightNavigationBars = lightSystemBars
            }
            if (showStatusBar) show(WindowInsetsCompat.Type.statusBars())
            else hide(WindowInsetsCompat.Type.statusBars())
            if (showNavigationBar) show(WindowInsetsCompat.Type.navigationBars())
            else hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}

/**
 * Shared Chunk 4B-2a full-screen immersion controller for both PDF Viewing and Active Test Screen:
 * - Configures `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`
 * - Hides or reveals `statusBars()` / `navigationBars()` independently with transient swipe reveal
 * - Restores cutout mode and system bars cleanly on exit/dispose
 */
@Composable
fun ImmersiveSystemBarsEffect(
    enabled: Boolean = true,
    lightSystemBars: Boolean? = null,
    showStatusBar: Boolean = false,
    showNavigationBar: Boolean = false
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, enabled, lightSystemBars, showStatusBar, showNavigationBar) {
            val window = findActivityFromContext(view.context)?.window
            var previousCutoutMode: Int? = null
            if (window != null && enabled) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        previousCutoutMode = window.attributes.layoutInDisplayCutoutMode
                    }
                    applyImmersiveSystemBars(
                        window = window,
                        hostView = view,
                        lightSystemBars = lightSystemBars,
                        showStatusBar = showStatusBar,
                        showNavigationBar = showNavigationBar
                    )
                }
            } else if (window != null && !enabled) {
                runCatching {
                    WindowCompat.getInsetsController(window, view).apply {
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                        show(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
            onDispose {
                if (window != null && enabled) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && previousCutoutMode != null) {
                            val attrs = window.attributes
                            attrs.layoutInDisplayCutoutMode = previousCutoutMode!!
                            window.attributes = attrs
                        }
                        WindowCompat.getInsetsController(window, view).apply {
                            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                            show(WindowInsetsCompat.Type.systemBars())
                        }
                    }
                }
            }
        }
    }
}

/**
 * Propagates fullscreen system-bar hiding and SHORT_EDGES cutout mode to Dialog / AlertDialog windows
 * opened while PDF Viewing or Active Test Screen is immersive, eliminating flash/flicker when dialogs appear.
 */
@Composable
fun SyncImmersiveDialogSystemBars(
    enabled: Boolean = true,
    lightSystemBars: Boolean? = null,
    showStatusBar: Boolean = false,
    showNavigationBar: Boolean = false
) {
    val view = LocalView.current
    if (!view.isInEditMode && enabled) {
        DisposableEffect(view, lightSystemBars, showStatusBar, showNavigationBar) {
            val dialogWindow = findDialogWindowFromView(view)
            if (dialogWindow != null) {
                applyImmersiveSystemBars(
                    window = dialogWindow,
                    hostView = dialogWindow.decorView,
                    lightSystemBars = lightSystemBars,
                    showStatusBar = showStatusBar,
                    showNavigationBar = showNavigationBar
                )
            }
            onDispose { }
        }
    }
}

/**
 * Zero-flicker display-cutout padding helper for true fullscreen surfaces (PDF Reader & Active Test Screen).
 * Reads `displayCutout` insets and optionally visible `statusBars` / `navigationBars` only when those bars
 * are explicitly kept visible by user settings, so hidden bars never trigger transient padding frame jumps.
 */
@Composable
fun rememberFullscreenCutoutPadding(
    includeStatusBar: Boolean = false,
    includeNavigationBar: Boolean = false
): PaddingValues {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val composeCutout = WindowInsets.displayCutout.asPaddingValues()
    val statusPad = if (includeStatusBar) WindowInsets.statusBars.asPaddingValues() else PaddingValues(0.dp)
    val navPad = if (includeNavigationBar) WindowInsets.navigationBars.asPaddingValues() else PaddingValues(0.dp)

    val rootView = remember(view) {
        findActivityFromContext(view.context)?.window?.decorView ?: view
    }

    var insetTick by remember(view, rootView) { mutableIntStateOf(0) }
    DisposableEffect(view, rootView) {
        val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            insetTick++
        }
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                ViewCompat.requestApplyInsets(v)
                insetTick++
            }
            override fun onViewDetachedFromWindow(v: View) = Unit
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

    val hostCutout = remember(view, rootView, insetTick) {
        ViewCompat.getRootWindowInsets(rootView)?.getInsets(WindowInsetsCompat.Type.displayCutout())
    }

    val hostTop = hostCutout?.let { with(density) { it.top.toDp() } } ?: 0.dp
    val hostBottom = hostCutout?.let { with(density) { it.bottom.toDp() } } ?: 0.dp
    val hostLeft = hostCutout?.let { with(density) { it.left.toDp() } } ?: 0.dp
    val hostRight = hostCutout?.let { with(density) { it.right.toDp() } } ?: 0.dp

    val hostStart = if (layoutDirection == LayoutDirection.Rtl) hostRight else hostLeft
    val hostEnd = if (layoutDirection == LayoutDirection.Rtl) hostLeft else hostRight

    return PaddingValues(
        start = maxOf(
            composeCutout.calculateStartPadding(layoutDirection),
            hostStart,
            navPad.calculateStartPadding(layoutDirection)
        ),
        top = maxOf(
            composeCutout.calculateTopPadding(),
            hostTop,
            statusPad.calculateTopPadding()
        ),
        end = maxOf(
            composeCutout.calculateEndPadding(layoutDirection),
            hostEnd,
            navPad.calculateEndPadding(layoutDirection)
        ),
        bottom = maxOf(
            composeCutout.calculateBottomPadding(),
            hostBottom,
            navPad.calculateBottomPadding()
        )
    )
}
