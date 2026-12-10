package com.example.ui.screens.pdfstudio

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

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

private fun applyImmersiveSystemBarFlags(window: Window, hostView: View) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = window.attributes
            if (attrs.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = attrs
            }
        }
        WindowCompat.getInsetsController(window, hostView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * Chunk 4B-1b true full-screen reader immersion:
 * Hides Android status & navigation bars with transient swipe-reveal behavior and configures
 * SHORT_EDGES display cutout rendering across the entire PDF Reader session, restoring cleanly
 * when returning to the Study Library.
 */
@Composable
internal fun PdfStudioSystemBarsEffect(enabled: Boolean = true) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, enabled) {
            val window = (view.context as? Activity)?.window
            var previousCutoutMode: Int? = null
            if (window != null && enabled) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        previousCutoutMode = window.attributes.layoutInDisplayCutoutMode
                    }
                    applyImmersiveSystemBarFlags(window, view)
                }
            } else if (window != null && !enabled) {
                runCatching {
                    WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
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
 * Chunk 4B-1b propagation helper for every Dialog / AlertDialog / sheet opened from the
 * full-screen PDF Reader so new dialog windows inherit hidden system bars and cutout edges.
 */
@Composable
internal fun SyncPdfDialogSystemBars(enabled: Boolean = true) {
    val view = LocalView.current
    if (!view.isInEditMode && enabled) {
        DisposableEffect(view) {
            val dialogWindow = findDialogWindowFromView(view)
            if (dialogWindow != null) {
                applyImmersiveSystemBarFlags(dialogWindow, dialogWindow.decorView)
            }
            onDispose { }
        }
    }
}
