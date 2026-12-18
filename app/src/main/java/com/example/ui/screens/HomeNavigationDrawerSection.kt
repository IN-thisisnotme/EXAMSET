package com.example.ui.screens

import com.example.ui.components.IosTextField
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.IosCircularIconButton
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosGroupNavigationRow
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

@Immutable
private data class DrawerRowSpec(
    val icon: ImageVector,
    val title: String,
    val testTag: String,
    val iconTint: Color,
    val subtitle: String? = null,
    val badgeText: String? = null,
    val selected: Boolean = false,
    val trailing: (@Composable () -> Unit)? = null,
    val onClick: () -> Unit
)

@Composable
internal fun HomeStudioDrawerSheet(
    savedPapersCount: Int,
    foldersCount: Int,
    colorSchemeTitle: String,
    appearanceProfileTitle: String = "Minimal",
    fontScaleShortTitle: String,
    selectedTab: Int,
    examMode: com.example.model.ExamMode = com.example.model.ExamMode.STANDARD,
    upscTargetYear: Int = 2026,
    pendingTodoCount: Int,
    dueSuggestionsCount: Int,
    showStudyPlanner: Boolean,
    showBrainLab: Boolean,
    showVoicePractice: Boolean,
    showAppGuide: Boolean,
    onCloseDrawer: () -> Unit,
    onToggleExamMode: () -> Unit = {},
    onToggleThemeMode: () -> Unit,
    onOpenThemePalette: () -> Unit,
    onOpenFontSize: () -> Unit,
    onOpenOmrScanner: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onOpenHistoricalAnalytics: () -> Unit,
    onOpenPsychometrics: () -> Unit,
    onOpenStudyPlanner: () -> Unit,
    onOpenBrainLab: () -> Unit,
    onOpenVoicePractice: () -> Unit,
    onOpenAppGuide: () -> Unit,
    onOpenCountdowns: () -> Unit = {},
    onOpenRootKnowledge: () -> Unit = {},
    onOpenVocabulary: () -> Unit = {},
    hasActivePaper: Boolean = false,
    onEditActivePaperDetails: () -> Unit = {},
    onShareActivePaper: () -> Unit = {}
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val adaptive = ExamTheme.adaptive
    val drawerTopInset = rememberStableSafeDrawingTopDp()
    val drawerBottomInset = rememberStableSafeDrawingBottomDp()
    val safeHeaderTop = maxOf(drawerTopInset, 28.dp)

    var drawerSearchQuery by rememberSaveable { mutableStateOf("") }
    var expandAppearanceGroup by rememberSaveable { mutableStateOf(true) }
    var expandStudioGroup by rememberSaveable { mutableStateOf(true) }
    var expandAnalyticsGroup by rememberSaveable { mutableStateOf(true) }
    var expandPlannerGroup by rememberSaveable { mutableStateOf(true) }

    val query = drawerSearchQuery.trim()
    val matchesQuery: (String) -> Boolean = { keywords ->
        query.isEmpty() || keywords.contains(query, ignoreCase = true)
    }
    val searchFieldContainer = if (colors.isDark) colors.surfaceElevated else colors.surface

    Surface(
        color = colors.background,
        contentColor = colors.inkBold,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Native iOS sheet header: grabber, centered title, trailing Done
            IosSheetHeader(
                title = if (examMode == com.example.model.ExamMode.UPSC_CSE) "UPSC CSE Studio" else "ExamSet Studio",
                onClose = onCloseDrawer,
                doneLabel = "Done",
                onDone = onCloseDrawer,
                doneTestTag = "drawer_back_button"
            )
            Text(
                text = if (examMode == com.example.model.ExamMode.UPSC_CSE) {
                    "Prelims $upscTargetYear • $savedPapersCount Sets"
                } else {
                    "$savedPapersCount Sets • $foldersCount Folders"
                },
                fontSize = 12.sp,
                color = colors.inkMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    // [DEPRECATED 2026-12-16] Reason: Increased bottom breathing room to 20.dp above gesture-nav inset. Restore if: reverting to tighter 16.dp bottom padding.
                    // .padding(top = 8.dp, bottom = 16.dp),
                    .padding(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // iOS Rounded Search Field
                IosTextField(
                    value = drawerSearchQuery,
                    onValueChange = { drawerSearchQuery = it },
                    placeholder = "Filter tools & studios...",
                    leading = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Filter drawer destinations",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailing = {
                        if (drawerSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { drawerSearchQuery = "" },
                                modifier = Modifier.size(tokens.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear drawer filter",
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("drawer_search_input")
                )

                // Quick Workspace Mode Toggle (Standard <-> UPSC CSE)
                IosInsetGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(onClick = onToggleExamMode)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("drawer_exam_mode_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (examMode == com.example.model.ExamMode.UPSC_CSE) "UPSC CSE Mode" else "Standard ExamSet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = if (examMode == com.example.model.ExamMode.UPSC_CSE) {
                                    "Prelims $upscTargetYear Workspace"
                                } else {
                                    "Switch to UPSC Prelims Studio"
                                },
                                fontSize = 11.5.sp,
                                color = colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IosGreenSwitch(
                            checked = examMode == com.example.model.ExamMode.UPSC_CSE,
                            onCheckedChange = null
                        )
                    }
                }

                // Quick-Access Inset Grouped List (replaces boxy chip row)
                if (query.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "QUICK ACCESS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IosInsetGroupCard {
                            IosGroupNavigationRow(
                                icon = Icons.Default.CalendarMonth,
                                title = "Countdowns",
                                iconTint = colors.amber,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenCountdowns()
                                },
                                modifier = Modifier.testTag("drawer_countdowns")
                            )
                            IosHairlineDivider(startIndent = 56.dp)
                            IosGroupNavigationRow(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = "Knowledge",
                                iconTint = colors.teal,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenRootKnowledge()
                                },
                                modifier = Modifier.testTag("drawer_knowledge_studio")
                            )
                            IosHairlineDivider(startIndent = 56.dp)
                            IosGroupNavigationRow(
                                icon = Icons.Default.Translate,
                                title = "Vocab",
                                iconTint = colors.tealDark,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenVocabulary()
                                },
                                modifier = Modifier.testTag("drawer_vocabulary_hub")
                            )
                        }
                    }
                }

                val showDark = matchesQuery("Eye-Safe Dark Mode Theme Light Night")
                val showAppearance = matchesQuery("Appearance Typography Font Scale Size Style Profile Theme Color Palette $appearanceProfileTitle $colorSchemeTitle $fontScaleShortTitle")
                val showOmr = matchesQuery("Scan Physical OMR Camera Sheet")
                val appearanceRows = buildList {
                    if (showDark) {
                        add(
                            DrawerRowSpec(
                                icon = if (colors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                title = "Eye-Safe Dark Mode",
                                testTag = "drawer_dark_mode",
                                iconTint = if (colors.isDark) colors.amber else colors.inkBold,
                                trailing = {
                                    IosGreenSwitch(
                                        checked = colors.isDark,
                                        onCheckedChange = { onToggleThemeMode() }
                                    )
                                },
                                onClick = onToggleThemeMode
                            )
                        )
                    }
                    if (showAppearance) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Palette,
                                title = "Appearance & Typography",
                                subtitle = "$appearanceProfileTitle • $colorSchemeTitle • $fontScaleShortTitle",
                                testTag = "drawer_theme_palette",
                                iconTint = colors.teal,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenThemePalette()
                                }
                            )
                        )
                    }
                    if (showOmr) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.DocumentScanner,
                                title = "Scan Physical OMR",
                                testTag = "drawer_omr_scanner",
                                iconTint = colors.teal,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenOmrScanner()
                                }
                            )
                        )
                    }
                }

                val showPdfStudio = matchesQuery("PDF Image Studio Docs Annotate Mask Export")
                val showAiPrompt = matchesQuery("AI Prompt Studio Generator")
                val showCreatorTools = matchesQuery("Exam Creator Tools Batch")
                val showPrintPdf = matchesQuery("Print PDF Offline Web OMR")
                val showShareBackup = matchesQuery("Share Backup Export Vault Json")
                val studioRows = buildList {
                    if (showPdfStudio) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Description,
                                title = "PDF & Image Studio",
                                testTag = "drawer_pdf_studio",
                                iconTint = colors.teal,
                                selected = selectedTab == 8,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(8)
                                }
                            )
                        )
                    }
                    if (showAiPrompt) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.AutoAwesome,
                                title = "AI Prompt Studio",
                                testTag = "drawer_ai_prompt",
                                iconTint = colors.teal,
                                selected = selectedTab == 5,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(5)
                                }
                            )
                        )
                    }
                    if (showCreatorTools) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Tune,
                                title = "Exam Creator Tools",
                                testTag = "drawer_creator_tools",
                                iconTint = colors.inkBold,
                                selected = selectedTab == 4,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(4)
                                }
                            )
                        )
                    }
                    if (showPrintPdf) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Print,
                                title = "Print / PDF / Offline Web",
                                testTag = "drawer_print_pdf",
                                iconTint = colors.inkBold,
                                selected = selectedTab == 3,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(3)
                                }
                            )
                        )
                    }
                    if (showShareBackup) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Share,
                                title = "Share & Backup",
                                testTag = "drawer_share_backup",
                                iconTint = colors.inkBold,
                                selected = selectedTab == 6,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(6)
                                }
                            )
                        )
                    }
                }

                val showStudyTracker = matchesQuery("Today Study Tracker History Analytics Time")
                val showPsychometrics = matchesQuery("Psychometric CTT Item Difficulty")
                val analyticsRows = buildList {
                    if (showStudyTracker) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Timer,
                                title = "Today Study Tracker & History",
                                testTag = "drawer_study_tracker",
                                iconTint = colors.teal,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenHistoricalAnalytics()
                                }
                            )
                        )
                    }
                    if (showPsychometrics) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Assessment,
                                title = "Psychometric CTT",
                                testTag = "drawer_psychometrics",
                                iconTint = colors.tealDark,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenPsychometrics()
                                }
                            )
                        )
                    }
                }

                val showPlanner = matchesQuery("Study Planner Focus Clock Pomodoro Todo")
                val showBrain = matchesQuery("Brain Calm Lab Memory Reset")
                val showVoice = matchesQuery("Dictate Voice Studio Speak Practice")
                val showGuide = matchesQuery("App Guide Feature Finder Help")
                val plannerRows = buildList {
                    if (showPlanner) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Checklist,
                                title = "Study Planner & Focus Clock",
                                testTag = "drawer_study_planner",
                                iconTint = colors.teal,
                                badgeText = if (pendingTodoCount + dueSuggestionsCount > 0) "${pendingTodoCount + dueSuggestionsCount}" else null,
                                selected = showStudyPlanner,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenStudyPlanner()
                                }
                            )
                        )
                    }
                    if (showBrain) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Psychology,
                                title = "Brain & Calm Lab",
                                testTag = "drawer_brain_lab",
                                iconTint = colors.teal,
                                selected = showBrainLab,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenBrainLab()
                                }
                            )
                        )
                    }
                    if (showVoice) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.RecordVoiceOver,
                                title = "Dictate & Voice Studio",
                                testTag = "drawer_voice_practice",
                                iconTint = colors.teal,
                                selected = selectedTab == 7 || showVoicePractice,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenVoicePractice()
                                }
                            )
                        )
                    }
                    if (hasActivePaper) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Edit,
                                title = "Edit Paper Details",
                                testTag = "drawer_edit_paper_details",
                                iconTint = colors.teal,
                                onClick = {
                                    onCloseDrawer()
                                    onEditActivePaperDetails()
                                }
                            )
                        )
                        add(
                            DrawerRowSpec(
                                icon = Icons.Default.Share,
                                title = "Share Active Question Set",
                                testTag = "drawer_share_active_paper",
                                iconTint = colors.inkBold,
                                onClick = {
                                    onCloseDrawer()
                                    onShareActivePaper()
                                }
                            )
                        )
                    }
                    if (showGuide) {
                        add(
                            DrawerRowSpec(
                                icon = Icons.AutoMirrored.Filled.HelpOutline,
                                title = "App Guide & Feature Finder",
                                testTag = "drawer_app_guide",
                                iconTint = colors.inkBold,
                                selected = showAppGuide,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenAppGuide()
                                }
                            )
                        )
                    }
                }

                if (appearanceRows.isEmpty() && studioRows.isEmpty() && analyticsRows.isEmpty() && plannerRows.isEmpty()) {
                    IosInsetGroupCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No matching menu tools",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = { drawerSearchQuery = "" },
                                modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                            ) {
                                Text("Clear Filter", fontWeight = FontWeight.SemiBold, color = colors.teal)
                            }
                        }
                    }
                }

                if (appearanceRows.isNotEmpty()) {
                    DrawerInsetSection(
                        title = "APPEARANCE & SCAN",
                        expanded = expandAppearanceGroup || query.isNotEmpty(),
                        onToggle = { expandAppearanceGroup = !expandAppearanceGroup },
                        rows = appearanceRows
                    )
                }

                if (studioRows.isNotEmpty()) {
                    DrawerInsetSection(
                        title = "STUDIO & TOOLS",
                        expanded = expandStudioGroup || query.isNotEmpty(),
                        onToggle = { expandStudioGroup = !expandStudioGroup },
                        rows = studioRows
                    )
                }

                if (analyticsRows.isNotEmpty()) {
                    DrawerInsetSection(
                        title = "ANALYTICS",
                        expanded = expandAnalyticsGroup || query.isNotEmpty(),
                        onToggle = { expandAnalyticsGroup = !expandAnalyticsGroup },
                        rows = analyticsRows
                    )
                }

                if (plannerRows.isNotEmpty()) {
                    DrawerInsetSection(
                        title = "PLANNER & HELP",
                        expanded = expandPlannerGroup || query.isNotEmpty(),
                        onToggle = { expandPlannerGroup = !expandPlannerGroup },
                        rows = plannerRows
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerInsetSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    rows: List<DrawerRowSpec>
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DrawerGroupHeader(
            title = title,
            expanded = expanded,
            onToggle = onToggle
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            IosInsetGroupCard {
                rows.forEachIndexed { idx, row ->
                    if (idx > 0) {
                        IosHairlineDivider(startIndent = 56.dp)
                    }
                    IosGroupNavigationRow(
                        icon = row.icon,
                        title = row.title,
                        subtitle = row.subtitle,
                        badgeText = row.badgeText,
                        iconTint = row.iconTint,
                        selected = row.selected,
                        trailing = row.trailing,
                        onClick = row.onClick,
                        modifier = Modifier.testTag(row.testTag)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerGroupHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.minTouchTarget)
            .clickable(onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = colors.inkMuted
        )
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

// [DEPRECATED 2026-12-13] Reason: Chunk 4B-2e Part 5 replaced boxy DrawerPinnedShortcutChip row with native iOS Quick Access inset grouped list rows while keeping testTags identical. Restore if: 3-column shortcut chips are preferred in the drawer.
// @Composable
// private fun DrawerPinnedShortcutChip(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) { ... }
