package com.example.ui.screens.pdfstudio

import androidx.compose.runtime.Composable
import com.example.ui.components.ImmersiveSystemBarsEffect
import com.example.ui.components.SyncImmersiveDialogSystemBars

// [DEPRECATED 2026-12-10] Reason: Consolidated full-screen system-bar & SHORT_EDGES cutout helpers into shared com.example.ui.components.SystemImmersion.kt so PDF Viewer and Active Test Screen share zero-flicker immersion behavior. Restore if: PDF Studio needs divergent window bar logic.

/**
 * Chunk 4B-1b / 4B-2a true full-screen reader immersion:
 * Hides Android status & navigation bars with transient swipe-reveal behavior and configures
 * SHORT_EDGES display cutout rendering across the entire PDF Reader session, restoring cleanly
 * when returning to the Study Library.
 */
@Composable
internal fun PdfStudioSystemBarsEffect(
    enabled: Boolean = true,
    showStatusBar: Boolean = false,
    showNavigationBar: Boolean = false
) {
    ImmersiveSystemBarsEffect(
        enabled = enabled,
        lightSystemBars = false,
        showStatusBar = showStatusBar,
        showNavigationBar = showNavigationBar
    )
}

/**
 * Chunk 4B-1b / 4B-2a propagation helper for every Dialog / AlertDialog / sheet opened from the
 * full-screen PDF Reader so new dialog windows inherit hidden system bars and cutout edges.
 */
@Composable
internal fun SyncPdfDialogSystemBars(
    enabled: Boolean = true,
    showStatusBar: Boolean = false,
    showNavigationBar: Boolean = false
) {
    SyncImmersiveDialogSystemBars(
        enabled = enabled,
        lightSystemBars = false,
        showStatusBar = showStatusBar,
        showNavigationBar = showNavigationBar
    )
}
