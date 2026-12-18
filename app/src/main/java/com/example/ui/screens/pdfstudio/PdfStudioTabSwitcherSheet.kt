package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
// [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed inside Dialog windows; replaced with decorView-backed safe floor. Restore if: reverting to raw navigationBarsPadding.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.stripDocumentExtension
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.resolvePdfAnnotationUiTokens

private val IosSwitcherGreen = Color(0xFF34C759)

/**
 * Chunk 4B-1b / 4B-2e Native iOS Flexcil Tab Switcher Sheet:
 * - Adaptive 28dp bottom sheet with grabber, centered title, circular close pill, and amber footer.
 * - Inset grouped control card with `Hide Tab Bar` toggle, quick actions, and iOS red bulk close.
 * - Inset grouped open-tabs list with cover thumbnail, extensionless title, and 0.6dp hairlines.
 */
@Composable
internal fun PdfStudioTabSwitcherSheet(
    openSessions: List<DocumentSessionModel>,
    activeSessionId: String?,
    documentsById: Map<String, StudyDocumentEntity>,
    closedSessionsCount: Int,
    isTabBarHidden: Boolean,
    loadCoverThumbnail: suspend (StudyDocumentEntity) -> Bitmap?,
    onToggleHideTabBar: () -> Unit,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onAddFromLibrary: () -> Unit,
    onOpenFullTabManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalPdfReaderTokens.current
    val uiTokens = remember { resolvePdfAnnotationUiTokens(isLight = false) }
    val activeTargetId = activeSessionId ?: openSessions.firstOrNull()?.sessionId

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        SyncPdfDialogSystemBars()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isWide = maxWidth >= 600.dp
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val sheetBottomInset = if (imeBottomDp > 0.dp) 0.dp else maxOf(composeNavBottom, 12.dp)
            val topSafeInset = maxOf(
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            )
            // [DEPRECATED 2026-12-16] Reason: Uncapped sheetMaxHeight and raw navigationBarsPadding() could clip status/gesture bars. Restore if: reverting custom detent sizing.
            // val sheetMaxHeight = (maxHeight * 0.88f).coerceAtLeast(320.dp)
            val availableSheetHeight = (maxHeight - topSafeInset - 12.dp).coerceAtLeast(220.dp)
            val sheetMaxHeight = minOf(maxHeight * 0.92f, availableSheetHeight)
            val sheetShape = if (isWide) {
                RoundedCornerShape(26.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            val outerBottomPadding = if (isWide) maxOf(24.dp, sheetBottomInset + 12.dp) else 0.dp
            val innerBottomPadding = if (isWide) 0.dp else sheetBottomInset

            Surface(
                shape = sheetShape,
                color = uiTokens.sheetSurface,
                contentColor = uiTokens.textPrimary,
                border = BorderStroke(0.6.dp, uiTokens.border.copy(alpha = 0.65f)),
                shadowElevation = 22.dp,
                modifier = Modifier
                    .padding(bottom = outerBottomPadding)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("pdf_tab_switcher_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // .navigationBarsPadding()
                        .padding(bottom = innerBottomPadding)
                ) {
                    // iOS Sheet Grabber + Centered Title + Trailing Circular Close Pill
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(width = 36.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(uiTokens.textSecondary.copy(alpha = 0.38f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Tabs (${openSessions.size})",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = uiTokens.textPrimary,
                                modifier = Modifier.align(Alignment.Center)
                            )

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(48.dp)
                                    .testTag("pdf_tab_switcher_close_btn")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(uiTokens.tileSurface)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close tab switcher",
                                        tint = uiTokens.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inset Grouped Workspace & Tab Controls Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(uiTokens.tileSurface)
                        ) {
                            // `^ Hide Tab Bar` iOS Switch Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onToggleHideTabBar)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("pdf_hide_tab_bar_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTabBarHidden) {
                                            Icons.Default.KeyboardArrowDown
                                        } else {
                                            Icons.Default.KeyboardArrowUp
                                        },
                                        contentDescription = null,
                                        tint = if (isTabBarHidden) uiTokens.amberAccent else uiTokens.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isTabBarHidden) "Show Tab Bar" else "Hide Tab Bar",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = uiTokens.textPrimary
                                    )
                                }
                                Switch(
                                    checked = isTabBarHidden,
                                    onCheckedChange = { onToggleHideTabBar() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = IosSwitcherGreen,
                                        checkedBorderColor = Color.Transparent,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = uiTokens.trackInactive,
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))

                            // Icon-first Quick Workspace Row: Open Doc | Reopen | Organize
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SwitcherActionPill(
                                    icon = Icons.Default.Add,
                                    label = "Open",
                                    tint = uiTokens.amberAccent,
                                    bg = uiTokens.sheetSurface,
                                    testTag = "pdf_switcher_add_btn",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onAddFromLibrary()
                                    }
                                )
                                if (closedSessionsCount > 0) {
                                    SwitcherActionPill(
                                        icon = Icons.AutoMirrored.Filled.Undo,
                                        label = "Reopen",
                                        tint = uiTokens.textPrimary,
                                        bg = uiTokens.sheetSurface,
                                        testTag = "pdf_switcher_reopen_btn",
                                        modifier = Modifier.weight(1f),
                                        onClick = onReopenLastClosed
                                    )
                                }
                                SwitcherActionPill(
                                    icon = Icons.Default.Tune,
                                    label = "Organize",
                                    tint = uiTokens.textSecondary,
                                    bg = uiTokens.sheetSurface,
                                    testTag = "pdf_switcher_manage_btn",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onOpenFullTabManager()
                                    }
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))

                            // Segmented Bulk Close Strip: Close Other Tabs | Close All Tabs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val canCloseOthers = openSessions.size > 1 && activeTargetId != null
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(uiTokens.sheetSurface)
                                        .clickable(enabled = canCloseOthers) {
                                            if (activeTargetId != null) {
                                                onCloseOtherTabs(activeTargetId)
                                            }
                                        }
                                        .padding(horizontal = 8.dp)
                                        .testTag("pdf_switcher_close_others_btn")
                                ) {
                                    Text(
                                        text = "Close Other Tabs",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (canCloseOthers) uiTokens.textPrimary else uiTokens.textSecondary.copy(alpha = 0.4f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val canCloseAll = openSessions.isNotEmpty()
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(uiTokens.sheetSurface)
                                        .clickable(enabled = canCloseAll, onClick = onCloseAllTabs)
                                        .padding(horizontal = 8.dp)
                                        .testTag("pdf_switcher_close_all_btn")
                                ) {
                                    Text(
                                        text = "Close all tabs",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (canCloseAll) uiTokens.danger else uiTokens.textSecondary.copy(alpha = 0.4f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Open Tabs Inset Grouped List
                        if (openSessions.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(uiTokens.tileSurface)
                                    .padding(vertical = 22.dp)
                            ) {
                                Text(
                                    text = "No open tabs",
                                    fontSize = 13.sp,
                                    color = uiTokens.textSecondary
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 320.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(uiTokens.tileSurface)
                            ) {
                                itemsIndexed(openSessions, key = { _, it -> it.sessionId }) { idx, session ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = uiTokens.divider.copy(alpha = 0.45f)
                                        )
                                    }
                                    val doc = documentsById[session.documentId]
                                    val isActive = session.sessionId == activeSessionId
                                    val rawTitle = session.tabLabel.ifBlank { doc?.title ?: "Document" }
                                    val displayTitle = stripDocumentExtension(rawTitle)
                                    val pageCount = (doc?.pageCount ?: 1).coerceAtLeast(1)

                                    val coverBitmap by produceState<Bitmap?>(initialValue = null, doc?.id) {
                                        value = if (doc != null) loadCoverThumbnail(doc) else null
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isActive) uiTokens.amberMutedContainer else Color.Transparent
                                            )
                                            .clickable {
                                                onActivateTab(session.sessionId)
                                                onDismiss()
                                            }
                                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                            .testTag("pdf_switcher_row_${session.sessionId}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(40.dp)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(uiTokens.sheetSurface)
                                                .then(
                                                    if (isActive) {
                                                        Modifier.border(
                                                            1.5.dp,
                                                            uiTokens.amberAccent,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            val bmp = coverBitmap
                                            if (bmp != null && !bmp.isRecycled) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Cover of $displayTitle",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = null,
                                                    tint = if (isActive) uiTokens.amberAccent else uiTokens.textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (session.isPinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Pinned",
                                                        tint = uiTokens.amberAccent,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                if (session.isLocked) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = "Locked",
                                                        tint = uiTokens.textSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = displayTitle,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (isActive) uiTokens.amberAccent else uiTokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("pdf_switcher_title_${session.sessionId}")
                                                )
                                            }
                                            Text(
                                                text = "p. ${session.currentPage + 1} / $pageCount" +
                                                    if (isActive) " · Active" else "",
                                                fontSize = 11.5.sp,
                                                color = if (isActive) uiTokens.amberAccent else uiTokens.textSecondary
                                            )
                                        }

                                        IconButton(
                                            onClick = { onCloseTab(session.sessionId) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_switcher_close_${session.sessionId}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(uiTokens.sheetSurface.copy(alpha = 0.8f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Close $displayTitle",
                                                    tint = uiTokens.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Sticky Amber Footer Pill (ROADMAP 4B-2c Screenshot 200749)
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentAmber,
                                contentColor = tokens.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Done",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitcherActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
