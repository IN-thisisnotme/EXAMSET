package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    pendingTodoCount: Int,
    dueSuggestionsCount: Int,
    showStudyPlanner: Boolean,
    showBrainLab: Boolean,
    showVoicePractice: Boolean,
    showAppGuide: Boolean,
    onCloseDrawer: () -> Unit,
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
    onOpenAppGuide: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val drawerTopInset = rememberStableSafeDrawingTopDp()
    val drawerBottomInset = rememberStableSafeDrawingBottomDp()
    // [DEPRECATED 2026-12-01] Reason: Outer .padding(top = ..., bottom = ...) floated the drawer box mid-screen; applying safe-area insets inside the scrollable column anchors the drawer cleanly edge-to-edge vertically. Restore if: floating inset card drawer is desired.
    ModalDrawerSheet(
        drawerContainerColor = colors.surface,
        drawerContentColor = colors.inkBold,
        drawerShape = RoundedCornerShape(topEnd = tokens.dialogRadius, bottomEnd = tokens.dialogRadius),
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 320.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                .padding(top = drawerTopInset, bottom = drawerBottomInset)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Drawer Branded Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.teal
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = com.example.ui.theme.contrastOn(colors.teal),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ExamSet Studio",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "$savedPapersCount Sets • $foldersCount Folders",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

            Text(
                text = "APPEARANCE & SCAN",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

            val drawerItemColors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = colors.tealLight,
                selectedTextColor = colors.inkBold,
                unselectedTextColor = colors.inkBold,
                selectedIconColor = colors.teal,
                unselectedIconColor = colors.inkBold
            )

            NavigationDrawerItem(
                label = { Text("Eye-Safe Dark Mode", fontWeight = FontWeight.Medium) },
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

            NavigationDrawerItem(
                label = { Text("Appearance & Profile", fontWeight = FontWeight.Medium) },
                icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = colors.teal) },
                badge = {
                    Surface(
                        shape = RoundedCornerShape(tokens.pillRadius),
                        color = colors.tealLight,
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "$appearanceProfileTitle • $colorSchemeTitle",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tealDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenThemePalette()
                },
                colors = drawerItemColors,
                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_theme_palette")
            )

            NavigationDrawerItem(
                label = { Text("Typography & Font Scale", fontWeight = FontWeight.Medium) },
                icon = { Icon(Icons.Default.FormatSize, contentDescription = null, tint = colors.teal) },
                badge = {
                    Text(
                        text = fontScaleShortTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkMuted
                    )
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenFontSize()
                },
                colors = drawerItemColors,
                modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_font_scale")
            )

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

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

            Text(
                text = "STUDIO & TOOLS",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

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

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

            Text(
                text = "ANALYTICS",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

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

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)

            Text(
                text = "PLANNER & HELP",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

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
