package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StudyDocumentEntity
import com.example.model.HierarchicalBookmarkModel
import com.example.model.PageBookmarkItem
import com.example.model.stripDocumentExtension
import com.example.ui.coordinators.PageAnnotationSnapshot

private enum class PageOverviewFilter(val label: String) {
    ALL("ALL"),
    ANNOTATED("ANNOTATED")
}

private val FlexcilOverviewBg = Color(0xFF000000)
private val FlexcilOverviewSurface = Color(0xFF1C1C1E)
private val FlexcilOverviewBorder = Color(0xFF2C2C2E)
private val FlexcilOverviewAmber = Color(0xFFF5B731)
private val FlexcilOverviewPrimary = Color(0xFFF5F5F7)
private val FlexcilOverviewMuted = Color(0xFF8E8E93)

/**
 * Fullscreen Flexcil-style Page Overview Grid overlay (`ALL` | `ANNOTATED`)
 * opened from the top command bar's grid icon.
 * Unbacked `+` blank-page insertion and batch multi-select controls are omitted per
 * the zero-dead-control rule until page-mutation APIs exist.
 */
@Composable
internal fun PdfStudioPageOverviewOverlay(
    document: StudyDocumentEntity,
    currentPage: Int,
    namedBookmarks: List<PageBookmarkItem>,
    hierarchicalBookmarks: List<HierarchicalBookmarkModel>,
    annotationsByPage: Map<Int, PageAnnotationSnapshot>,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by rememberSaveable(document.id) { mutableStateOf(PageOverviewFilter.ALL) }

    val bookmarkPages = remember(namedBookmarks, hierarchicalBookmarks) {
        (namedBookmarks.map { it.page } +
            hierarchicalBookmarks.filter { !it.isFolder }.map { it.pageNumber }).toSet()
    }

    val displayedPages = remember(document.pageCount, annotationsByPage, filter) {
        val total = document.pageCount.coerceAtLeast(1)
        when (filter) {
            PageOverviewFilter.ALL -> (0 until total).toList()
            PageOverviewFilter.ANNOTATED -> (0 until total).filter { pageIdx ->
                val snap = annotationsByPage[pageIdx]
                snap != null && (!snap.payload.isEmpty || snap.masks.isNotEmpty())
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        SyncPdfDialogSystemBars(enabled = true)
        BackHandler(onBack = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FlexcilOverviewBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("pdf_page_overview_overlay")
        ) {
            // Top bar: `<` Back | Centered Title | Trailing `Close` pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .testTag("pdf_page_overview_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back to document",
                        tint = FlexcilOverviewPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = stripDocumentExtension(document.title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FlexcilOverviewPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 96.dp)
                )

                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, FlexcilOverviewPrimary),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .heightIn(min = 44.dp)
                        .testTag("pdf_page_overview_close_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Close",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FlexcilOverviewPrimary
                        )
                    }
                }
            }

            // Centered Filter Tabs: ALL | ANNOTATED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageOverviewFilter.entries.forEach { tab ->
                    val active = filter == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { filter = tab }
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 20.dp)
                            .testTag(
                                if (tab == PageOverviewFilter.ALL) {
                                    "pdf_page_overview_tab_all"
                                } else {
                                    "pdf_page_overview_tab_annotated"
                                }
                            ),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f, fill = false).padding(top = 10.dp, bottom = 8.dp)
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (active) FlexcilOverviewAmber else FlexcilOverviewMuted,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(if (tab == PageOverviewFilter.ALL) 34.dp else 88.dp)
                                .height(2.5.dp)
                                .background(if (active) FlexcilOverviewAmber else Color.Transparent)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = FlexcilOverviewBorder)

            if (displayedPages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FlexcilOverviewSurface)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = FlexcilOverviewAmber.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "No Annotated Pages Yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FlexcilOverviewPrimary
                        )
                        Text(
                            text = "Pages with highlights, pen notes, shapes, or study masks will appear here.",
                            fontSize = 13.sp,
                            color = FlexcilOverviewMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    contentPadding = PaddingValues(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(displayedPages, key = { it }) { pageIdx ->
                        val isCurrent = pageIdx == currentPage
                        val isBookmarked = bookmarkPages.contains(pageIdx)
                        val hasAnnotations = annotationsByPage[pageIdx]?.let {
                            !it.payload.isEmpty || it.masks.isNotEmpty()
                        } == true

                        OverviewThumbnailTile(
                            document = document,
                            pageIdx = pageIdx,
                            isCurrent = isCurrent,
                            isBookmarked = isBookmarked,
                            hasAnnotations = hasAnnotations,
                            loadThumbnail = loadThumbnail,
                            onClick = {
                                onJumpToPage(pageIdx)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewThumbnailTile(
    document: StudyDocumentEntity,
    pageIdx: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    hasAnnotations: Boolean,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onClick: () -> Unit
) {
    var thumbBitmap by remember(document.id, pageIdx) { mutableStateOf<Bitmap?>(null) }
    var attempted by remember(document.id, pageIdx) { mutableStateOf(false) }

    LaunchedEffect(document.id, pageIdx) {
        thumbBitmap = loadThumbnail(document, pageIdx)
        attempted = true
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.74f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .border(
                width = if (isCurrent) 2.5.dp else 1.dp,
                color = if (isCurrent) FlexcilOverviewAmber else FlexcilOverviewBorder,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .testTag("pdf_overview_thumb_$pageIdx")
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${pageIdx + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!attempted) {
            CircularProgressIndicator(
                color = FlexcilOverviewAmber,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(22.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = FlexcilOverviewMuted,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(24.dp)
            )
        }

        if (isBookmarked || hasAnnotations) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x991C1C1E))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasAnnotations) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(FlexcilOverviewAmber)
                    )
                }
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmarked",
                        tint = FlexcilOverviewAmber,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Surface(
            color = Color(0xD92C2C2E),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = "${pageIdx + 1}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = FlexcilOverviewPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
            )
        }
    }
}
