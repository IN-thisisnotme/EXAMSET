package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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

/**
 * Chunk 4B-1b Flexcil-style Tab Switcher Sheet:
 * - Preserves `PdfStudioDocumentTabStrip` when visible and toggles `^ Hide Tab Bar` without closing tabs.
 * - Offers `Close Other Tabs` and `Close all tabs` bulk actions.
 * - Scrollable rows with cover thumbnail, extensionless title, amber active highlight, and `x` close button.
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncPdfDialogSystemBars()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_tab_switcher_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row + `^ Hide Tab Bar` toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tabs (${openSessions.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.textPrimary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onToggleHideTabBar,
                                border = BorderStroke(
                                    1.dp,
                                    if (isTabBarHidden) tokens.accentAmber else tokens.border
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isTabBarHidden) tokens.accentMutedContainer else tokens.surfaceSubtle
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_hide_tab_bar_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isTabBarHidden) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = if (isTabBarHidden) tokens.accentAmber else tokens.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isTabBarHidden) "Show Tab Bar" else "Hide Tab Bar",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTabBarHidden) tokens.accentWarmYellow else tokens.textPrimary
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pdf_tab_switcher_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close tab switcher",
                                    tint = tokens.textPrimary
                                )
                            }
                        }
                    }

                    // Bulk action strip: Close Other Tabs, Close all tabs, Undo, Add, Manage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeTargetId = activeSessionId ?: openSessions.firstOrNull()?.sessionId
                        OutlinedButton(
                            onClick = {
                                if (activeTargetId != null) {
                                    onCloseOtherTabs(activeTargetId)
                                }
                            },
                            enabled = openSessions.size > 1 && activeTargetId != null,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_switcher_close_others_btn")
                        ) {
                            Text(
                                text = "Close Other Tabs",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onCloseAllTabs,
                            enabled = openSessions.isNotEmpty(),
                            border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_switcher_close_all_btn")
                        ) {
                            Text(
                                text = "Close all tabs",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.danger,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onAddFromLibrary()
                            },
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_switcher_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = tokens.accentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Doc", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                        }

                        if (closedSessionsCount > 0) {
                            OutlinedButton(
                                onClick = onReopenLastClosed,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_switcher_reopen_btn")
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reopen", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenFullTabManager()
                            },
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_switcher_manage_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Organize", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tokens.textSecondary)
                        }
                    }

                    HorizontalDivider(color = tokens.borderSubtle)

                    if (openSessions.isEmpty()) {
                        Text(
                            text = "No open tabs right now.",
                            fontSize = 12.sp,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(openSessions, key = { it.sessionId }) { session ->
                                val doc = documentsById[session.documentId]
                                val isActive = session.sessionId == activeSessionId
                                val rawTitle = session.tabLabel.ifBlank { doc?.title ?: "Document" }
                                val displayTitle = stripDocumentExtension(rawTitle)
                                val pageCount = (doc?.pageCount ?: 1).coerceAtLeast(1)

                                val coverBitmap by produceState<Bitmap?>(initialValue = null, doc?.id) {
                                    value = if (doc != null) loadCoverThumbnail(doc) else null
                                }

                                Surface(
                                    onClick = {
                                        onActivateTab(session.sessionId)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) tokens.accentMutedContainer else tokens.surfaceSubtle,
                                    border = BorderStroke(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) tokens.accentAmber else tokens.border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_switcher_row_${session.sessionId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Cover thumbnail preview
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(42.dp)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tokens.background)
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
                                                    tint = if (isActive) tokens.accentAmber else tokens.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (session.isPinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Pinned",
                                                        tint = tokens.accentAmber,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                if (session.isLocked) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = "Locked",
                                                        tint = tokens.textSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = displayTitle,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (isActive) tokens.accentWarmYellow else tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("pdf_switcher_title_${session.sessionId}")
                                                )
                                            }
                                            Text(
                                                text = "Page ${session.currentPage + 1} / $pageCount" +
                                                    if (isActive) " • Active" else "",
                                                fontSize = 11.sp,
                                                color = if (isActive) tokens.accentAmber else tokens.textSecondary
                                            )
                                        }

                                        IconButton(
                                            onClick = { onCloseTab(session.sessionId) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_switcher_close_${session.sessionId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Close $displayTitle",
                                                tint = tokens.textSecondary,
                                                modifier = Modifier.size(18.dp)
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
