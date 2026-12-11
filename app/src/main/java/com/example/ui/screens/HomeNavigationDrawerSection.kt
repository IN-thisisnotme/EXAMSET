package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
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
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme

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

    var drawerSearchQuery by rememberSaveable { mutableStateOf("") }
    var expandAppearanceGroup by rememberSaveable { mutableStateOf(true) }
    var expandStudioGroup by rememberSaveable { mutableStateOf(true) }
    var expandAnalyticsGroup by rememberSaveable { mutableStateOf(true) }
    var expandPlannerGroup by rememberSaveable { mutableStateOf(true) }

    val query = drawerSearchQuery.trim()
    val matchesQuery: (String) -> Boolean = { keywords ->
        query.isEmpty() || keywords.contains(query, ignoreCase = true)
    }

    // [DEPRECATED 2026-12-01] Reason: Outer .padding(top = ..., bottom = ...) floated the drawer box mid-screen; applying safe-area insets inside the scrollable column anchors the drawer cleanly edge-to-edge vertically. Restore if: floating inset card drawer is desired.
    ModalDrawerSheet(
        drawerContainerColor = colors.surface,
        drawerContentColor = colors.inkBold,
        drawerShape = RoundedCornerShape(topEnd = tokens.dialogRadius, bottomEnd = tokens.dialogRadius),
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = adaptive.drawerMaxWidthDp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                .padding(top = drawerTopInset, bottom = drawerBottomInset)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Drawer Branded Header with Top-Left < Back return button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("drawer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_drawer_back),
                        tint = colors.inkBold
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.teal
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = com.example.ui.theme.contrastOn(colors.teal),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (examMode == com.example.model.ExamMode.UPSC_CSE) "UPSC CSE Studio" else "ExamSet Studio",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = if (examMode == com.example.model.ExamMode.UPSC_CSE) {
                            "Prelims $upscTargetYear • $savedPapersCount Sets"
                        } else {
                            "$savedPapersCount Sets • $foldersCount Folders"
                        },
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
            }

            // Quick Workspace Mode Toggle (Standard ⇄ UPSC CSE)
            Surface(
                onClick = onToggleExamMode,
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (examMode == com.example.model.ExamMode.UPSC_CSE) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.dp,
                    if (examMode == com.example.model.ExamMode.UPSC_CSE) colors.teal else colors.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .heightIn(min = 48.dp)
                    .testTag("drawer_exam_mode_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (examMode == com.example.model.ExamMode.UPSC_CSE) "UPSC CSE Mode" else "Standard ExamSet",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            text = if (examMode == com.example.model.ExamMode.UPSC_CSE) {
                                "Tap to switch to Standard folders"
                            } else {
                                "Tap to switch to UPSC Prelims Studio"
                            },
                            fontSize = 10.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    Switch(
                        checked = examMode == com.example.model.ExamMode.UPSC_CSE,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = com.example.ui.theme.contrastOn(colors.teal),
                            checkedTrackColor = colors.teal
                        )
                    )
                }
            }

            // Drawer Destination Filter Input
            OutlinedTextField(
                value = drawerSearchQuery,
                onValueChange = { drawerSearchQuery = it },
                placeholder = {
                    com.example.ui.components.SingleLineEllipsizedPlaceholder(
                        text = "Filter tools & studios...",
                        fontSizeSp = 12.5f
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Filter drawer destinations",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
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
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.teal,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .heightIn(min = 56.dp)
                    .testTag("drawer_search_input")
            )

            // Pinned Utility Shortcuts
            if (query.isEmpty()) {
                Text(
                    text = "PINNED SHORTCUTS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DrawerPinnedShortcutChip(
                        icon = Icons.Default.CalendarMonth,
                        label = "Countdowns",
                        tint = colors.amber,
                        onClick = {
                            onCloseDrawer()
                            onOpenCountdowns()
                        },
                        modifier = Modifier.weight(1f).testTag("drawer_countdowns")
                    )
                    DrawerPinnedShortcutChip(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = "Knowledge",
                        tint = colors.teal,
                        onClick = {
                            onCloseDrawer()
                            onOpenRootKnowledge()
                        },
                        modifier = Modifier.weight(1f).testTag("drawer_knowledge_studio")
                    )
                    DrawerPinnedShortcutChip(
                        icon = Icons.Default.Translate,
                        label = "Vocab",
                        tint = colors.tealDark,
                        onClick = {
                            onCloseDrawer()
                            onOpenVocabulary()
                        },
                        modifier = Modifier.weight(1f).testTag("drawer_vocabulary_hub")
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

            val drawerItemColors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = colors.tealLight,
                selectedTextColor = colors.inkBold,
                unselectedTextColor = colors.inkBold,
                selectedIconColor = colors.teal,
                unselectedIconColor = colors.inkBold
            )

            val showDark = matchesQuery("Eye-Safe Dark Mode Theme Light Night")
            val showAppearance = matchesQuery("Appearance Typography Font Scale Size Style Profile Theme Color Palette $appearanceProfileTitle $colorSchemeTitle $fontScaleShortTitle")
            val showOmr = matchesQuery("Scan Physical OMR Camera Sheet")
            val showAppearanceGroup = showDark || showAppearance || showOmr

            val showPdfStudio = matchesQuery("PDF Image Studio Docs Annotate Mask Export")
            val showAiPrompt = matchesQuery("AI Prompt Studio Generator")
            val showCreatorTools = matchesQuery("Exam Creator Tools Batch")
            val showPrintPdf = matchesQuery("Print PDF Offline Web OMR")
            val showShareBackup = matchesQuery("Share Backup Export Vault Json")
            val showStudioGroup = showPdfStudio || showAiPrompt || showCreatorTools || showPrintPdf || showShareBackup

            val showStudyTracker = matchesQuery("Today Study Tracker History Analytics Time")
            val showPsychometrics = matchesQuery("Psychometric CTT Item Difficulty")
            val showAnalyticsGroup = showStudyTracker || showPsychometrics

            val showPlanner = matchesQuery("Study Planner Focus Clock Pomodoro Todo")
            val showBrain = matchesQuery("Brain Calm Lab Memory Reset")
            val showVoice = matchesQuery("Dictate Voice Studio Speak Practice")
            val showGuide = matchesQuery("App Guide Feature Finder Help")
            val showPlannerGroup = showPlanner || showBrain || showVoice || showGuide

            if (!showAppearanceGroup && !showStudioGroup && !showAnalyticsGroup && !showPlannerGroup) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No matching menu tools",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { drawerSearchQuery = "" },
                        modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                    ) {
                        Text("Clear Filter", fontWeight = FontWeight.Bold, color = colors.teal)
                    }
                }
            }

            if (showAppearanceGroup) {
                DrawerGroupHeader(
                    title = "APPEARANCE & SCAN",
                    expanded = expandAppearanceGroup || query.isNotEmpty(),
                    onToggle = { expandAppearanceGroup = !expandAppearanceGroup }
                )
                AnimatedVisibility(
                    visible = expandAppearanceGroup || query.isNotEmpty(),
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        if (showDark) {
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = "Eye-Safe Dark Mode",
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (colors.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null,
                                        tint = if (colors.isDark) colors.teal else colors.inkBold
                                    )
                                },
                                badge = {
                                    Switch(
                                        checked = colors.isDark,
                                        onCheckedChange = { onToggleThemeMode() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = com.example.ui.theme.contrastOn(colors.teal),
                                            checkedTrackColor = colors.teal
                                        )
                                    )
                                },
                                selected = false,
                                onClick = onToggleThemeMode,
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_dark_mode")
                            )
                        }
                        if (showAppearance) {
                            val appearanceBadgeText = "$appearanceProfileTitle • $colorSchemeTitle • $fontScaleShortTitle"
                            NavigationDrawerItem(
                                label = {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Appearance & Typography",
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.tealLight,
                                            border = BorderStroke(0.6.dp, colors.border)
                                        ) {
                                            Text(
                                                text = appearanceBadgeText,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.tealDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                },
                                icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = colors.teal) },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenThemePalette()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .heightIn(min = tokens.minTouchTarget)
                                    .testTag("drawer_theme_palette")
                            )
                        }
                        // [DEPRECATED 2026-12-03] Reason: Deduplicated "Typography & Font Scale" drawer row into unified "Appearance & Typography" entry opening Appearance Studio. Restore if: a separate standalone FontSizeSelectorDialog row is desired.
                        // if (showFont) { NavigationDrawerItem(..., onClick = { onCloseDrawer(); onOpenFontSize() }, modifier = Modifier.testTag("drawer_font_scale")) }
                        if (showOmr) {
                            NavigationDrawerItem(
                                label = { Text("Scan Physical OMR", fontWeight = FontWeight.Medium) },
                                icon = {
                                    Icon(
                                        Icons.Default.DocumentScanner,
                                        contentDescription = null,
                                        tint = colors.teal
                                    )
                                },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenOmrScanner()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_omr_scanner")
                            )
                        }
                    }
                }
            }

            if (showStudioGroup) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = colors.border)
                DrawerGroupHeader(
                    title = "STUDIO & TOOLS",
                    expanded = expandStudioGroup || query.isNotEmpty(),
                    onToggle = { expandStudioGroup = !expandStudioGroup }
                )
                AnimatedVisibility(
                    visible = expandStudioGroup || query.isNotEmpty(),
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        if (showPdfStudio) {
                            NavigationDrawerItem(
                                label = { Text("PDF & Image Studio", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Description, contentDescription = null, tint = colors.teal) },
                                selected = selectedTab == 8,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(8)
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_pdf_studio")
                            )
                        }
                        if (showAiPrompt) {
                            NavigationDrawerItem(
                                label = { Text("AI Prompt Studio", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.teal) },
                                selected = selectedTab == 5,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(5)
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_ai_prompt")
                            )
                        }
                        if (showCreatorTools) {
                            NavigationDrawerItem(
                                label = { Text("Exam Creator Tools", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Tune, contentDescription = null, tint = colors.inkBold) },
                                selected = selectedTab == 4,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(4)
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_creator_tools")
                            )
                        }
                        if (showPrintPdf) {
                            NavigationDrawerItem(
                                label = { Text("Print / PDF / Offline Web", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Print, contentDescription = null, tint = colors.inkBold) },
                                selected = selectedTab == 3,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(3)
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_print_pdf")
                            )
                        }
                        if (showShareBackup) {
                            NavigationDrawerItem(
                                label = { Text("Share & Backup", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Share, contentDescription = null, tint = colors.inkBold) },
                                selected = selectedTab == 6,
                                onClick = {
                                    onCloseDrawer()
                                    onSelectTab(6)
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_share_backup")
                            )
                        }
                    }
                }
            }

            if (showAnalyticsGroup) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = colors.border)
                DrawerGroupHeader(
                    title = "ANALYTICS",
                    expanded = expandAnalyticsGroup || query.isNotEmpty(),
                    onToggle = { expandAnalyticsGroup = !expandAnalyticsGroup }
                )
                AnimatedVisibility(
                    visible = expandAnalyticsGroup || query.isNotEmpty(),
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        if (showStudyTracker) {
                            NavigationDrawerItem(
                                label = { Text("Today Study Tracker & History", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Timer, contentDescription = null, tint = colors.teal) },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenHistoricalAnalytics()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_study_tracker")
                            )
                        }
                        if (showPsychometrics) {
                            NavigationDrawerItem(
                                label = { Text("Psychometric CTT", fontWeight = FontWeight.Medium) },
                                icon = {
                                    Icon(
                                        Icons.Default.Assessment,
                                        contentDescription = null,
                                        tint = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                    )
                                },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenPsychometrics()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_psychometrics")
                            )
                        }
                    }
                }
            }

            if (showPlannerGroup) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = colors.border)
                DrawerGroupHeader(
                    title = "PLANNER & HELP",
                    expanded = expandPlannerGroup || query.isNotEmpty(),
                    onToggle = { expandPlannerGroup = !expandPlannerGroup }
                )
                AnimatedVisibility(
                    visible = expandPlannerGroup || query.isNotEmpty(),
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        if (showPlanner) {
                            NavigationDrawerItem(
                                label = { Text("Study Planner & Focus Clock", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Checklist, contentDescription = null, tint = colors.teal) },
                                badge = if (pendingTodoCount > 0 || dueSuggestionsCount > 0) {
                                    {
                                        Text(
                                            text = "${pendingTodoCount + dueSuggestionsCount}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.teal
                                        )
                                    }
                                } else null,
                                selected = showStudyPlanner,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenStudyPlanner()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_study_planner")
                            )
                        }
                        if (showBrain) {
                            NavigationDrawerItem(
                                label = { Text("Brain & Calm Lab", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Psychology, contentDescription = null, tint = colors.teal) },
                                selected = showBrainLab,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenBrainLab()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_brain_lab")
                            )
                        }
                        if (showVoice) {
                            NavigationDrawerItem(
                                label = { Text("Dictate & Voice Studio", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = colors.teal) },
                                selected = selectedTab == 7 || showVoicePractice,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenVoicePractice()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_voice_practice")
                            )
                        }
                        if (hasActivePaper) {
                            NavigationDrawerItem(
                                label = { Text("Edit Paper Details", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.teal) },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onEditActivePaperDetails()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_edit_paper_details")
                            )
                            NavigationDrawerItem(
                                label = { Text("Share Active Question Set", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.Default.Share, contentDescription = null, tint = colors.inkBold) },
                                selected = false,
                                onClick = {
                                    onCloseDrawer()
                                    onShareActivePaper()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_share_active_paper")
                            )
                        }
                        if (showGuide) {
                            NavigationDrawerItem(
                                label = { Text("App Guide & Feature Finder", fontWeight = FontWeight.Medium) },
                                icon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = colors.inkBold) },
                                selected = showAppGuide,
                                onClick = {
                                    onCloseDrawer()
                                    onOpenAppGuide()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_app_guide")
                            )
                        }
                    }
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
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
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

@Composable
private fun DrawerPinnedShortcutChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(tokens.controlRadius),
        color = colors.surfaceVariant,
        border = BorderStroke(0.75.dp, colors.border),
        modifier = modifier.heightIn(min = tokens.minTouchTarget)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
