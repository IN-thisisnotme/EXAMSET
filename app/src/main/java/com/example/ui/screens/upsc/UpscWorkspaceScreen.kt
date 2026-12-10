package com.example.ui.screens.upsc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.QuestionPaper
import com.example.model.UpscPaperTarget
import com.example.ui.MainViewModel
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.UpscWorkspaceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class UpscWorkspaceSection(val code: String, val label: String) {
    OVERVIEW("overview", "Overview"),
    PYQ("pyq", "Prelims PYQ"),
    TEST_SERIES("series", "11-Subject Series"),
    BUILDER("builder", "Custom Builder"),
    DUE_AGAIN("due_again", "Due Again"),
    ANALYTICS("analytics", "Analytics"),
    SYLLABUS("syllabus", "Syllabus")
}

@Composable
fun UpscWorkspaceScreen(
    viewModel: MainViewModel,
    onCreateNewSet: () -> Unit,
    onOpenAppearanceSettings: () -> Unit,
    onSwitchToLibraryFolders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    val savedPapers by viewModel.savedPapers.collectAsStateWithLifecycle()
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allAttempts.collectAsStateWithLifecycle()
    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
    val studyDocuments by viewModel.studyDocuments.collectAsStateWithLifecycle()
    val upscProfileState by viewModel.upscProfileState.collectAsStateWithLifecycle()
    val countdownNowMillis by viewModel.countdownNowMillis.collectAsStateWithLifecycle()

    var section by rememberSaveable { mutableStateOf(UpscWorkspaceSection.OVERVIEW) }
    var builderSeedSubject by rememberSaveable { mutableStateOf("ALL") }
    var builderSeedPaper by rememberSaveable { mutableStateOf(upscProfileState.preferredPaper) }
    var parsedPapers by remember { mutableStateOf<List<QuestionPaper>>(emptyList()) }

    LaunchedEffect(savedPapers) {
        parsedPapers = withContext(Dispatchers.Default) {
            savedPapers.map { entity -> viewModel.parsePaperForVoicePractice(entity) }
        }
    }

    if (section != UpscWorkspaceSection.OVERVIEW) {
        BackHandler { section = UpscWorkspaceSection.OVERVIEW }
    }

    val countdown = remember(upscProfileState.targetYear, countdownNowMillis) {
        UpscWorkspaceEngine.computePrelimsCountdown(upscProfileState.targetYear, countdownNowMillis)
    }

    val allItems = remember(parsedPapers, upscProfileState) {
        UpscWorkspaceEngine.extractPyqItems(parsedPapers, upscProfileState, onlyExplicitPyqPapers = false)
    }

    val analyticsSummary = remember(parsedPapers, allAttempts, upscProfileState) {
        UpscWorkspaceEngine.computePrelimsAnalytics(parsedPapers, allAttempts, upscProfileState)
    }

    val dueAgainQueue = remember(parsedPapers, allAttempts, upscProfileState) {
        UpscWorkspaceEngine.buildDueAgainQueue(parsedPapers, allAttempts, upscProfileState)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Prelims Countdown Hero Banner
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.navyBanner,
            border = BorderStroke(1.dp, colors.teal),
            modifier = Modifier.fillMaxWidth().testTag("upsc_countdown_hero")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = colors.teal
                    ) {
                        Text(
                            text = "UPSC CSE STUDIO • OFFLINE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = contrastOn(colors.teal),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = colors.navyBannerText.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = countdown.targetDateLabel,
                            fontSize = 11.sp,
                            color = colors.navyBannerText.copy(alpha = 0.9f)
                        )
                    }
                }

                Text(
                    text = if (countdown.isPast) {
                        "Prelims ${countdown.targetYear} Window Completed"
                    } else {
                        "${countdown.daysRemaining} Days Left for Prelims ${countdown.targetYear}"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.navyBannerText
                )

                Text(
                    text = "GS I (+2, −2/3) & CSAT II (+2.5, −5/6) • ${allItems.size} indexed Qs",
                    fontSize = 11.5.sp,
                    color = colors.navyBannerText.copy(alpha = 0.85f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSwitchToLibraryFolders,
                        border = BorderStroke(1.dp, colors.navyBannerText.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("upsc_hero_folders_btn")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = colors.navyBannerText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Folders", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.navyBannerText)
                    }
                    OutlinedButton(
                        onClick = onOpenAppearanceSettings,
                        border = BorderStroke(1.dp, colors.navyBannerText.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("upsc_hero_settings_btn")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = colors.navyBannerText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mode & Year", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.navyBannerText)
                    }
                }
            }
        }

        // Section Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UpscWorkspaceSection.entries.forEach { tab ->
                val active = section == tab
                Surface(
                    onClick = { section = tab },
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = if (active) colors.teal else colors.surfaceVariant,
                    border = BorderStroke(1.dp, if (active) colors.teal else colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("upsc_section_${tab.code}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (tab) {
                                UpscWorkspaceSection.PYQ -> "${tab.label} (${allItems.size})"
                                UpscWorkspaceSection.DUE_AGAIN -> "${tab.label} (${dueAgainQueue.size})"
                                else -> tab.label
                            },
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) contrastOn(colors.teal) else colors.inkBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (section) {
            UpscWorkspaceSection.OVERVIEW -> UpscOverviewSection(
                parsedPapers = parsedPapers,
                currentPaper = currentPaper,
                attempts = allAttempts,
                upscProfileState = upscProfileState,
                allItems = allItems,
                onOpenSection = { section = it },
                onCreateNewSet = onCreateNewSet,
                onImportVaultOrFile = { viewModel.selectTab(6) },
                onOpenStudentPortal = { viewModel.selectTab(2) }
            )
            UpscWorkspaceSection.PYQ -> UpscPyqBrowserSection(
                parsedPapers = parsedPapers,
                allItems = allItems,
                onToggleBookmark = { viewModel.toggleUpscQuestionBookmark(it) },
                onPracticePaper = { paperId ->
                    savedPapers.firstOrNull { it.id == paperId }?.let { entity ->
                        viewModel.loadSavedPaper(entity)
                        viewModel.selectTab(2)
                    }
                },
                onCreateNewSet = onCreateNewSet,
                onImportVaultOrFile = { viewModel.selectTab(6) }
            )
            UpscWorkspaceSection.TEST_SERIES -> UpscTestSeriesSection(
                parsedPapers = parsedPapers,
                attempts = allAttempts,
                upscProfileState = upscProfileState,
                allItems = allItems,
                onLaunchCustomTest = { paper, timed, mins, shuffle ->
                    viewModel.launchUpscCustomTest(paper, timed, mins, shuffle)
                },
                onCustomizeSubject = { subId, paperTarget ->
                    builderSeedSubject = subId
                    builderSeedPaper = paperTarget
                    section = UpscWorkspaceSection.BUILDER
                }
            )
            UpscWorkspaceSection.BUILDER -> UpscCustomBuilderSection(
                parsedPapers = parsedPapers,
                attempts = allAttempts,
                upscProfileState = upscProfileState,
                seedSubjectId = builderSeedSubject,
                seedPaperTarget = builderSeedPaper,
                onLaunchCustomTest = { paper, timed, mins, shuffle ->
                    viewModel.launchUpscCustomTest(paper, timed, mins, shuffle)
                },
                onCreateNewSet = onCreateNewSet,
                onImportVaultOrFile = { viewModel.selectTab(6) }
            )
            UpscWorkspaceSection.DUE_AGAIN -> UpscDueAgainSection(
                queue = dueAgainQueue,
                onDrillDueAgain = { selectedItems ->
                    val paper = UpscWorkspaceEngine.assembleDueAgainPaper(
                        items = selectedItems,
                        preferredPaper = upscProfileState.preferredPaper
                    )
                    if (paper.questions.isNotEmpty()) {
                        viewModel.launchUpscCustomTest(
                            paper = paper,
                            timed = true,
                            durationMinutes = paper.metadata.durationMinutes,
                            shuffleOptions = false
                        )
                    }
                },
                onToggleMistakeResolved = { viewModel.toggleUpscMistakeResolved(it) },
                onToggleBookmark = { viewModel.toggleUpscQuestionBookmark(it) },
                onOpenPaper = { paperId ->
                    savedPapers.firstOrNull { it.id == paperId }?.let { entity ->
                        viewModel.loadSavedPaper(entity)
                        viewModel.selectTab(2)
                    }
                },
                onOpenCustomBuilder = { section = UpscWorkspaceSection.BUILDER }
            )
            UpscWorkspaceSection.ANALYTICS -> UpscAnalyticsSection(
                summary = analyticsSummary,
                onCreateNewSet = onCreateNewSet,
                onOpenPyqWithSearch = { section = UpscWorkspaceSection.PYQ }
            )
            UpscWorkspaceSection.SYLLABUS -> UpscSyllabusModulesSection(
                savedPapers = savedPapers,
                studyNotes = studyNotes,
                studyDocuments = studyDocuments,
                onOpenPaper = { entity ->
                    viewModel.loadSavedPaper(entity)
                    viewModel.selectTab(1)
                },
                onOpenNote = { noteId -> viewModel.openKnowledgeReader(noteId) },
                onOpenDocument = { docId -> viewModel.openStudyDocument(docId) },
                onOpenPdfStudio = { viewModel.selectTab(8) },
                onOpenRootKnowledge = { viewModel.openRootKnowledgeLibrary() },
                onCreateNewSet = onCreateNewSet
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
