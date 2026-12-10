package com.example.ui.screens.upsc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttemptEntity
import com.example.model.QuestionPaper
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.UpscCustomGoalId
import com.example.model.UpscCustomTestConfig
import com.example.model.UpscPaperTarget
import com.example.model.UpscProfileState
import com.example.model.UpscPyqItem
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.UpscWorkspaceEngine
import java.util.Locale

@Composable
internal fun UpscTestSeriesSection(
    parsedPapers: List<QuestionPaper>,
    attempts: List<AttemptEntity>,
    upscProfileState: UpscProfileState,
    allItems: List<UpscPyqItem>,
    onLaunchCustomTest: (QuestionPaper, Boolean, Int, Boolean) -> Unit,
    onCustomizeSubject: (String, UpscPaperTarget) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val expandedState = remember { mutableStateMapOf<String, Boolean>() }
    val countsBySubject = remember(allItems) {
        allItems.groupingBy { it.subjectId }.eachCount()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            UpscPaperTarget.GS_PAPER_I to "GENERAL STUDIES PAPER I (8 SUBJECTS • +2, −2/3)",
            UpscPaperTarget.CSAT_PAPER_II to "CSAT PAPER II (3 SECTIONS • +2.5, −5/6)"
        ).forEach { (paperTarget, heading) ->
            Text(
                text = heading,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            UPSC_PRELIMS_SUBJECTS.filter { it.paper == paperTarget }.forEach { sub ->
                val isExpanded = expandedState[sub.id] == true
                val qCount = countsBySubject[sub.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(0.9.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { expandedState[sub.id] = !isExpanded }
                                    .testTag("upsc_series_expand_${sub.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse topics" else "Expand topics",
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = sub.name,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkBold
                                    )
                                    Text(
                                        text = "${sub.topics.size} Topics • $qCount Imported Qs",
                                        fontSize = 11.sp,
                                        color = colors.tealDark
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (qCount > 0) {
                                        val assembled = UpscWorkspaceEngine.assembleCustomPaper(
                                            sourcePapers = parsedPapers,
                                            attempts = attempts,
                                            profileState = upscProfileState,
                                            config = UpscCustomTestConfig(
                                                paperTarget = sub.paper,
                                                goal = UpscCustomGoalId.SUBJECT_DRILL,
                                                subjectId = sub.id,
                                                topic = "ALL",
                                                questionCount = qCount.coerceAtMost(25),
                                                timed = true,
                                                durationMinutes = (qCount * 2).coerceIn(15, 45),
                                                shuffleOptions = false
                                            )
                                        )
                                        if (assembled.questions.isNotEmpty()) {
                                            onLaunchCustomTest(
                                                assembled,
                                                true,
                                                assembled.metadata.durationMinutes,
                                                false
                                            )
                                            return@Button
                                        }
                                    }
                                    onCustomizeSubject(sub.id, sub.paper)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (qCount > 0) colors.teal else colors.surfaceVariant,
                                    contentColor = if (qCount > 0) contrastOn(colors.teal) else colors.inkBold
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(tokens.controlRadius),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("upsc_series_drill_${sub.id}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (qCount > 0) "Drill" else "Setup", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sub.topics.forEach { topicName ->
                                    val tWords = topicName
                                        .lowercase(Locale.ROOT)
                                        .split(Regex("""[^a-z0-9]+"""))
                                        .filter { it.length >= 4 }
                                    val topicMatches = allItems.count { item ->
                                        item.subjectId == sub.id &&
                                            tWords.any { w ->
                                                "${item.paperTitle} ${item.question.question}".lowercase(Locale.ROOT).contains(w)
                                            }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = colors.surfaceVariant,
                                        border = BorderStroke(0.6.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = topicName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$topicMatches Qs",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark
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

@Composable
internal fun UpscCustomBuilderSection(
    parsedPapers: List<QuestionPaper>,
    attempts: List<AttemptEntity>,
    upscProfileState: UpscProfileState,
    seedSubjectId: String,
    seedPaperTarget: UpscPaperTarget,
    onLaunchCustomTest: (QuestionPaper, Boolean, Int, Boolean) -> Unit,
    onCreateNewSet: () -> Unit,
    onImportVaultOrFile: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var step by rememberSaveable { mutableIntStateOf(1) }
    var paperTarget by rememberSaveable(seedPaperTarget) { mutableStateOf(seedPaperTarget) }
    var goal by rememberSaveable(seedSubjectId) {
        mutableStateOf(if (seedSubjectId != "ALL") UpscCustomGoalId.SUBJECT_DRILL else UpscCustomGoalId.QUICK_PRACTICE)
    }
    var subjectId by rememberSaveable(seedSubjectId) { mutableStateOf(seedSubjectId) }
    var topic by rememberSaveable { mutableStateOf("ALL") }
    var questionCount by rememberSaveable { mutableIntStateOf(15) }
    var timed by rememberSaveable { mutableStateOf(true) }
    var durationMinutes by rememberSaveable { mutableIntStateOf(20) }
    var shuffleOptions by rememberSaveable { mutableStateOf(false) }

    val availableSubjects = remember(paperTarget) {
        UPSC_PRELIMS_SUBJECTS.filter { it.paper == paperTarget }
    }
    val resolvedSubjectId = if (availableSubjects.any { it.id == subjectId }) subjectId else "ALL"
    val selectedSubject = availableSubjects.firstOrNull { it.id == resolvedSubjectId }

    val config = remember(paperTarget, goal, resolvedSubjectId, topic, questionCount, timed, durationMinutes, shuffleOptions) {
        UpscCustomTestConfig(
            paperTarget = paperTarget,
            goal = goal,
            subjectId = resolvedSubjectId,
            topic = topic,
            questionCount = questionCount,
            timed = timed,
            durationMinutes = durationMinutes,
            shuffleOptions = shuffleOptions
        )
    }

    val pool = remember(parsedPapers, attempts, upscProfileState, config) {
        UpscWorkspaceEngine.buildCandidatePool(parsedPapers, attempts, upscProfileState, config)
    }

    val markingSummary = if (paperTarget == UpscPaperTarget.CSAT_PAPER_II) {
        "CSAT Paper II (+2.5, −5/6 exact)"
    } else {
        "GS Paper I (+2, −2/3 exact)"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 3-Step Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1 to "1. What", 2 to "2. Questions", 3 to "3. Start").forEach { (idx, label) ->
                val active = step == idx
                Surface(
                    onClick = { step = idx },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (active) colors.teal else colors.surfaceVariant,
                    border = BorderStroke(1.dp, if (active) colors.teal else colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("upsc_builder_step_$idx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) contrastOn(colors.teal) else colors.inkBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Pool Status Banner
        Surface(
            shape = RoundedCornerShape(tokens.controlRadius),
            color = if (pool.isNotEmpty()) colors.tealLight else colors.amberLight,
            border = BorderStroke(1.dp, if (pool.isNotEmpty()) colors.teal else colors.amber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Matching Pool: ${pool.size} Questions • $markingSummary",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                if (pool.isEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onCreateNewSet, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Create Set", fontSize = 11.5.sp)
                        }
                        OutlinedButton(onClick = onImportVaultOrFile, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Import / Vault", fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        when (step) {
            1 -> {
                Text("Select Paper", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        UpscPaperTarget.GS_PAPER_I to "GS I (+2, −2/3)",
                        UpscPaperTarget.CSAT_PAPER_II to "CSAT II (+2.5, −5/6)"
                    ).forEach { (p, label) ->
                        val active = paperTarget == p
                        Surface(
                            onClick = {
                                paperTarget = p
                                subjectId = "ALL"
                                topic = "ALL"
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (active) colors.tealLight else colors.surface,
                            border = BorderStroke(1.2.dp, if (active) colors.teal else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("upsc_builder_paper_${p.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                            }
                        }
                    }
                }

                Text("Select Practice Goal", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                UpscCustomGoalId.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { g ->
                            val selected = goal == g
                            Surface(
                                onClick = {
                                    goal = g
                                    questionCount = g.defaultCount
                                    durationMinutes = g.defaultDurationMinutes
                                },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (selected) colors.teal else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 60.dp)
                                    .testTag("upsc_builder_goal_${g.code}")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.Center) {
                                    Text(
                                        text = g.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) contrastOn(colors.teal) else colors.inkBold
                                    )
                                    Text(
                                        text = g.subtitle,
                                        fontSize = 10.sp,
                                        color = if (selected) contrastOn(colors.teal).copy(alpha = 0.85f) else colors.inkMuted,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { step = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.navyBanner, contentColor = colors.navyBannerText),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Next: Questions", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            2 -> {
                Text("Subject Filter", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = resolvedSubjectId == "ALL",
                        onClick = { subjectId = "ALL"; topic = "ALL" },
                        label = { Text("All Subjects", fontSize = 11.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    availableSubjects.forEach { sub ->
                        FilterChip(
                            selected = resolvedSubjectId == sub.id,
                            onClick = { subjectId = sub.id; topic = "ALL" },
                            label = { Text(sub.name, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (selectedSubject != null) {
                    Text("Topic Filter", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = topic == "ALL",
                            onClick = { topic = "ALL" },
                            label = { Text("All Topics", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        selectedSubject.topics.forEach { t ->
                            FilterChip(
                                selected = topic == t,
                                onClick = { topic = t },
                                label = { Text(t, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                Text("Question Count", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 15, 25, 50, 100).forEach { cnt ->
                        FilterChip(
                            selected = questionCount == cnt,
                            onClick = { questionCount = cnt },
                            label = { Text("$cnt Qs", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.surface,
                    border = BorderStroke(0.8.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Timed Countdown (${durationMinutes}m)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            Switch(checked = timed, onCheckedChange = { timed = it })
                        }
                        if (timed) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(15, 20, 30, 60, 120).forEach { mins ->
                                    FilterChip(
                                        selected = durationMinutes == mins,
                                        onClick = { durationMinutes = mins },
                                        label = { Text("${mins}m", fontSize = 11.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Shuffle A/B/C/D Options", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                            Switch(checked = shuffleOptions, onCheckedChange = { shuffleOptions = it })
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { step = 3 },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.navyBanner, contentColor = colors.navyBannerText),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Review & Start", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            else -> {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ready to Assemble UPSC Drill", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
                        Text("• Marking: $markingSummary", fontSize = 12.sp, color = colors.inkBold)
                        Text("• Goal: ${goal.label}", fontSize = 12.sp, color = colors.inkBold)
                        Text("• Scope: ${selectedSubject?.name ?: "All Subjects"}${if (topic != "ALL") " • $topic" else ""}", fontSize = 12.sp, color = colors.inkBold)
                        Text(
                            "• Questions: ${questionCount.coerceAtMost(pool.size)} / $questionCount • ${if (timed) "$durationMinutes min" else "Untimed"}${if (shuffleOptions) " • Shuffled" else ""}",
                            fontSize = 12.sp,
                            color = colors.tealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { step = 2 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Adjust", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = pool.isNotEmpty(),
                        onClick = {
                            val paper = UpscWorkspaceEngine.assembleCustomPaper(
                                sourcePapers = parsedPapers,
                                attempts = attempts,
                                profileState = upscProfileState,
                                config = config
                            )
                            if (paper.questions.isNotEmpty()) {
                                onLaunchCustomTest(paper, timed, durationMinutes, shuffleOptions)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = contrastOn(colors.teal)),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("upsc_builder_launch_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (pool.isNotEmpty()) "Start (${questionCount.coerceAtMost(pool.size)} Qs)" else "No Questions",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
