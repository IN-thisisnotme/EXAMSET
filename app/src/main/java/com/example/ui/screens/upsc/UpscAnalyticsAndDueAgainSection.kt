package com.example.ui.screens.upsc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UpscDueAgainItem
import com.example.model.UpscDueAgainReason
import com.example.model.UpscPaperTarget
import com.example.model.UpscPrelimsAnalyticsSummary
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import kotlin.math.max

private enum class DueAgainFilterMode(val code: String, val label: String) {
    ALL("all", "All"),
    MISTAKES("mistakes", "Mistakes"),
    BOOKMARKS("bookmarks", "Bookmarked")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UpscAnalyticsSection(
    summary: UpscPrelimsAnalyticsSummary,
    onCreateNewSet: () -> Unit,
    onOpenPyqWithSearch: (String) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var selectedConcept by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upsc_analytics_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (summary.totalIndexedQuestions == 0) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "No Prelims Analytics Data Yet",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Import question papers or complete tests to compute real Subject Weightage, Yearly PYQ Trends, Repeat Concepts, and Second Thoughts telemetry.",
                        fontSize = 12.sp,
                        color = colors.inkMuted
                    )
                    Button(
                        onClick = onCreateNewSet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal,
                            contentColor = contrastOn(colors.teal)
                        ),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("upsc_analytics_empty_create_btn")
                    ) {
                        Text("Import or Create Paper", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        // Top KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsKpiCard(
                label = "Indexed Qs",
                value = summary.totalIndexedQuestions.toString(),
                subtitle = "Distinct stems",
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiCard(
                label = "PYQ Tagged",
                value = summary.pyqQuestionsCount.toString(),
                subtitle = "With year metadata",
                modifier = Modifier.weight(1f)
            )
            val netDelta = summary.secondThoughtSummary.netDeltaCount
            val netText = if (netDelta > 0) "+$netDelta" else netDelta.toString()
            AnalyticsKpiCard(
                label = "2nd Thought Net",
                value = netText,
                subtitle = "${summary.secondThoughtSummary.totalChanges} edits",
                modifier = Modifier.weight(1f)
            )
        }

        // Second Thoughts Cumulative Card
        val st = summary.secondThoughtSummary
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upsc_analytics_second_thoughts_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Second Thoughts Telemetry",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
                if (st.totalChanges == 0) {
                    Text(
                        text = "Complete exams where you revise initial choices to measure whether second thoughts help or hurt your Prelims accuracy.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadgeTile(
                            label = "Helped",
                            value = "+${st.helpedCount}",
                            bg = colors.green.copy(alpha = 0.14f),
                            fg = colors.green,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeTile(
                            label = "Hurt",
                            value = "-${st.hurtCount}",
                            bg = colors.red.copy(alpha = 0.14f),
                            fg = colors.red,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeTile(
                            label = "Neutral",
                            value = st.neutralCount.toString(),
                            bg = colors.surfaceVariant,
                            fg = colors.inkBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Subject Weightage Breakdown
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upsc_analytics_subject_weightage_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Subject Weightage & Accuracy",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
                summary.subjectWeightage.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.subjectName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = buildString {
                                    append("${entry.totalQuestions} Qs (${entry.sharePercent}%)")
                                    if (entry.attemptedQuestions > 0) {
                                        append(" • ${entry.accuracyPercent}% acc")
                                    }
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(tokens.pillRadius))
                                .background(colors.surfaceVariant)
                        ) {
                            val fraction = (entry.sharePercent / 100f).coerceIn(0.03f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction)
                                    .clip(RoundedCornerShape(tokens.pillRadius))
                                    .background(
                                        if (entry.paperTarget == UpscPaperTarget.CSAT_PAPER_II) colors.amber else colors.teal
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Yearly PYQ Trends
        if (summary.yearlyTrends.isNotEmpty()) {
            val maxYearTotal = remember(summary.yearlyTrends) {
                max(1, summary.yearlyTrends.maxOf { it.totalCount })
            }
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upsc_analytics_yearly_trends_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Yearly PYQ Trends",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold
                        )
                    }
                    summary.yearlyTrends.forEach { trend ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = trend.year.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                modifier = Modifier.width(42.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(tokens.pillRadius))
                                    .background(colors.surfaceVariant)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                    if (trend.gsCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(trend.gsCount.toFloat() / maxYearTotal.toFloat())
                                                .background(colors.teal)
                                        )
                                    }
                                    if (trend.csatCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(trend.csatCount.toFloat() / maxYearTotal.toFloat())
                                                .background(colors.amber)
                                        )
                                    }
                                    val rem = maxYearTotal - trend.totalCount
                                    if (rem > 0) {
                                        Spacer(
                                            modifier = Modifier.weight(rem.toFloat() / maxYearTotal.toFloat())
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${trend.totalCount} (GS ${trend.gsCount} / CSAT ${trend.csatCount})",
                                fontSize = 10.5.sp,
                                color = colors.inkMuted
                            )
                        }
                    }
                }
            }
        }

        // Repeat-Concept Radar
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upsc_analytics_repeat_concepts_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Repeat-Concept Radar",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
                if (summary.repeatConcepts.isEmpty()) {
                    Text(
                        text = "No recurring concepts detected across multiple distinct questions yet. Import additional papers to cross-link themes.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summary.repeatConcepts.forEach { concept ->
                            val isSelected = selectedConcept == concept.concept
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedConcept = if (isSelected) null else concept.concept
                                },
                                label = {
                                    Text(
                                        text = "${concept.concept} (${concept.frequency})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.teal,
                                    selectedLabelColor = contrastOn(colors.teal),
                                    containerColor = colors.surfaceVariant,
                                    labelColor = colors.inkBold
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    val activeConcept = summary.repeatConcepts.firstOrNull { it.concept == selectedConcept }
                    if (activeConcept != null) {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Concept \"${activeConcept.concept}\" appears in ${activeConcept.frequency} questions",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                if (activeConcept.sampleQuestionPreview.isNotBlank()) {
                                    Text(
                                        text = "Sample: ${activeConcept.sampleQuestionPreview}...",
                                        fontSize = 11.sp,
                                        color = colors.inkMuted
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onOpenPyqWithSearch(activeConcept.concept) },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("View Matching PYQs", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
internal fun UpscDueAgainSection(
    queue: List<UpscDueAgainItem>,
    onDrillDueAgain: (List<UpscDueAgainItem>) -> Unit,
    onToggleMistakeResolved: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenPaper: (Long) -> Unit,
    onOpenCustomBuilder: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var filterMode by rememberSaveable { mutableStateOf(DueAgainFilterMode.ALL) }

    val mistakeCount = remember(queue) { queue.count { it.isUnresolvedMistake } }
    val bookmarkCount = remember(queue) { queue.count { it.isBookmarked } }
    val filteredQueue = remember(queue, filterMode) {
        when (filterMode) {
            DueAgainFilterMode.ALL -> queue
            DueAgainFilterMode.MISTAKES -> queue.filter { it.isUnresolvedMistake }
            DueAgainFilterMode.BOOKMARKS -> queue.filter { it.isBookmarked }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upsc_due_again_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Due Again Revision Queue",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "${queue.size} items (${mistakeCount} unresolved mistakes, ${bookmarkCount} bookmarks)",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    if (filteredQueue.isNotEmpty()) {
                        Button(
                            onClick = { onDrillDueAgain(filteredQueue) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.teal,
                                contentColor = contrastOn(colors.teal)
                            ),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("upsc_due_again_drill_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Drill (${filteredQueue.size.coerceAtMost(25)})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        DueAgainFilterMode.ALL to "All (${queue.size})",
                        DueAgainFilterMode.MISTAKES to "Mistakes ($mistakeCount)",
                        DueAgainFilterMode.BOOKMARKS to "Bookmarked ($bookmarkCount)"
                    ).forEach { (mode, label) ->
                        val active = filterMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { filterMode = mode },
                            label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.teal,
                                selectedLabelColor = contrastOn(colors.teal),
                                containerColor = colors.surfaceVariant,
                                labelColor = colors.inkBold
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("upsc_due_filter_${mode.code}")
                        )
                    }
                }
            }
        }

        if (filteredQueue.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (queue.isEmpty()) "Revision Queue Clear" else "No Items in This Filter",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Wrong answers from submitted tests and bookmarked questions appear here until resolved or unbookmarked.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                    OutlinedButton(
                        onClick = onOpenCustomBuilder,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open Custom Builder", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            filteredQueue.take(60).forEach { item ->
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(0.9.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upsc_due_item_${item.questionKey}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = colors.teal.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.subjectName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (item.year != null) {
                                    Surface(
                                        shape = RoundedCornerShape(tokens.pillRadius),
                                        color = colors.surfaceVariant
                                    ) {
                                        Text(
                                            text = item.year.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            val reasonBg = when (item.reason) {
                                UpscDueAgainReason.BOTH -> colors.red.copy(alpha = 0.14f)
                                UpscDueAgainReason.UNRESOLVED_MISTAKE -> colors.amber.copy(alpha = 0.16f)
                                UpscDueAgainReason.BOOKMARKED -> colors.teal.copy(alpha = 0.14f)
                            }
                            val reasonFg = when (item.reason) {
                                UpscDueAgainReason.BOTH -> colors.red
                                UpscDueAgainReason.UNRESOLVED_MISTAKE -> colors.amber
                                UpscDueAgainReason.BOOKMARKED -> colors.tealDark
                            }
                            Surface(
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = reasonBg
                            ) {
                                Text(
                                    text = item.reason.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = reasonFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = item.question.question,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "Source: ${item.paperTitle}",
                            fontSize = 10.5.sp,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.isUnresolvedMistake) {
                                OutlinedButton(
                                    onClick = { onToggleMistakeResolved(item.questionKey) },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("upsc_due_resolve_${item.questionKey}")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("I understand this now", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { onToggleBookmark(item.questionKey) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("upsc_due_bookmark_${item.questionKey}")
                            ) {
                                Icon(
                                    imageVector = if (item.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (item.isBookmarked) "Remove bookmark" else "Bookmark question",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenPaper(item.paperId) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = "Open paper", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.cardRadius),
        color = colors.surface,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBold
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = colors.tealDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatBadgeTile(
    label: String,
    value: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = fg)
            Text(text = label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}
