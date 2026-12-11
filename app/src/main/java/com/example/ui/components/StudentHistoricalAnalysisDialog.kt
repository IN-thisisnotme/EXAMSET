package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AttemptPacingSummary
import com.example.data.DailyStudyAnalyticsEntity
import com.example.ui.theme.ExamTheme
import com.example.util.TrustedTimeManager
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StudentHistoricalAnalysisDialog(
    todayTestSeconds: Long = 0L,
    todayAnalytics: DailyStudyAnalyticsEntity?,
    historicalRecords: List<DailyStudyAnalyticsEntity>,
    dailyGoalMinutes: Int,
    isTestCurrentlyRunning: Boolean,
    onSetDailyGoalMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    pacingSummary: AttemptPacingSummary? = null,
    immersiveSystemBars: Boolean = false
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current

    // Pulsing indicator for currently active exam session (honors reduced motion)
    val pulseDuration = tokens.motionDurationMs(800)
    val pulseAlpha = if (pulseDuration == 0) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(pulseDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        animated
    }

    val initialTodaySeconds = remember(todayTestSecondsFlow, todayTestSeconds) {
        todayTestSecondsFlow?.value ?: todayTestSeconds
    }

    // Anchor "today" to TrustedTimeManager so device clock drifts never misalign daily activity
    val trustedNowMillis = remember(todayAnalytics) {
        TrustedTimeManager.getTrustedTimeMillis()
    }
    val activeTodayEntity = remember(initialTodaySeconds, todayAnalytics, dailyGoalMinutes, trustedNowMillis) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(trustedNowMillis))
        val base = todayAnalytics ?: DailyStudyAnalyticsEntity(dateString = todayStr)
        base.copy(
            totalTestTimeSeconds = initialTodaySeconds,
            dailyGoalSeconds = dailyGoalMinutes * 60L
        )
    }

    // Prepare complete historical list including today
    val fullHistoryList = remember(activeTodayEntity, historicalRecords) {
        val todayStr = activeTodayEntity.dateString
        val filtered = historicalRecords.filter { it.dateString != todayStr }
        listOf(activeTodayEntity) + filtered
    }

    // Calculate all-time aggregate stats
    val totalAllTimeSeconds = remember(fullHistoryList) {
        fullHistoryList.sumOf { it.totalTestTimeSeconds }
    }
    val totalAllTimeTests = remember(fullHistoryList) {
        fullHistoryList.sumOf { it.testsCompletedCount }
    }
    val totalAllTimeQuestions = remember(fullHistoryList) {
        fullHistoryList.sumOf { it.questionsAttemptedCount }
    }
    val totalAllTimeCorrect = remember(fullHistoryList) {
        fullHistoryList.sumOf { it.correctAnswersCount }
    }
    val allTimeAccuracy = remember(totalAllTimeQuestions, totalAllTimeCorrect) {
        if (totalAllTimeQuestions > 0) {
            (totalAllTimeCorrect.toFloat() / totalAllTimeQuestions) * 100f
        } else 0f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        SyncImmersiveDialogSystemBars(enabled = immersiveSystemBars, lightSystemBars = !colors.isDark)
        Surface(
            modifier = modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(tokens.dialogRadius)),
            shape = RoundedCornerShape(tokens.dialogRadius),
            color = colors.surface,
            border = BorderStroke(1.2.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(tokens.spacingMd)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.tealLight,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(tokens.spacingSm))
                        Column {
                            Text(
                                text = "Study & Test Analytics",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Daily timer & historical progress",
                                fontSize = 11.5.sp,
                                color = colors.muted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(tokens.minTouchTarget)
                            .testTag("close_analytics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Analytics",
                            tint = colors.inkBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(tokens.spacingSm))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
                ) {
                    // --- SECTION 1: TODAY'S LIVE TIMER CARD (Leaf-isolated collector) ---
                    item {
                        TodayLiveTimerCard(
                            todaySecondsFlow = todayTestSecondsFlow,
                            fallbackTodaySeconds = initialTodaySeconds,
                            todayEntity = activeTodayEntity,
                            dailyGoalMinutes = dailyGoalMinutes,
                            isCurrentlyActive = isTestCurrentlyRunning,
                            pulseAlpha = pulseAlpha,
                            onSetDailyGoal = onSetDailyGoalMinutes
                        )
                    }

                    if (pacingSummary != null && pacingSummary.hasPacingData) {
                        item {
                            PerQuestionPacingCard(pacingSummary = pacingSummary)
                        }
                    }

                    // --- SECTION 2: MULTI-WEEK HORIZONTAL SWIPE ACTIVITY TRACKER ---
                    item {
                        WeeklyActivityPagerCard(
                            historyList = fullHistoryList,
                            dailyGoalMinutes = dailyGoalMinutes,
                            trustedNowMillis = trustedNowMillis
                        )
                    }

                    // --- SECTION 3: ALL-TIME INSIGHTS METRICS ---
                    item {
                        AllTimeSummaryCard(
                            totalSeconds = totalAllTimeSeconds,
                            totalTests = totalAllTimeTests,
                            totalQuestions = totalAllTimeQuestions,
                            overallAccuracy = allTimeAccuracy,
                            activeDaysCount = fullHistoryList.count { it.totalTestTimeSeconds > 0 }
                        )
                    }

                    // --- SECTION 4: HISTORICAL DAILY LOGS LIST ---
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily History Log",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "${fullHistoryList.size} recorded day(s)",
                                fontSize = 11.5.sp,
                                color = colors.muted
                            )
                        }
                    }

                    items(fullHistoryList) { record ->
                        DailyHistoryRecordItem(
                            record = record,
                            isToday = record.dateString == activeTodayEntity.dateString
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Action Bar: Share Study Report & Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val liveTodaySecs = todayTestSecondsFlow?.value ?: activeTodayEntity.totalTestTimeSeconds
                            val report = buildStudyReportText(
                                activeToday = activeTodayEntity.copy(totalTestTimeSeconds = liveTodaySecs),
                                totalSeconds = totalAllTimeSeconds,
                                totalTests = totalAllTimeTests,
                                totalQuestions = totalAllTimeQuestions,
                                overallAccuracy = allTimeAccuracy
                            )
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Study Analytics Report", report))
                            Toast.makeText(context, "Study analytics report copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("copy_study_report_button"),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        border = BorderStroke(1.dp, colors.teal)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy Report",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.teal
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("dismiss_analytics_button"),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal)
                    ) {
                        Text(
                            text = "Done",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Hero Card: Today's Live Study Timer, Target Progress & Daily Stats
 */
@Composable
private fun TodayLiveTimerCard(
    todaySecondsFlow: StateFlow<Long>?,
    fallbackTodaySeconds: Long,
    todayEntity: DailyStudyAnalyticsEntity,
    dailyGoalMinutes: Int,
    isCurrentlyActive: Boolean,
    pulseAlpha: Float,
    onSetDailyGoal: (Int) -> Unit
) {
    val todaySeconds = todaySecondsFlow?.collectAsStateWithLifecycle()?.value ?: fallbackTodaySeconds
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val goalSeconds = dailyGoalMinutes * 60L
    val progressFraction = if (goalSeconds > 0) {
        (todaySeconds.toFloat() / goalSeconds).coerceIn(0f, 1f)
    } else 0f
    val isGoalAchieved = todaySeconds >= goalSeconds && goalSeconds > 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        border = tokens.cardBorderStroke(colors, highlighted = true, highlightColor = if (isGoalAchieved) colors.green else colors.teal.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            // Live Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrentlyActive) colors.green.copy(alpha = pulseAlpha)
                                else colors.teal
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCurrentlyActive) "LIVE TEST SESSION TICKING" else "TODAY'S APP TEST TIMER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrentlyActive) colors.green else colors.teal
                    )
                }

                if (isGoalAchieved) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.greenLight
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Goal Reached!",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.green
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Big Digital Timer Display
            val hours = todaySeconds / 3600
            val minutes = (todaySeconds % 3600) / 60
            val seconds = todaySeconds % 60
            val formattedTime = if (hours > 0) {
                String.format(Locale.getDefault(), "%02dh : %02dm : %02ds", hours, minutes, seconds)
            } else {
                String.format(Locale.getDefault(), "%02dm : %02ds", minutes, seconds)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = formattedTime,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = com.example.ui.theme.MonospaceFontFamily,
                        color = colors.inkBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Total student test & practice time today",
                        fontSize = 11.5.sp,
                        color = colors.muted
                    )
                }

                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Goal Progress Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val spentMins = todaySeconds / 60
                    Text(
                        text = "Daily Goal: ${spentMins}m / ${dailyGoalMinutes}m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    val percent = (progressFraction * 100).toInt()
                    Text(
                        text = "$percent%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isGoalAchieved) colors.green else colors.teal
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (isGoalAchieved) colors.green else colors.teal,
                    trackColor = colors.border
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Goal Presets Selector Chips
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Goal:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.width(8.dp))
                val presets = listOf(15, 30, 45, 60, 90)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)) {
                    items(presets) { mins ->
                        val isSelected = dailyGoalMinutes == mins
                        Surface(
                            modifier = Modifier
                                .heightIn(min = tokens.minTouchTarget)
                                .clickable { onSetDailyGoal(mins) },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isSelected) colors.tealLight else colors.surface,
                            border = BorderStroke(1.dp, if (isSelected) colors.teal else colors.border)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${mins}m",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.teal else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Today's 4 Sub-Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetricTile(
                    label = "Tests Done",
                    value = "${todayEntity.testsCompletedCount}",
                    icon = Icons.Default.Quiz,
                    tint = colors.teal,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Questions",
                    value = "${todayEntity.questionsAttemptedCount}",
                    icon = Icons.Default.HourglassTop,
                    tint = colors.teal,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Correct",
                    value = "${todayEntity.correctAnswersCount}",
                    icon = Icons.Default.CheckCircle,
                    tint = colors.green,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Accuracy",
                    value = if (todayEntity.questionsAttemptedCount > 0) {
                        "${todayEntity.accuracyPercentage.toInt()}%"
                    } else "—",
                    icon = Icons.Default.EmojiEvents,
                    tint = if (todayEntity.accuracyPercentage >= 70f) colors.green else colors.teal,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Multi-Week Horizontal Swipeable Activity Tracker
 * Swipe backward across past weeks and forward up to the current 7-day window anchored on TrustedTimeManager.
 */
@Composable
private fun WeeklyActivityPagerCard(
    historyList: List<DailyStudyAnalyticsEntity>,
    dailyGoalMinutes: Int,
    trustedNowMillis: Long
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val goalSeconds = dailyGoalMinutes * 60L
    val coroutineScope = rememberCoroutineScope()

    val historyByDate = remember(historyList) {
        historyList.associateBy { it.dateString }
    }

    val totalWeeks = remember(historyList, trustedNowMillis) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayCal = Calendar.getInstance().apply {
            timeInMillis = trustedNowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val oldestDateMillis = historyList.mapNotNull { rec ->
            try {
                sdf.parse(rec.dateString)?.time
            } catch (_: Exception) {
                null
            }
        }.minOrNull()
        val oldestWeekOffset = if (oldestDateMillis != null && oldestDateMillis < todayCal.timeInMillis) {
            val diffDays = ((todayCal.timeInMillis - oldestDateMillis) / (24L * 60L * 60L * 1000L)).toInt()
            (diffDays / 7).coerceAtLeast(0)
        } else {
            0
        }
        maxOf(52, oldestWeekOffset + 2)
    }

    val currentWeekPage = totalWeeks - 1
    val pagerState = rememberPagerState(
        initialPage = currentWeekPage,
        pageCount = { totalWeeks }
    )
    val currentWeekOffset = (currentWeekPage - pagerState.currentPage).coerceAtLeast(0)

    val weekRangeLabel = remember(currentWeekOffset, trustedNowMillis) {
        val rangeFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
        val startCal = Calendar.getInstance().apply {
            timeInMillis = trustedNowMillis
            add(Calendar.DAY_OF_YEAR, -(currentWeekOffset * 7 + 6))
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = trustedNowMillis
            add(Calendar.DAY_OF_YEAR, -(currentWeekOffset * 7))
        }
        val dateRange = "${rangeFormat.format(startCal.time)} – ${rangeFormat.format(endCal.time)}"
        when (currentWeekOffset) {
            0 -> "$dateRange • Current Week"
            1 -> "$dateRange • Last Week"
            else -> "$dateRange • ${currentWeekOffset}w Ago"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_activity_pager_card"),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        border = tokens.cardBorderStroke(colors)
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Activity Tracker",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = weekRangeLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.teal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (currentWeekOffset > 0) {
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(currentWeekPage)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.tealLight,
                            border = BorderStroke(0.8.dp, colors.teal),
                            modifier = Modifier.testTag("jump_current_week_chip")
                        ) {
                            Text(
                                text = "Current Week",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Goal: ${dailyGoalMinutes}m/day",
                            fontSize = 11.sp,
                            color = colors.muted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier
                            .size(tokens.minTouchTarget)
                            .testTag("previous_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Week",
                            tint = if (pagerState.currentPage > 0) colors.inkBold else colors.muted.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < currentWeekPage) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage < currentWeekPage,
                        modifier = Modifier
                            .size(tokens.minTouchTarget)
                            .testTag("next_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Week",
                            tint = if (pagerState.currentPage < currentWeekPage) colors.inkBold else colors.muted.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_activity_horizontal_pager")
            ) { pageIndex ->
                val pageWeekOffset = (currentWeekPage - pageIndex).coerceAtLeast(0)
                val weekDays = remember(pageWeekOffset, historyByDate, trustedNowMillis) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val dayLabelFormat = SimpleDateFormat("EEE", Locale.getDefault())
                    val list = mutableListOf<DayChartItem>()

                    for (i in 6 downTo 0) {
                        val daysAgo = pageWeekOffset * 7 + i
                        val dateCal = Calendar.getInstance().apply {
                            timeInMillis = trustedNowMillis
                            add(Calendar.DAY_OF_YEAR, -daysAgo)
                        }
                        val dateStr = sdf.format(dateCal.time)
                        val isToday = pageWeekOffset == 0 && i == 0
                        val dayLabel = if (isToday) "Today" else dayLabelFormat.format(dateCal.time)
                        val seconds = historyByDate[dateStr]?.totalTestTimeSeconds ?: 0L

                        list.add(
                            DayChartItem(
                                dateString = dateStr,
                                dayLabel = dayLabel,
                                seconds = seconds,
                                isToday = isToday
                            )
                        )
                    }
                    list
                }

                val maxSecondsInWeek = remember(weekDays, goalSeconds) {
                    val peak = weekDays.maxOfOrNull { it.seconds } ?: 0L
                    maxOf(peak, goalSeconds, 1800L) // at least 30m scale
                }
                val weekTotalSeconds = remember(weekDays) { weekDays.sumOf { it.seconds } }
                val activeDaysInWeek = remember(weekDays) { weekDays.count { it.seconds > 0L } }

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Fixed-height 7-day bars container prevents layout jumping on empty weeks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weekDays.forEach { dayItem ->
                            val barFraction = if (maxSecondsInWeek > 0) {
                                (dayItem.seconds.toFloat() / maxSecondsInWeek).coerceIn(0.06f, 1f)
                            } else 0.06f

                            val isMetGoal = dayItem.seconds >= goalSeconds && goalSeconds > 0

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                val mins = dayItem.seconds / 60
                                Text(
                                    text = if (mins > 0) "${mins}m" else "0m",
                                    fontSize = 9.5.sp,
                                    fontWeight = if (dayItem.isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (dayItem.isToday) colors.teal else colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height((80 * barFraction).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            when {
                                                dayItem.isToday -> colors.teal
                                                isMetGoal -> colors.green
                                                dayItem.seconds > 0 -> colors.teal.copy(alpha = 0.5f)
                                                else -> colors.border.copy(alpha = 0.6f)
                                            }
                                        )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = dayItem.dayLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (dayItem.isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (dayItem.isToday) colors.teal else colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Fixed-height footer guarantees identical card height across empty and active weeks
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (weekTotalSeconds == 0L) {
                            Text(
                                text = "No study activity logged for this week",
                                fontSize = 11.sp,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val wHours = weekTotalSeconds / 3600
                            val wMins = (weekTotalSeconds % 3600) / 60
                            val wFormatted = if (wHours > 0) "${wHours}h ${wMins}m" else "${wMins}m"
                            Text(
                                text = "Week total: $wFormatted • $activeDaysInWeek active day(s) • Swipe for history",
                                fontSize = 11.sp,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class DayChartItem(
    val dateString: String,
    val dayLabel: String,
    val seconds: Long,
    val isToday: Boolean
)

/**
 * All-Time Overall Analytics Summary
 */
@Composable
private fun AllTimeSummaryCard(
    totalSeconds: Long,
    totalTests: Int,
    totalQuestions: Int,
    overallAccuracy: Float,
    activeDaysCount: Int
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val formattedLifetime = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        border = tokens.cardBorderStroke(colors)
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            Text(
                text = "Lifetime Study Highlights",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
            Spacer(modifier = Modifier.height(tokens.spacingSm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
            ) {
                LifetimeStatCard(
                    title = "Total Time",
                    value = formattedLifetime,
                    subtitle = "$activeDaysCount active day(s)",
                    modifier = Modifier.weight(1f)
                )
                LifetimeStatCard(
                    title = "Tests Solved",
                    value = "$totalTests",
                    subtitle = "$totalQuestions questions",
                    modifier = Modifier.weight(1f)
                )
                LifetimeStatCard(
                    title = "Avg Accuracy",
                    value = if (totalQuestions > 0) "${overallAccuracy.toInt()}%" else "—",
                    subtitle = "Historical score",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LifetimeStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.surfaceVariant,
        border = tokens.cardBorderStroke(colors)
    ) {
        Column(modifier = Modifier.padding(tokens.spacingSm)) {
            Text(title, fontSize = 11.sp, color = colors.muted, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Individual Historical Record Item
 */
@Composable
private fun DailyHistoryRecordItem(
    record: DailyStudyAnalyticsEntity,
    isToday: Boolean
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val formattedDate = formatHistoryDate(record.dateString, isToday)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) colors.tealLight.copy(alpha = 0.4f) else tokens.cardContainerColor(colors)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        border = tokens.cardBorderStroke(colors, highlighted = isToday)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formattedDate,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    if (isToday) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.teal
                        ) {
                            Text(
                                text = "TODAY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${record.testsCompletedCount} test(s) • ${record.questionsAttemptedCount} Qs attempted",
                    fontSize = 11.5.sp,
                    color = colors.muted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = record.formatDuration(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }
                }

                if (record.questionsAttemptedCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val acc = record.accuracyPercentage.toInt()
                    Text(
                        text = "$acc% accuracy",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (acc >= 70) colors.green else colors.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        modifier = modifier.heightIn(min = 60.dp),
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.surface,
        border = tokens.cardBorderStroke(colors)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .wrapContentHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
            Text(
                text = label,
                fontSize = 9.sp,
                color = colors.muted,
                maxLines = 2,
                softWrap = true,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatHistoryDate(dateStr: String, isToday: Boolean): String {
    if (isToday) return "Today"
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = parser.parse(dateStr)
        if (date != null) {
            val formatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
            formatter.format(date)
        } else {
            dateStr
        }
    } catch (e: Exception) {
        dateStr
    }
}

@Composable
fun PerQuestionPacingCard(
    pacingSummary: AttemptPacingSummary,
    modifier: Modifier = Modifier
) {
    if (!pacingSummary.hasPacingData) return
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    fun formatSecs(secs: Double): String {
        val rounded = kotlin.math.round(secs).toLong()
        return if (rounded >= 60L) "${rounded / 60}m ${rounded % 60}s" else "${rounded}s"
    }

    fun formatExactSecs(secs: Long): String {
        return if (secs >= 60L) "${secs / 60}m ${secs % 60}s" else "${secs}s"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("per_question_pacing_card"),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
        border = tokens.cardBorderStroke(colors)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Per-Question Pacing Insights",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.tealLight
                ) {
                    Text(
                        text = "${pacingSummary.trackedQuestionsCount} Qs tracked",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LifetimeStatCard(
                    title = "Avg / Question",
                    value = formatSecs(pacingSummary.averageSecondsPerQuestion),
                    subtitle = "Total ${formatExactSecs(pacingSummary.totalTrackedSeconds)}",
                    modifier = Modifier.weight(1f)
                )
                LifetimeStatCard(
                    title = "Correct Avg",
                    value = pacingSummary.correctAvgSeconds?.let { formatSecs(it) } ?: "—",
                    subtitle = "Answered right",
                    modifier = Modifier.weight(1f)
                )
                LifetimeStatCard(
                    title = "Incorrect Avg",
                    value = pacingSummary.incorrectAvgSeconds?.let { formatSecs(it) } ?: "—",
                    subtitle = "Time-sink check",
                    modifier = Modifier.weight(1f)
                )
            }

            if (pacingSummary.slowestQuestions.isNotEmpty()) {
                Text(
                    text = "Slowest Questions",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pacingSummary.slowestQuestions.forEach { entry ->
                        val (statusLabel, statusTint) = when (entry.isCorrect) {
                            true -> "Correct" to colors.green
                            false -> "Wrong" to colors.red
                            null -> "Skipped" to colors.muted
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(0.8.dp, colors.borderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.tealLight
                                ) {
                                    Text(
                                        text = "Q${entry.questionNum}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.teal,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = entry.questionPreview.ifBlank { "Question ${entry.questionNum}" },
                                    fontSize = 11.5.sp,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = statusTint.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusTint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatExactSecs(entry.secondsSpent),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.MonospaceFontFamily,
                                    color = colors.inkBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildStudyReportText(
    activeToday: DailyStudyAnalyticsEntity,
    totalSeconds: Long,
    totalTests: Int,
    totalQuestions: Int,
    overallAccuracy: Float
): String {
    val todayHours = activeToday.totalTestTimeSeconds / 3600
    val todayMinutes = (activeToday.totalTestTimeSeconds % 3600) / 60
    val todaySeconds = activeToday.totalTestTimeSeconds % 60
    val todayFormatted = "${todayHours}h ${todayMinutes}m ${todaySeconds}s"

    val totalHours = totalSeconds / 3600
    val totalMins = (totalSeconds % 3600) / 60

    return buildString {
        appendLine("📊 *ExamSet Student Test & Study Report*")
        appendLine("📅 Date: ${activeToday.dateString}")
        appendLine("⏱️ Today's Test Time: $todayFormatted")
        appendLine("📝 Tests Completed Today: ${activeToday.testsCompletedCount}")
        appendLine("⚡ Questions Solved Today: ${activeToday.questionsAttemptedCount}")
        appendLine("🎯 Today's Accuracy: ${activeToday.accuracyPercentage.toInt()}%")
        appendLine("---------------------------------")
        appendLine("📈 All-Time Test Practice Time: ${totalHours}h ${totalMins}m")
        appendLine("📚 All-Time Tests Completed: $totalTests")
        appendLine("💡 All-Time Questions Practiced: $totalQuestions")
        appendLine("🏆 All-Time Overall Accuracy: ${overallAccuracy.toInt()}%")
    }
}
