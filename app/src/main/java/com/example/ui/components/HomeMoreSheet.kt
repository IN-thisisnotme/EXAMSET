package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Lightweight open/close holder for the Home "More" studio menu. API-compatible with the
 * Material DrawerState members used by HomeScreen (isOpen, isAnimationRunning, open, close)
 * so existing call sites keep working while the menu is presented as an iOS bottom sheet.
 */
@Stable
class HomeMoreSheetState(initiallyOpen: Boolean = false) {
    var isOpen: Boolean by mutableStateOf(initiallyOpen)
        private set

    @Suppress("unused")
    val isAnimationRunning: Boolean get() = false

    suspend fun open() {
        isOpen = true
    }

    suspend fun close() {
        isOpen = false
    }

    /** Non-suspending close used by the sheet's own scrim / back dismissal. */
    fun dismiss() {
        isOpen = false
    }
}

@Composable
fun rememberHomeMoreSheetState(): HomeMoreSheetState = remember { HomeMoreSheetState() }

/**
 * Hosts [content] and presents [sheetContent] as a native iOS bottom sheet (rises from the bottom,
 * grabber, scrim) while [state] is open.
 */
@Composable
fun HomeMoreSheetHost(
    state: HomeMoreSheetState,
    sheetContent: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (state.isOpen) {
            IosBottomSheetDialog(
                onDismissRequest = { state.dismiss() },
                sheetTestTag = "home_more_sheet",
                // [DEPRECATED 2026-12-16] Reason: Raised tall sheet detent fraction to 0.94f (capped cleanly below topSafeInset + 12.dp) for native iOS .large() sheet proportion. Restore if: 0.92f cap is preferred.
                // maxHeightFraction = 0.92f
                maxHeightFraction = 0.94f
            ) {
                sheetContent()
            }
        }
    }
}
