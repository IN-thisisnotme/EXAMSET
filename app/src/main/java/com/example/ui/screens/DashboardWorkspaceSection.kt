package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppearanceProfile
import com.example.data.AttemptEntity
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.DashboardPreferences
import com.example.data.PaperEntity
import com.example.data.effectiveCategory
import com.example.ui.LibraryIndexState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.ExamNumberGenerator
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ContinueWorkingWorkspaceCard(
    paper: PaperEntity,
    isInProgress: Boolean,
    onStartOrResume: () -> Unit,
    onOpenMaster: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val profile = tokens.profile
    val durationMins = if (paper.durationMinutes > 0) paper.durationMinutes else paper.questionCount.coerceAtLeast(30)

    val useHighlightBanner = profile == AppearanceProfile.PROFESSIONAL
    val containerColor = if (useHighlightBanner) colors.navyBanner else tokens.cardContainerColor(colors)
    val titleColor = if (useHighlightBanner) colors.navyBannerText else colors.inkBold
    val subtitleColor = if (useHighlightBanner) colors.navyBannerText.copy(alpha = 0.84f) else colors.inkMuted
    val kickerColor = if (useHighlightBanner) colors.navyBannerText.copy(alpha = 0.88f) else colors.tealDark

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (useHighlightBanner) null else tokens.cardBorderStroke(colors, highlighted = isInProgress),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("suggested_next_test_card")
    ) {
        val vPad = when (profile) {
            AppearanceProfile.ADVANCED -> tokens.spacingSm
            AppearanceProfile.COMFORTABLE -> tokens.spacingMd + 2.dp
            else -> tokens.cardPaddingVertical
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isInProgress) "CONTINUE IN PROGRESS" else "CONTINUE WORKING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = kickerColor
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = paper.title.ifBlank { "Practice Question Set" },
                    fontSize = if (profile == AppearanceProfile.ADVANCED) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = if (profile == AppearanceProfile.ADVANCED) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val setLabel = ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber)
                Text(
                    text = "$setLabel • ${paper.questionCount} Qs • $durationMins Mins • ${paper.effectiveCategory().label}",
                    fontSize = 11.5.sp,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onStartOrResume,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (useHighlightBanner) colors.teal else colors.primaryButtonBg,
                        contentColor = if (useHighlightBanner) contrastOn(colors.teal) else colors.primaryButtonText
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = tokens.minTouchTarget)
                        .testTag("suggested_next_test_cta")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isInProgress) "Resume" else "Start",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (profile != AppearanceProfile.MINIMAL && profile != AppearanceProfile.ADVANCED) {
                    TextButton(
                        onClick = onOpenMaster,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text(
                            text = "Inspect",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (useHighlightBanner) colors.navyBannerText else colors.teal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudyOverviewWorkspaceCard(
    savedPapersCount: Int,
    totalNotesCount: Int,
    totalVocabWordsCount: Int,
    libraryIndex: LibraryIndexState,
    submittedAttemptsCount: Int,
    todayAnalytics: DailyStudyAnalyticsEntity?,
    todayTestSecondsFlow: StateFlow<Long>,
    dailyGoalMinutes: Int,
    onOpenStudyAnalytics: () -> Unit,
    onOpenCustomizeDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val profile = tokens.profile
    val liveSeconds by todayTestSecondsFlow.collectAsStateWithLifecycle()

    val effectiveSeconds = maxOf(liveSeconds, todayAnalytics?.totalTestTimeSeconds ?: 0L)
    val goalSeconds = (dailyGoalMinutes.coerceAtLeast(5) * 60L)
    val goalProgress = (effectiveSeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)
    val todayLabel = remember(effectiveSeconds) {
        val h = effectiveSeconds / 3600
        val m = (effectiveSeconds % 3600) / 60
        when {
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m"
            else -> "${effectiveSeconds}s"
        }
    }

    val isEmptyLibrary = savedPapersCount == 0 &&
        totalNotesCount == 0 &&
        totalVocabWordsCount == 0 &&
        submittedAttemptsCount == 0 &&
        effectiveSeconds == 0L

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_study_overview_card")
    ) {
        if (isEmptyLibrary) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.cardPaddingHorizontal, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Study Overview",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "0m / ${dailyGoalMinutes}m",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenStudyAnalytics,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text("History", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                    }
                    IconButton(
                        onClick = onOpenCustomizeDashboard,
                        modifier = Modifier
                            .size(tokens.minTouchTarget)
                            .testTag("dashboard_customize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DashboardCustomize,
                            contentDescription = "Customize Dashboard",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Study Overview",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onOpenStudyAnalytics,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                        ) {
                            Text("History", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                        }
                        IconButton(
                            onClick = onOpenCustomizeDashboard,
                            modifier = Modifier
                                .size(tokens.minTouchTarget)
                                .testTag("dashboard_customize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DashboardCustomize,
                                contentDescription = "Customize Dashboard",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                ) {
                    OverviewMetricTile(
                        label = "Today",
                        value = todayLabel,
                        caption = "Goal ${dailyGoalMinutes}m",
                        modifier = Modifier.weight(1f)
                    )
                    OverviewMetricTile(
                        label = "Sets",
                        value = "$savedPapersCount",
                        caption = "${libraryIndex.completedPaperIds.size} done",
                        modifier = Modifier.weight(1f)
                    )
                    OverviewMetricTile(
                        label = "Study",
                        value = "$totalNotesCount",
                        caption = "$totalVocabWordsCount words",
                        modifier = Modifier.weight(1f)
                    )
                    if (profile != AppearanceProfile.MINIMAL) {
                        OverviewMetricTile(
                            label = "Tests",
                            value = "$submittedAttemptsCount",
                            caption = "${libraryIndex.weakAccuracyPapers.size} focus",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Daily Study Goal bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Daily Study Target",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkMuted
                        )
                        Text(
                            text = "${(goalProgress * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (goalProgress >= 1f) colors.green else colors.teal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(goalProgress)
                                    .fillMaxHeight()
                                    .background(
                                        if (goalProgress >= 1f) colors.green else colors.teal,
                                        RoundedCornerShape(4.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.6.dp, colors.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkMuted,
                maxLines = 1
            )
            Text(
                text = value,
                fontSize = if (tokens.profile == AppearanceProfile.ADVANCED) 14.sp else 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBold,
                maxLines = 1
            )
            Text(
                text = caption,
                fontSize = 10.sp,
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentSetsWorkspaceRow(
    recentPapers: List<PaperEntity>,
    libraryIndex: LibraryIndexState,
    currentPaperEntityId: Long?,
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val cardWidth = when (tokens.profile) {
        AppearanceProfile.ADVANCED -> 220.dp
        AppearanceProfile.COMFORTABLE -> 264.dp
        else -> 244.dp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_recent_sets_section"),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
    ) {
        Text(
            text = "Recent Question Sets",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.inkBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(recentPapers, key = { "recent_set_${it.id}" }) { paper ->
                val isCompleted = paper.id in libraryIndex.completedPaperIds
                val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                val isActive = paper.id == currentPaperEntityId
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                    border = tokens.cardBorderStroke(colors, highlighted = isActive),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                    modifier = Modifier
                        .width(cardWidth)
                        .clickable { onTakeTest(paper) }
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = tokens.cardPaddingHorizontal,
                            vertical = tokens.cardPaddingVertical
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = when {
                                    isCompleted -> colors.badgeSuccessBg
                                    isInProgress -> colors.amberLight
                                    else -> colors.tealLight
                                }
                            ) {
                                Text(
                                    text = when {
                                        isCompleted -> "Completed"
                                        isInProgress -> "In Progress"
                                        else -> ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber)
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isCompleted -> colors.badgeSuccessText
                                        isInProgress -> colors.amber
                                        else -> colors.tealDark
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${paper.questionCount} Qs",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkMuted
                            )
                        }
                        Text(
                            text = paper.title.ifBlank { "Untitled Set" },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = paper.subject.ifBlank { paper.effectiveCategory().label },
                            fontSize = 11.sp,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenMaster(paper) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                border = BorderStroke(0.8.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = tokens.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = colors.inkBold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Inspect", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            }
                            Button(
                                onClick = { onTakeTest(paper) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryButtonBg,
                                    contentColor = colors.primaryButtonText
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = tokens.minTouchTarget)
                            ) {
                                Text(
                                    text = if (isCompleted) "Review" else if (isInProgress) "Resume" else "Start",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentActivityWorkspaceCard(
    recentAttempts: List<AttemptEntity>,
    papersById: Map<Long, PaperEntity>,
    onReviewPaper: (PaperEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val dateFormat = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_recent_activity_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Recent Activity",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
            }

            recentAttempts.forEachIndexed { idx, attempt ->
                val paper = papersById[attempt.paperId]
                val timestamp = attempt.submittedAt ?: attempt.createdAt
                val dateLabel = remember(timestamp) { dateFormat.format(Date(timestamp)) }
                if (idx > 0) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = tokens.minTouchTarget)
                        .clickable(enabled = paper != null) {
                            paper?.let(onReviewPaper)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = paper?.title?.ifBlank { "Question Set #${attempt.paperId}" } ?: "Saved Assessment",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${attempt.correctCount}/${attempt.totalQuestions} correct • $dateLabel",
                            fontSize = 11.sp,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = colors.tealLight
                    ) {
                        Text(
                            text = attempt.getFormattedScore(),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardCustomizeDialog(
    currentPrefs: DashboardPreferences,
    onSave: (DashboardPreferences) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var draft by remember(currentPrefs) { mutableStateOf(currentPrefs) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(tokens.dialogRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = ExamTheme.adaptive.dialogMaxWidthDp)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(tokens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Dashboard",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(tokens.minTouchTarget)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.inkBold)
                    }
                }
                Text(
                    text = "Choose which workspace panels stay pinned on your home library dashboard.",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )

                DashboardToggleRow(
                    title = "Continue Working",
                    subtitle = "Highlights your in-progress or suggested next test",
                    checked = draft.showContinueWorking,
                    onCheckedChange = { draft = draft.copy(showContinueWorking = it) }
                )
                DashboardToggleRow(
                    title = "Study Overview",
                    subtitle = "Today's study goal, active sets, notes, and test summary",
                    checked = draft.showStudyOverview,
                    onCheckedChange = { draft = draft.copy(showStudyOverview = it) }
                )
                DashboardToggleRow(
                    title = "Quick Actions",
                    subtitle = "Fast launch strip for Knowledge, Vocabulary, PYPs, Weak Areas & PDF",
                    checked = draft.showQuickActions,
                    onCheckedChange = { draft = draft.copy(showQuickActions = it) }
                )
                DashboardToggleRow(
                    title = "Recent Question Sets",
                    subtitle = "Horizontal shelf of your recently updated papers",
                    checked = draft.showRecentSets,
                    onCheckedChange = { draft = draft.copy(showRecentSets = it) }
                )
                DashboardToggleRow(
                    title = "Recent Activity",
                    subtitle = "Latest submitted test scores and quick review links",
                    checked = draft.showRecentActivity,
                    onCheckedChange = { draft = draft.copy(showRecentActivity = it) }
                )

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onReset()
                            onDismiss()
                        },
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkMuted)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", fontWeight = FontWeight.SemiBold, color = colors.inkMuted)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text("Cancel", color = colors.inkBold)
                    }
                    Button(
                        onClick = {
                            onSave(draft)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.6.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                Text(subtitle, fontSize = 11.sp, color = colors.inkMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = contrastOn(colors.teal),
                    checkedTrackColor = colors.teal
                )
            )
        }
    }
}
