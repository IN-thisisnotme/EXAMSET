package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
// [DEPRECATED 2026-12-16] Reason: Replaced Material FilterChip, OutlinedButton, and OutlinedTextField with native iOS primitives. Restore if: reverting search panel controls to M3.
// import androidx.compose.material3.FilterChip
// import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
// import androidx.compose.material3.OutlinedButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.IosFilterPill
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SearchSnippetHighlight
import com.example.model.StudyDocIndexSummary
import com.example.model.StudyDocSearchFilters
import com.example.model.StudyDocSearchMatch
import com.example.model.StudyDocSearchProgress
import com.example.model.StudyDocSearchScope
import com.example.model.StudyDocSearchSource
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioSearchPanel(
    queryDraft: String,
    activeQuery: String,
    filters: StudyDocSearchFilters,
    results: List<StudyDocSearchMatch>,
    activeResultIndex: Int,
    isSearching: Boolean,
    isStale: Boolean,
    progress: StudyDocSearchProgress,
    indexSummary: StudyDocIndexSummary,
    currentDocId: String,
    currentPage: Int,
    totalPages: Int,
    onQueryDraftChange: (String) -> Unit,
    onUpdateFilters: (StudyDocSearchFilters) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onCancelSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectMatch: (Int) -> Unit,
    onStepMatch: (Int) -> Unit,
    onStartOrResumeIndexing: () -> Unit,
    onPauseIndexing: () -> Unit,
    onInvalidateCurrentPage: () -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var rangeStartText by remember(filters.pageRangeStart, totalPages) {
        mutableStateOf(filters.pageRangeStart.toString())
    }
    var rangeEndText by remember(filters.pageRangeEnd, totalPages) {
        mutableStateOf(filters.pageRangeEnd.coerceAtLeast(filters.pageRangeStart).toString())
    }

    Surface(
        color = if (colors.isDark) colors.surfaceElevated else colors.surface,
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("pdf_search_panel")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Query Row + Find / Stop + Prev / Next + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    IosTextField(
                        value = queryDraft,
                        onValueChange = onQueryDraftChange,
                        placeholder = stringResource(R.string.pdf_search_placeholder),
                        leading = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                        },
                        trailing = if (queryDraft.isNotEmpty() || activeQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = {
                                        onQueryDraftChange("")
                                        onClearSearch()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_search_clear_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.pdf_search_clear),
                                        tint = colors.inkMuted
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (queryDraft.isNotBlank()) onSubmitSearch(queryDraft)
                        }),
                        modifier = Modifier.testTag("pdf_in_doc_search_input")
                    )
                }

                if (isSearching) {
                    IosTintedButton(
                        onClick = onCancelSearch,
                        contentColor = colors.red,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_in_doc_search_stop_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.pdf_search_stop_btn),
                            color = colors.red,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = { onSubmitSearch(queryDraft) },
                        enabled = queryDraft.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_in_doc_search_submit_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.pdf_search_find_btn),
                            fontWeight = FontWeight.SemiBold,
                            color = contrastOn(colors.teal)
                        )
                    }
                }

                IconButton(
                    onClick = onClosePanel,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_search_close_panel_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close search panel", tint = colors.inkMuted)
                }
            }

            // Scope Pills (5 Scopes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudyDocSearchScope.entries.forEach { scopeOption ->
                    val selected = filters.scope == scopeOption
                    IosFilterPill(
                        label = scopeOption.label,
                        selected = selected,
                        onClick = {
                            onUpdateFilters(
                                filters.copy(
                                    scope = scopeOption,
                                    pageRangeEnd = if (filters.pageRangeEnd <= 1 && totalPages > 1) totalPages else filters.pageRangeEnd
                                )
                            )
                        },
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_search_scope_${scopeOption.wireName.lowercase()}")
                    )
                }
            }

            // Optional Page Range Inputs
            if (filters.scope == StudyDocSearchScope.PAGE_RANGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.width(100.dp)) {
                        IosTextField(
                            value = rangeStartText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                rangeStartText = clean
                                clean.toIntOrNull()?.let { startVal ->
                                    onUpdateFilters(filters.copy(pageRangeStart = startVal))
                                }
                            },
                            label = "From p.",
                            placeholder = "1",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.testTag("pdf_search_range_start")
                        )
                    }
                    Text("–", fontWeight = FontWeight.Bold, color = colors.inkMuted)
                    Box(modifier = Modifier.width(100.dp)) {
                        IosTextField(
                            value = rangeEndText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                rangeEndText = clean
                                clean.toIntOrNull()?.let { endVal ->
                                    onUpdateFilters(filters.copy(pageRangeEnd = endVal))
                                }
                            },
                            label = "To p.",
                            placeholder = "$totalPages",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.testTag("pdf_search_range_end")
                        )
                    }
                    Text(
                        text = "(1–$totalPages)",
                        fontSize = 11.sp,
                        color = colors.inkMuted
                    )
                }
            }

            // Match Filters & Sources
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IosFilterPill(
                    label = "Exact Phrase",
                    selected = filters.exactPhrase,
                    onClick = { onUpdateFilters(filters.copy(exactPhrase = !filters.exactPhrase)) },
                    fontSize = 11.sp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_search_filter_exact")
                )
                IosFilterPill(
                    label = "Whole Word",
                    selected = filters.wholeWord,
                    onClick = { onUpdateFilters(filters.copy(wholeWord = !filters.wholeWord)) },
                    fontSize = 11.sp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_search_filter_whole_word")
                )
                IosFilterPill(
                    label = "Match Case",
                    selected = filters.caseSensitive,
                    onClick = { onUpdateFilters(filters.copy(caseSensitive = !filters.caseSensitive)) },
                    fontSize = 11.sp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_search_filter_case")
                )

                StudyDocSearchSource.entries.forEach { src ->
                    val enabled = src in filters.sources
                    IosFilterPill(
                        label = src.label,
                        selected = enabled,
                        selectedContainerColor = colors.amberLight,
                        selectedContentColor = colors.amber,
                        onClick = {
                            val next = if (enabled) {
                                (filters.sources - src).ifEmpty { setOf(src) }
                            } else {
                                filters.sources + src
                            }
                            onUpdateFilters(filters.copy(sources = next))
                        },
                        fontSize = 11.sp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_search_source_${src.wireName.lowercase()}")
                    )
                }
            }

            // Background Index Status & Controls
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(tokens.controlRadius),
                border = BorderStroke(0.8.dp, colors.borderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val statusText = when {
                            indexSummary.isIndexing ->
                                "Indexing ${indexSummary.indexedPages}/${indexSummary.totalPages} pages (${indexSummary.indexedNativePages} native, ${indexSummary.indexedOcrPages} OCR)…"
                            indexSummary.totalPages > 0 && indexSummary.noSelectableTextPages == indexSummary.totalPages ->
                                "No selectable text or OCR text detected (${indexSummary.totalPages}p)."
                            indexSummary.notIndexedPages > 0 ->
                                "Indexed ${indexSummary.indexedPages}/${indexSummary.totalPages} • ${indexSummary.notIndexedPages} not indexed yet"
                            else ->
                                "Fully indexed: ${indexSummary.indexedNativePages} native, ${indexSummary.indexedOcrPages} OCR, ${indexSummary.noSelectableTextPages} no selectable text"
                        }
                        Text(
                            text = statusText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (indexSummary.isIndexing || isSearching) {
                                TextButton(
                                    onClick = onPauseIndexing,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_index_pause_btn")
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.red)
                                    Spacer(Modifier.width(3.dp))
                                    Text(stringResource(R.string.pdf_index_pause_btn), fontSize = 11.sp, color = colors.red, fontWeight = FontWeight.Bold)
                                }
                            } else if (indexSummary.notIndexedPages > 0 || indexSummary.failedPages > 0) {
                                TextButton(
                                    onClick = onStartOrResumeIndexing,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_index_resume_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.tealDark)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (indexSummary.indexedPages > 0) {
                                            stringResource(R.string.pdf_index_resume_btn)
                                        } else {
                                            stringResource(R.string.pdf_index_build_btn)
                                        },
                                        fontSize = 11.sp,
                                        color = colors.tealDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            TextButton(
                                onClick = onInvalidateCurrentPage,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_index_recheck_page_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.inkBold)
                                Spacer(Modifier.width(3.dp))
                                Text(stringResource(R.string.pdf_index_recheck_page), fontSize = 10.5.sp, color = colors.inkBold)
                            }
                        }
                    }

                    if (isSearching || indexSummary.isIndexing) {
                        val denom = progress.totalPages.coerceAtLeast(indexSummary.totalPages).coerceAtLeast(1)
                        val done = maxOf(progress.scannedPages, indexSummary.indexedPages).coerceAtMost(denom)
                        LinearProgressIndicator(
                            progress = { done.toFloat() / denom.toFloat() },
                            color = colors.teal,
                            trackColor = colors.borderLight,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Stale Banner
            if (isStale && activeQuery.isNotBlank()) {
                Surface(
                    color = colors.amberLight,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.pdf_search_stale_banner),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.amber,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onSubmitSearch(activeQuery) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_search_refresh_stale_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.pdf_search_refresh_btn),
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.amber
                            )
                        }
                    }
                }
            }

            // Results Stepper & Grouped Match List
            if (activeQuery.isNotBlank() && !isSearching && results.isEmpty()) {
                Text(
                    text = if (indexSummary.notIndexedPages > 0 && filters.scope != StudyDocSearchScope.CURRENT_PAGE) {
                        "No matches found yet in indexed pages (${indexSummary.notIndexedPages} page(s) still not indexed yet)."
                    } else if (indexSummary.noSelectableTextPages == indexSummary.totalPages && indexSummary.totalPages > 0) {
                        "No matches for \"$activeQuery\". Document has no selectable text or OCR text detected."
                    } else {
                        "No matches for \"$activeQuery\" in current scope & filters."
                    },
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
            } else if (results.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val displayIndex = if (activeResultIndex in results.indices) activeResultIndex + 1 else 0
                    Text(
                        text = "${results.size} match(es) • Showing $displayIndex / ${results.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        modifier = Modifier.testTag("pdf_search_result_counter")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onStepMatch(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_search_prev_match_btn")
                        ) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = stringResource(R.string.pdf_search_prev_match),
                                tint = colors.tealDark
                            )
                        }
                        IconButton(
                            onClick = { onStepMatch(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_search_next_match_btn")
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = stringResource(R.string.pdf_search_next_match),
                                tint = colors.tealDark
                            )
                        }
                    }
                }

                val indexedHits = remember(results) {
                    results.mapIndexed { idx, hit -> idx to hit }
                }
                val groupedByDoc = remember(indexedHits, currentDocId) {
                    indexedHits.groupBy { (_, hit) ->
                        hit.documentId.ifBlank { currentDocId } to hit.documentTitle.ifBlank { "Active Document" }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    groupedByDoc.forEach { (docKey, docHits) ->
                        if (groupedByDoc.size > 1 || docKey.first != currentDocId) {
                            Text(
                                text = "${docKey.second} (${docHits.size})",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.tealDark,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        docHits.take(40).forEach { (globalIdx, hit) ->
                            val isSelected = globalIdx == activeResultIndex
                            val isCurrentPos = hit.documentId.ifBlank { currentDocId } == currentDocId &&
                                hit.pageNumber == currentPage
                            Surface(
                                onClick = { onSelectMatch(globalIdx) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = when {
                                    isSelected -> colors.tealLight
                                    isCurrentPos -> colors.surfaceVariant
                                    else -> colors.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 0.8.dp,
                                    color = if (isSelected) colors.teal else colors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_search_hit_$globalIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(tokens.pillRadius),
                                        color = when (hit.sourceKind) {
                                            StudyDocSearchSource.NOTE,
                                            StudyDocSearchSource.BOOKMARK -> colors.amberLight
                                            else -> colors.tealLight
                                        }
                                    ) {
                                        Text(
                                            text = "p.${hit.pageNumber + 1} • ${hit.source}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (hit.sourceKind) {
                                                StudyDocSearchSource.NOTE,
                                                StudyDocSearchSource.BOOKMARK -> colors.amber
                                                else -> colors.tealDark
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    HighlightedSnippetText(
                                        snippet = hit.snippet,
                                        ranges = hit.highlightRanges,
                                        modifier = Modifier.weight(1f)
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

@Composable
private fun HighlightedSnippetText(
    snippet: String,
    ranges: List<SearchSnippetHighlight>,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val annotated = remember(snippet, ranges, colors.inkBold, colors.amberLight, colors.amber) {
        buildAnnotatedString {
            if (ranges.isEmpty()) {
                append(snippet)
            } else {
                var cursor = 0
                for (r in ranges.sortedBy { it.start }) {
                    val safeStart = r.start.coerceIn(cursor, snippet.length)
                    val safeEnd = r.endExclusive.coerceIn(safeStart, snippet.length)
                    if (safeStart > cursor) {
                        append(snippet.substring(cursor, safeStart))
                    }
                    if (safeEnd > safeStart) {
                        withStyle(
                            SpanStyle(
                                background = colors.amberLight,
                                color = colors.inkBold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append(snippet.substring(safeStart, safeEnd))
                        }
                    }
                    cursor = safeEnd
                }
                if (cursor < snippet.length) {
                    append(snippet.substring(cursor))
                }
            }
        }
    }
    Text(
        text = annotated,
        fontSize = 11.5.sp,
        color = colors.inkBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
