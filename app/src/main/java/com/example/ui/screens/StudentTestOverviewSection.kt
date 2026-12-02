package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AttemptEntity
import com.example.model.MsqScoringPolicy
import com.example.model.QuestionPaper
import com.example.ui.ExamTimerMode
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AnswerKeyMatcher
import com.example.util.ExamNumberGenerator
import kotlinx.coroutines.flow.StateFlow

/**
 * Screen 1: Exam Landing Overview & Instructions.
 * Displays exam details and prevents the test from starting until user clicks "Start Test".
 */
@Composable
internal fun ExamStartOverviewView(
    paper: QuestionPaper,
    answers: Map<Int, String>,
    timeSpentSeconds: Long,
    timerMode: ExamTimerMode,
    customTimeLimitMinutes: Int,
    positiveMarks: Double = 4.0,
    negativeMarks: Double = 1.0,
    unattendedMarks: Double = 0.0,
    attempts: List<AttemptEntity>,
    todayTestSeconds: Long,
    dailyGoalMinutes: Int,
    shuffleOptions: Boolean,
    examInterfaceMode: ExamInterfaceMode = ExamInterfaceMode.TCS_CBT,
    onSelectExamInterfaceMode: (ExamInterfaceMode) -> Unit = {},
    onToggleShuffleOptions: (Boolean) -> Unit,
    onSetTimerMode: (ExamTimerMode) -> Unit,
    onSetCustomTimeLimit: (Int) -> Unit,
    onStartExam: () -> Unit,
    onResumeExam: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenPsychometrics: () -> Unit = {},
    onLoadAttempt: (AttemptEntity) -> Unit,
    onScanOmr: () -> Unit = {},
    timeSpentSecondsFlow: StateFlow<Long>? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val totalQuestions = paper.questions.size
    val hasUnfinishedSession = answers.isNotEmpty()
    val overviewListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "student:overview:${paper.id}"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactLandscape = maxHeight < 520.dp && maxWidth > maxHeight
        val isExpandedTablet = maxWidth >= 840.dp
        val outerHPadding = when {
            isExpandedTablet -> tokens.spacingLg
            isCompactLandscape -> tokens.spacingMd
            else -> tokens.spacingMd
        }

        LazyColumn(
            state = overviewListState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isExpandedTablet) 960.dp else 860.dp)
                .padding(horizontal = outerHPadding),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Header Title Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation)
                ) {
                    Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.tealLight
                            ) {
                                Text(
                                    text = ExamNumberGenerator.formatSetDisplayLabel(paper.metadata.setNumber),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.teal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val cttTint = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                TextButton(
                                    onClick = onOpenPsychometrics,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp), tint = cttTint)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Item CTT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cttTint)
                                }
                                if (attempts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    TextButton(
                                        onClick = onOpenHistory,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("History (${attempts.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = paper.metadata.title.ifBlank { "MCQ Practice Examination" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )

                        val sub = paper.metadata.subject.ifBlank { "General Studies" }
                        val topic = paper.metadata.topic
                        Text(
                            text = if (topic.isNotBlank()) "$sub • $topic" else sub,
                            fontSize = 13.sp,
                            color = colors.muted
                        )
                    }
                }
            }

            // Today's Study & Test Timer Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAnalytics() }
                        .testTag("today_timer_overview_card"),
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(1.dp), colors.teal.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Today's Test Study Tracker",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.tealLight,
                                border = BorderStroke(0.8.dp, colors.teal)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Historical Analysis",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.teal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        TodayTrackerTimeLeaf(
                            todayTestSecondsFlow = todayTestSecondsFlow,
                            fallbackSeconds = todayTestSeconds,
                            dailyGoalMinutes = dailyGoalMinutes
                        )
                    }
                }
            }

            // 4 Key Exam Metrics
            item {
                val maxMarksVal = totalQuestions * positiveMarks
                val formattedMaxMarks = String.format(java.util.Locale.US, "%.2f", maxMarksVal)
                val formattedPenalty = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricCard(
                        label = "Questions",
                        value = "$totalQuestions",
                        icon = Icons.Default.Info,
                        tint = colors.teal,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Marks",
                        value = formattedMaxMarks,
                        icon = Icons.Default.CheckCircle,
                        tint = colors.green,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = if (timerMode == ExamTimerMode.COUNTDOWN) "Limit" else "Mode",
                        value = if (timerMode == ExamTimerMode.COUNTDOWN) "${customTimeLimitMinutes}m" else "Open",
                        icon = if (timerMode == ExamTimerMode.COUNTDOWN) Icons.Default.HourglassBottom else Icons.Default.Timer,
                        tint = colors.teal,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Penalty",
                        value = formattedPenalty,
                        icon = Icons.Default.Remove,
                        tint = colors.red,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Scoring Scheme Info Strip (Font-Scale Safe)
            item {
                val formattedPenalty = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                val formattedPos = if (positiveMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", positiveMarks) else String.format(java.util.Locale.US, "+%.2f", positiveMarks)
                val formattedUnk = if (unattendedMarks > 0.0) {
                    if (unattendedMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", unattendedMarks)
                    else String.format(java.util.Locale.US, "-%.2f", unattendedMarks)
                } else {
                    "0.00"
                }
                val msqCount = remember(paper.questions) { paper.questions.count { AnswerKeyMatcher.isMultiSelect(it) } }
                val effectiveMsqPolicy = paper.metadata.msqScoringPolicy

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$formattedPos Correct  •  $formattedPenalty Incorrect  •  $formattedUnk Unattended",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.tealLight.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "Net Scoring",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (msqCount > 0) {
                            val policyLabel = if (effectiveMsqPolicy == MsqScoringPolicy.PARTIAL_STRICT) {
                                "Partial Credit (zero wrong selections)"
                            } else {
                                "All-or-Nothing"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.amberLight,
                                border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckBox,
                                        contentDescription = null,
                                        tint = colors.amber,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Contains $msqCount MSQ (Multiple-Select) item${if (msqCount == 1) "" else "s"} • Grading: $policyLabel",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.amber,
                                        softWrap = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Examination Interface Style Selector: TCS iON CBT Mode vs Scrollable Paper Mode
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.2.dp, colors.teal.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val cbtBg = if (colors.isDark) Color(0xFF172554) else Color(0xFFEFF6FF)
                        val cbtBorder = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
                        val cbtAccent = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF2563EB)
                        val cbtTitle = if (colors.isDark) Color(0xFFDBEAFE) else Color(0xFF1E3A8A)
                        val cbtSub = if (colors.isDark) Color(0xFFBFDBFE) else Color(0xFF1E40AF)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Exam Interface Style",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (examInterfaceMode == ExamInterfaceMode.TCS_CBT) cbtBg else colors.tealLight,
                                border = BorderStroke(0.8.dp, if (examInterfaceMode == ExamInterfaceMode.TCS_CBT) cbtBorder else colors.teal)
                            ) {
                                Text(
                                    text = if (examInterfaceMode == ExamInterfaceMode.TCS_CBT) "Standard CBT Mode" else "Scrollable Paper",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (examInterfaceMode == ExamInterfaceMode.TCS_CBT) cbtAccent else colors.teal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isCbtSelected = examInterfaceMode == ExamInterfaceMode.TCS_CBT
                            Surface(
                                onClick = { onSelectExamInterfaceMode(ExamInterfaceMode.TCS_CBT) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCbtSelected) cbtBg else colors.surfaceVariant,
                                border = BorderStroke(
                                    width = if (isCbtSelected) 2.dp else 1.dp,
                                    color = if (isCbtSelected) cbtBorder else colors.border
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Standard CBT Mode",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isCbtSelected) cbtTitle else colors.inkBold
                                        )
                                        Icon(
                                            imageVector = if (isCbtSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isCbtSelected) cbtAccent else colors.muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Single question viewport, Save & Next delay, Review & Next, and 5-state palette.",
                                        fontSize = 11.sp,
                                        color = if (isCbtSelected) cbtSub else colors.muted,
                                        lineHeight = 15.sp
                                    )
                                }
                            }

                            val isScrollSelected = examInterfaceMode == ExamInterfaceMode.SCROLLABLE_PAPER
                            Surface(
                                onClick = { onSelectExamInterfaceMode(ExamInterfaceMode.SCROLLABLE_PAPER) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isScrollSelected) colors.tealLight.copy(alpha = 0.5f) else colors.surfaceVariant,
                                border = BorderStroke(
                                    width = if (isScrollSelected) 2.dp else 1.dp,
                                    color = if (isScrollSelected) colors.teal else colors.border
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Scrollable Paper",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isScrollSelected) colors.tealDark else colors.inkBold
                                        )
                                        Icon(
                                            imageVector = if (isScrollSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isScrollSelected) colors.teal else colors.muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Continuous all-in-one question feed with immediate option selection.",
                                        fontSize = 11.sp,
                                        color = if (isScrollSelected) colors.tealDark else colors.muted,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Test Timer & Session Configuration Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.2.dp, colors.teal.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (timerMode == ExamTimerMode.COUNTDOWN) Icons.Default.HourglassBottom else Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Test Timer & Mode Setup",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.tealLight
                            ) {
                                Text(
                                    text = if (timerMode == ExamTimerMode.COUNTDOWN) "Timed Countdown" else "Open Stopwatch",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.teal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceVariant, RoundedCornerShape(10.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetTimerMode(ExamTimerMode.COUNTDOWN) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (timerMode == ExamTimerMode.COUNTDOWN) colors.surface else Color.Transparent,
                                border = if (timerMode == ExamTimerMode.COUNTDOWN) BorderStroke(1.dp, colors.border) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.HourglassBottom,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (timerMode == ExamTimerMode.COUNTDOWN) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Countdown",
                                        fontSize = 12.sp,
                                        fontWeight = if (timerMode == ExamTimerMode.COUNTDOWN) FontWeight.Bold else FontWeight.Medium,
                                        color = if (timerMode == ExamTimerMode.COUNTDOWN) colors.inkBold else colors.muted,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetTimerMode(ExamTimerMode.STOPWATCH) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (timerMode == ExamTimerMode.STOPWATCH) colors.surface else Color.Transparent,
                                border = if (timerMode == ExamTimerMode.STOPWATCH) BorderStroke(1.dp, colors.border) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (timerMode == ExamTimerMode.STOPWATCH) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Stopwatch",
                                        fontSize = 12.sp,
                                        fontWeight = if (timerMode == ExamTimerMode.STOPWATCH) FontWeight.Bold else FontWeight.Medium,
                                        color = if (timerMode == ExamTimerMode.STOPWATCH) colors.inkBold else colors.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (timerMode == ExamTimerMode.COUNTDOWN) {
                            Text(
                                text = "Set Custom Time Limit (in minutes)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            var timeInputText by remember(customTimeLimitMinutes) {
                                mutableStateOf(customTimeLimitMinutes.toString())
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val newVal = (customTimeLimitMinutes - 5).coerceAtLeast(1)
                                        onSetCustomTimeLimit(newVal)
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(colors.surfaceVariant, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease 5m", tint = colors.inkBold)
                                }

                                OutlinedTextField(
                                    value = timeInputText,
                                    onValueChange = { input ->
                                        val filtered = input.filter { it.isDigit() }.take(3)
                                        timeInputText = filtered
                                        filtered.toIntOrNull()?.let { min ->
                                            if (min in 1..360) {
                                                onSetCustomTimeLimit(min)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(8.dp),
                                    trailingIcon = {
                                        Text("min", fontSize = 12.sp, color = colors.muted, modifier = Modifier.padding(end = 8.dp))
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.teal,
                                        unfocusedBorderColor = colors.border,
                                        focusedTextColor = colors.inkBold,
                                        unfocusedTextColor = colors.inkBold
                                    )
                                )

                                IconButton(
                                    onClick = {
                                        val newVal = (customTimeLimitMinutes + 5).coerceAtMost(360)
                                        onSetCustomTimeLimit(newVal)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(colors.surfaceVariant, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase 5m", tint = colors.inkBold)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Quick Presets:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.muted
                            )
                            Spacer(modifier = Modifier.height(5.dp))

                            val presets = listOf(
                                15 to "15m",
                                30 to "30m",
                                45 to "45m",
                                60 to "60m",
                                120 to "120m",
                                totalQuestions.coerceAtLeast(1) to "Auto ($totalQuestions m)"
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(presets) { (mins, label) ->
                                    val isSelected = customTimeLimitMinutes == mins
                                    Surface(
                                        modifier = Modifier.clickable { onSetCustomTimeLimit(mins) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) colors.tealLight else colors.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isSelected) colors.teal else colors.border)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.teal else colors.inkBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val pace = (customTimeLimitMinutes.toFloat() / totalQuestions.coerceAtLeast(1))
                            val formattedPace = String.format(java.util.Locale.US, "%.1f", pace)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.tealLight.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = colors.teal, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Estimated pace: ~$formattedPace min/question. Examination auto-submits when countdown reaches 00:00.",
                                        fontSize = 11.sp,
                                        color = colors.teal,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.tealLight.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Open stopwatch practice. Time counts up from 00:00 without cutoff pressure until you submit.",
                                        fontSize = 11.5.sp,
                                        color = colors.teal,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Option Shuffling Toggle Row
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (shuffleOptions) colors.tealLight.copy(alpha = 0.5f) else colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (shuffleOptions) colors.teal.copy(alpha = 0.6f) else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            tint = if (shuffleOptions) colors.teal else colors.inkBold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Shuffle Options for Mock Test",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (shuffleOptions)
                                            "Active: Options A–D randomized during test to prevent position memorization. Automatically restores original order on submit so answer keys & solutions match perfectly."
                                        else "Standard: Options presented in original input order (A, B, C, D).",
                                        fontSize = 11.sp,
                                        color = if (shuffleOptions) colors.tealDark else colors.muted,
                                        lineHeight = 15.sp
                                    )
                                }

                                Switch(
                                    checked = shuffleOptions,
                                    onCheckedChange = onToggleShuffleOptions,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.surface,
                                        checkedTrackColor = colors.teal,
                                        uncheckedThumbColor = colors.muted,
                                        uncheckedTrackColor = colors.surfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Instructions Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Examination Guidelines",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        InstructionBullet(
                            number = "1",
                            title = "Practice at your own pace",
                            description = "Timer starts as soon as you tap 'Start Test'. You can pause or exit anytime with your answers safely preserved."
                        )
                        InstructionBullet(
                            number = "2",
                            title = "Interactive answer selection",
                            description = "Tap Option A, B, C, or D to record an answer. Tap the chosen option again if you wish to clear or skip it."
                        )
                        val bulletPos = if (positiveMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", positiveMarks) else String.format(java.util.Locale.US, "+%.2f", positiveMarks)
                        val bulletNeg = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                        val bulletUnk = if (unattendedMarks > 0.0) {
                            if (unattendedMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", unattendedMarks)
                            else String.format(java.util.Locale.US, "-%.2f", unattendedMarks)
                        } else {
                            "0.00"
                        }
                        InstructionBullet(
                            number = "3",
                            title = "Net Scoring & Penalty Scheme",
                            description = "Correct: $bulletPos mark(s). Incorrect: $bulletNeg mark(s). Unattended: $bulletUnk mark(s). Final score reflects exact net marks earned."
                        )
                        InstructionBullet(
                            number = "4",
                            title = "One-Time Scoring & Review Mode",
                            description = "Official test score is evaluated once upon submission. Attending or correcting questions in review mode allows study practice without altering your official score. Retake the full test to re-evaluate."
                        )
                        InstructionBullet(
                            number = "5",
                            title = "Targeted retry & review logs",
                            description = "Incorrect questions are logged for review and remain in the review log even after revision. Launch focused retries without re-doing the entire test."
                        )
                    }
                }
            }

            // Previous Attempt Banner if available
            if (attempts.isNotEmpty()) {
                val latest = attempts.first()
                val maxPossibleScore = latest.totalQuestions * positiveMarks
                val pct = if (maxPossibleScore > 0) ((latest.score / maxPossibleScore) * 100).toInt().coerceIn(0, 100) else 0
                val formattedMaxScore = String.format(java.util.Locale.US, "%.2f", maxPossibleScore)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.tealLight),
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Previous Attempt", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                                Text(
                                    "Score: ${latest.getFormattedScore()} / $formattedMaxScore ($pct%)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkBold
                                )
                            }
                            OutlinedButton(
                                onClick = { onLoadAttempt(latest) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, colors.teal),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.teal)
                            ) {
                                Text("Review Solutions", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Unfinished session resume option
            if (hasUnfinishedSession) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.2.dp, colors.teal)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Unfinished Test Session",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.teal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val effectiveResumeSeconds = timeSpentSecondsFlow?.collectAsStateWithLifecycle()?.value ?: timeSpentSeconds
                            val m = effectiveResumeSeconds / 60
                            val s = effectiveResumeSeconds % 60
                            Text(
                                text = "You have ${answers.size} answered questions (${String.format(java.util.Locale.US, "%02d:%02d", m, s)} elapsed). Would you like to resume or start fresh?",
                                fontSize = 12.sp,
                                color = colors.ink
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onStartExam,
                                    modifier = Modifier
                                        .widthIn(min = 120.dp)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(
                                        text = "Start Fresh",
                                        fontSize = 12.sp,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = onResumeExam,
                                    modifier = Modifier
                                        .widthIn(min = 140.dp)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryButtonBg,
                                        contentColor = colors.primaryButtonText
                                    )
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Resume Test",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Main Primary Start Test Button & Scan Physical OMR Sheet Button
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartExam,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("start_test_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.navyBanner,
                                contentColor = contrastOn(colors.navyBanner, darkContent = colors.inkBold, lightContent = Color.White)
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = tokens.cardElevation)
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (timerMode == ExamTimerMode.COUNTDOWN) Icons.Default.HourglassBottom else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val modePrefix = if (examInterfaceMode == ExamInterfaceMode.TCS_CBT) "Start TCS CBT Exam" else "Start Scrollable Exam"
                                Text(
                                    text = if (timerMode == ExamTimerMode.COUNTDOWN) {
                                        "$modePrefix (${customTimeLimitMinutes}m)"
                                    } else {
                                        modePrefix
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val omrPink = if (colors.isDark) Color(0xFFF472B6) else Color(0xFFBE185D)
                        OutlinedButton(
                            onClick = onScanOmr,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("scan_physical_omr_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, omrPink.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = omrPink
                            )
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DocumentScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = omrPink
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Scan Filled OMR Sheet",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = omrPink
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
}

@Composable
internal fun MetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.controlRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.spacingSm, vertical = tokens.spacingSm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
            Text(text = label, fontSize = 10.sp, color = colors.muted)
        }
    }
}

@Composable
internal fun InstructionBullet(
    number: String,
    title: String,
    description: String
) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(20.dp),
            shape = CircleShape,
            color = colors.tealLight
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = number, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.teal)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
            Text(text = description, fontSize = 11.5.sp, color = colors.muted, lineHeight = 16.sp)
        }
    }
}

@Composable
internal fun TodayTrackerTimeLeaf(
    todayTestSecondsFlow: StateFlow<Long>?,
    fallbackSeconds: Long,
    dailyGoalMinutes: Int
) {
    val colors = ExamTheme.colors
    val todaySeconds = todayTestSecondsFlow?.collectAsStateWithLifecycle()?.value ?: fallbackSeconds

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            val hours = todaySeconds / 3600
            val minutes = (todaySeconds % 3600) / 60
            val seconds = todaySeconds % 60
            val timeStr = if (hours > 0) {
                String.format(java.util.Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
            } else {
                String.format(java.util.Locale.US, "%dm %02ds", minutes, seconds)
            }
            Text(
                text = timeStr,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.teal,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
            Text(
                text = "Total test practice today • Goal: ${dailyGoalMinutes}m",
                fontSize = 11.5.sp,
                color = colors.muted
            )
        }

        val goalSeconds = dailyGoalMinutes * 60L
        val fraction = if (goalSeconds > 0) (todaySeconds.toFloat() / goalSeconds).coerceIn(0f, 1f) else 0f
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${(fraction * 100).toInt()}% Goal",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (fraction >= 1f) colors.green else colors.teal
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .width(80.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (fraction >= 1f) colors.green else colors.teal,
                trackColor = colors.border
            )
        }
    }
}
