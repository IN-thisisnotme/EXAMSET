package com.example.ui.screens.brainlab

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BrainLabActivity
import com.example.model.BrainLabPillar
import com.example.model.BrainLabSettings
import com.example.model.BrainLabStats
import com.example.model.LogicGamesSavedStore
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosCircularIconButton
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import java.util.Locale

@Composable
fun BrainLabIosTopBar(
    activeActivity: BrainLabActivity?,
    breakBudgetActive: Boolean,
    budgetRemainingSeconds: Int,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val colors = ExamTheme.colors
    val barBg = if (colors.isDark) colors.background else colors.surfaceVariant.copy(alpha = 0.55f)
    val navBg = if (activeActivity != null) colors.surface else barBg

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(navBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (activeActivity != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onBack)
                        .padding(horizontal = 6.dp)
                        .semantics { contentDescription = "Back to Brain Lab Hub" }
                        .testTag("brain_lab_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = colors.tealDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Lab",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 84.dp)
                ) {
                    Text(
                        text = activeActivity.title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = activeActivity.pillar.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onBack)
                        .padding(horizontal = 6.dp)
                        .semantics { contentDescription = "Close Brain Lab" }
                        .testTag("brain_lab_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = colors.tealDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Back",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                if (breakBudgetActive) {
                    val m = budgetRemainingSeconds / 60
                    val s = budgetRemainingSeconds % 60
                    val budgetDone = budgetRemainingSeconds <= 0
                    Surface(
                        shape = CircleShape,
                        color = if (budgetDone) colors.amberLight else colors.tealLight,
                        border = BorderStroke(0.6.dp, (if (budgetDone) colors.amber else colors.teal).copy(alpha = 0.45f)),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(
                            text = if (budgetDone) "Done" else String.format(Locale.US, "%d:%02d", m, s),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (budgetDone) colors.amber else colors.tealDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                IosCircularIconButton(
                    icon = Icons.Default.Tune,
                    contentDescription = "Brain Lab Settings",
                    onClick = onOpenSettings,
                    tint = colors.inkBold,
                    modifier = Modifier.testTag("brain_lab_settings_btn")
                )

                if (activeActivity == null) {
                    IosCircularIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close Brain Lab",
                        onClick = onClose,
                        tint = colors.inkBold,
                        modifier = Modifier.testTag("brain_lab_close_btn")
                    )
                }
            }
        }

        if (activeActivity != null) {
            IosHairlineDivider()
        }
    }
}

@Composable
fun BrainLabIosHubContent(
    stats: BrainLabStats,
    settings: BrainLabSettings,
    selectedPillar: BrainLabPillar,
    breakBudgetActive: Boolean,
    budgetRemainingSeconds: Int,
    onSelectPillar: (BrainLabPillar) -> Unit,
    onToggleBreakBudget: () -> Unit,
    onLaunchActivity: (BrainLabActivity) -> Unit,
    scrollMemory: RouteScrollMemoryStore,
    logicGamesSavedStore: LogicGamesSavedStore = LogicGamesSavedStore()
) {
    val colors = ExamTheme.colors
    val activities = remember(selectedPillar) {
        BrainLabActivity.entries.filter { it.pillar == selectedPillar }
    }
    val hubListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "overlay:brain_lab:${selectedPillar.name}"
    )

    LazyColumn(
        state = hubListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Native iOS Large Title Header
        item(key = "ios_large_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Brain & Calm Lab",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = colors.inkBold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Offline exam-transfer drills, logic puzzles & recovery resets",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
            }
        }

        // Section 1: Break Budget & Personal Summary (iOS Inset Grouped)
        item(key = "budget_and_summary") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionLabel("FOCUS BUDGET & PERSONAL SUMMARY")
                IosInsetGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Switch, onClick = onToggleBreakBudget)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("brain_lab_budget_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.Timer,
                            tint = if (breakBudgetActive) colors.amber else colors.teal
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Quick ${settings.preferredBudgetMinutes}m Warmup Budget",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = if (breakBudgetActive) {
                                    val m = budgetRemainingSeconds / 60
                                    val s = budgetRemainingSeconds % 60
                                    if (budgetRemainingSeconds <= 0) {
                                        "Break budget finished — ready for core study"
                                    } else {
                                        String.format(Locale.US, "Active · %d:%02d left", m, s)
                                    }
                                } else {
                                    "Time-boxed break so drills stay purposeful"
                                },
                                fontSize = 12.sp,
                                color = if (breakBudgetActive) colors.tealDark else colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = breakBudgetActive,
                            onCheckedChange = { onToggleBreakBudget() }
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IosMetricItem(label = "N-Back", value = "${stats.bestNBackTier}×", accent = colors.tealDark)
                        IosVerticalHairline()
                        IosMetricItem(label = "Rev Corsi", value = "${stats.bestCorsiReverseSpan}", accent = colors.inkBold)
                        IosVerticalHairline()
                        IosMetricItem(label = "Streak", value = "${stats.bestReasoningStreak}", accent = colors.amber)
                        IosVerticalHairline()
                        IosMetricItem(label = "Sudoku", value = "${stats.sudokuSolved}", accent = colors.tealDark)
                        IosVerticalHairline()
                        IosMetricItem(label = "Logic", value = "${stats.relatedLogicSolved}", accent = colors.green)
                        IosVerticalHairline()
                        IosMetricItem(label = "Calm", value = "${stats.calmSessionsCompleted + stats.zenGridsCompleted}", accent = colors.teal)
                    }
                }
            }
        }

        // Section 2: Segmented Pillar Picker
        item(key = "pillar_segmented") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.88f))
                        .border(0.6.dp, colors.border.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrainLabPillar.entries.forEach { pillar ->
                            val isSelected = selectedPillar == pillar
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    if (colors.isDark) colors.surfaceElevated else colors.surface
                                } else {
                                    Color.Transparent
                                },
                                label = "brainPillarBg"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bgColor)
                                    .clickable(role = Role.Tab) { onSelectPillar(pillar) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("brain_pillar_${pillar.name}")
                            ) {
                                Text(
                                    text = pillarShortLabel(pillar),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) colors.inkBold else colors.inkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Grouped Activity Rows (Apple Settings / Health style)
        item(key = "activities_group_${selectedPillar.name}") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionLabel("${selectedPillar.badge} · ${selectedPillar.title.uppercase(Locale.US)}")
                IosInsetGroupCard {
                    activities.forEachIndexed { index, activity ->
                        if (index > 0) {
                            IosHairlineDivider(startIndent = 58.dp)
                        }
                        val (actIcon, actTint) = activityIconAndTint(activity, colors)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable(role = Role.Button) { onLaunchActivity(activity) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("brain_activity_${activity.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IosIconBadge(icon = actIcon, tint = actTint)

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = activity.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activity.shortSummary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.5.sp,
                                    color = colors.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Transfer: ${activity.examTransfer}",
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (logicGamesSavedStore.hasInProgress(activity)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.teal.copy(alpha = 0.14f),
                                            modifier = Modifier.testTag("brain_activity_in_progress_${activity.name}")
                                        ) {
                                            Text(
                                                text = "In progress",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.tealDark,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${activity.defaultBudgetMinutes}m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkMuted,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open ${activity.title}",
                                    tint = colors.muted.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${selectedPillar.subtitle} · 100% offline deterministic verification.",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun BrainLabIosPreferencesSheet(
    settings: BrainLabSettings,
    onUpdateSettings: ((BrainLabSettings) -> BrainLabSettings) -> Unit,
    logicGamesSavedStore: LogicGamesSavedStore = LogicGamesSavedStore(),
    onUpdateLogicGamesSavedStore: ((LogicGamesSavedStore) -> LogicGamesSavedStore) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "brain_lab_settings_sheet"
    ) {
        IosSheetHeader(
            title = "Preferences",
            onClose = onDismiss,
            doneLabel = "Done",
            onDone = onDismiss
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionLabel("AUDIO & HAPTIC CUES")
                IosInsetGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            tint = colors.teal
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "N-Back Audio Cues",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Muted by default for quiet study halls.",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = settings.audioEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(audioEnabled = enabled) }
                            }
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.Vibration,
                            tint = colors.green
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Breathing Haptic Pulses",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Gentle vibration on Inhale, Hold & Exhale.",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(hapticsEnabled = enabled) }
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionLabel("GRID GAMES & SUDOKU")
                IosInsetGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.Lightbulb,
                            tint = colors.amber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guided Mode",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Highlight duplicates and rule conflicts while learning (Sudoku, Futoshiki, Takuzu, Calcudoku).",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = logicGamesSavedStore.guidedMode,
                            onCheckedChange = { enabled ->
                                onUpdateLogicGamesSavedStore { it.copy(guidedMode = enabled) }
                            },
                            modifier = Modifier.testTag("pref_guided_mode_switch")
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.RemoveRedEye,
                            tint = colors.teal
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Highlight Selected Number",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Highlight matching digits across the Sudoku grid.",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = logicGamesSavedStore.sudoku.highlightSelectedNumber,
                            onCheckedChange = { enabled ->
                                onUpdateLogicGamesSavedStore {
                                    it.copy(sudoku = it.sudoku.copy(highlightSelectedNumber = enabled))
                                }
                            },
                            modifier = Modifier.testTag("sudoku_highlight_selected_switch")
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.Timer,
                            tint = colors.inkBold
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Elapsed Timer",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Show elapsed timer in the Sudoku header.",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = logicGamesSavedStore.sudoku.showTimer,
                            onCheckedChange = { enabled ->
                                onUpdateLogicGamesSavedStore {
                                    it.copy(sudoku = it.sudoku.copy(showTimer = enabled))
                                }
                            },
                            modifier = Modifier.testTag("pref_sudoku_timer_switch")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionLabel("STUDY LOGGING & BREAK BUDGET")
                IosInsetGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconBadge(
                            icon = Icons.Default.Timer,
                            tint = colors.amber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Count Calm Resets in Study Time",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Cognitive drills always log; toggle for Calm/Zen.",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        IosGreenSwitch(
                            checked = settings.countCalmInDailyStudyTime,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(countCalmInDailyStudyTime = enabled) }
                            }
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Break Budget Duration",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        IosLogicSegmentedBar(
                            options = listOf(3 to "3 min", 4 to "4 min", 5 to "5 min"),
                            selected = settings.preferredBudgetMinutes.coerceIn(3, 5),
                            onSelect = { mins ->
                                onUpdateSettings { it.copy(preferredBudgetMinutes = mins) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        color = ExamTheme.colors.inkMuted,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun IosIconBadge(
    icon: ImageVector,
    tint: Color
) {
    val colors = ExamTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = if (colors.isDark) 0.22f else 0.13f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun IosMetricItem(
    label: String,
    value: String,
    accent: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = ExamTheme.colors.inkMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun IosVerticalHairline() {
    Box(
        modifier = Modifier
            .width(0.6.dp)
            .height(24.dp)
            .background(ExamTheme.colors.border.copy(alpha = 0.6f))
    )
}

private fun pillarShortLabel(pillar: BrainLabPillar): String = when (pillar) {
    BrainLabPillar.WORKING_MEMORY -> "Memory"
    BrainLabPillar.CRITICAL_REASONING -> "Deduction"
    BrainLabPillar.VISUAL_QUANT -> "Scan & Quant"
    BrainLabPillar.CALM_RESET -> "Calm"
    BrainLabPillar.LOGIC_GAMES -> "Sudoku & Logic"
}

private fun activityIconAndTint(
    activity: BrainLabActivity,
    colors: ExamColorPalette
): Pair<ImageVector, Color> = when (activity) {
    BrainLabActivity.N_BACK -> Icons.Default.Psychology to colors.teal
    BrainLabActivity.CORSI_SPAN -> Icons.Default.GridOn to colors.tealDark
    BrainLabActivity.STROOP_SWITCH -> Icons.Default.Bolt to colors.amber
    BrainLabActivity.SYLLOGISM -> Icons.AutoMirrored.Filled.Rule to colors.amber
    BrainLabActivity.CONSTRAINT_SEATING -> Icons.Default.TableRows to colors.tealDark
    BrainLabActivity.ARGUMENT_CRITIQUE -> Icons.Default.Extension to colors.red
    BrainLabActivity.DATA_SUFFICIENCY -> Icons.Default.CheckCircle to colors.green
    BrainLabActivity.SCHULTE_TRAIL -> Icons.Default.CenterFocusStrong to colors.teal
    BrainLabActivity.MENTAL_QUANT -> Icons.Default.Speed to colors.red
    BrainLabActivity.GUIDED_BREATHING -> Icons.Default.SelfImprovement to colors.teal
    BrainLabActivity.VISUAL_SOFT_RESET -> Icons.Default.RemoveRedEye to colors.green
    BrainLabActivity.ZEN_LOGIC_GRID -> Icons.Default.ViewModule to colors.tealDark
    BrainLabActivity.SUDOKU_STUDIO -> Icons.Default.GridView to colors.teal
    BrainLabActivity.FUTOSHIKI_GRID -> Icons.Default.Grid4x4 to colors.amber
    BrainLabActivity.TAKUZU_BINARY -> Icons.Default.ViewModule to colors.green
    BrainLabActivity.CALCUDOKU_GRID -> Icons.Default.Calculate to colors.tealDark
}
