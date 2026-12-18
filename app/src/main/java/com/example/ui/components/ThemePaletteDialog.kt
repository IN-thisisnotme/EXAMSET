package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppFontScaleMode
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ColorSchemePreset
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.NavigationLayoutPreference
import com.example.data.ThemeCategory
import com.example.data.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolveExamColorPalette

@Composable
fun ThemePaletteDialog(
    viewModel: MainViewModel,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()

    val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val activePreset by viewModel.colorSchemePreset.collectAsStateWithLifecycle()
    val appearance by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val fontScaleMode by viewModel.fontScaleMode.collectAsStateWithLifecycle()
    val currentExamMode by viewModel.examMode.collectAsStateWithLifecycle()
    val currentUpscProfile by viewModel.upscProfileState.collectAsStateWithLifecycle()

    // Stage all studio edits locally so browsing themes, fonts, and profiles never flickers the underlying screen.
    var draftThemeMode by remember { mutableStateOf(currentThemeMode) }
    var draftPreset by remember { mutableStateOf(activePreset) }
    var draftAppearance by remember { mutableStateOf(appearance) }
    var draftFontScaleMode by remember { mutableStateOf(fontScaleMode) }
    var draftExamMode by remember { mutableStateOf(currentExamMode) }
    var draftUpscYear by remember { mutableIntStateOf(currentUpscProfile.targetYear) }
    var draftUpscPaper by remember { mutableStateOf(currentUpscProfile.preferredPaper) }
    val draftProfileSnapshots = remember {
        mutableStateMapOf<AppearanceProfile, AppearanceSettings>().apply {
            AppearanceProfile.entries.forEach { prof ->
                put(
                    prof,
                    if (prof == appearance.profile) appearance else viewModel.savedSettingsForProfile(prof)
                )
            }
        }
    }

    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var activeSectionTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var previewExpanded by remember { mutableStateOf(true) }

    val draftIsDark = when (draftThemeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == ThemeCategory.ALL) {
            ColorSchemePreset.entries
        } else {
            ColorSchemePreset.entries.filter { it.category == selectedCategory }
        }
    }

    fun updateDraftAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        val updated = transform(draftAppearance)
        draftAppearance = updated
        draftProfileSnapshots[updated.profile] = updated
    }

    fun switchDraftProfile(profile: AppearanceProfile) {
        draftProfileSnapshots[draftAppearance.profile] = draftAppearance
        val loaded = draftProfileSnapshots[profile] ?: AppearanceSettings.defaultsFor(profile)
        draftAppearance = loaded
    }

    fun resetActiveDraftProfile() {
        val defaults = AppearanceSettings.defaultsFor(draftAppearance.profile)
        draftAppearance = defaults
        draftProfileSnapshots[defaults.profile] = defaults
    }

    val themeBodyScrollState = rememberScrollState()
    val styleBodyScrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isTablet = maxWidth >= 600.dp
            val maxDialogHeight = (maxHeight * 0.92f).coerceAtLeast(280.dp)
            Card(
                modifier = Modifier
                    .widthIn(max = if (isTablet) 640.dp else 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .testTag("theme_palette_dialog"),
                shape = RoundedCornerShape(tokens.dialogRadius),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.tealLight)
                                .border(1.dp, colors.borderLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Appearance Studio",
                                tint = colors.tealDark,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Appearance Studio",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${draftAppearance.profile.title}${if (draftAppearance.isCustomized) " (Custom)" else ""} • ${draftPreset.title} • ${if (draftIsDark) "Dark" else "Light"}",
                                fontSize = 11.5.sp,
                                color = colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(
                            onClick = { resetActiveDraftProfile() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("appearance_reset_default_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2-tab switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(tokens.controlRadius))
                            .background(colors.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Profiles & Theme", "Style & Layout").forEachIndexed { idx, label ->
                            val selected = activeSectionTab == idx
                            Surface(
                                onClick = { activeSectionTab = idx },
                                shape = RoundedCornerShape((tokens.controlRadius - 2.dp).coerceAtLeast(6.dp)),
                                color = if (selected) colors.surface else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, colors.border) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        this.selected = selected
                                        this.role = Role.Tab
                                    }
                                    .testTag("appearance_tab_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.inkBold else colors.inkMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Single unified scrollable workspace fixes short landscape & high font scale clipping in both tabs
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(if (activeSectionTab == 0) themeBodyScrollState else styleBodyScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppearanceStudioPreview(
                            draftPreset = draftPreset,
                            draftIsDark = draftIsDark,
                            draftAppearance = draftAppearance,
                            draftFontScaleMode = draftFontScaleMode,
                            expanded = previewExpanded,
                            onToggleExpanded = { previewExpanded = !previewExpanded }
                        )

                        if (activeSectionTab == 0) {
                            UpscWorkspaceModeSettingsCard(
                                draftExamMode = draftExamMode,
                                draftTargetYear = draftUpscYear,
                                draftPreferredPaper = draftUpscPaper,
                                onSelectExamMode = { draftExamMode = it },
                                onSelectTargetYear = { draftUpscYear = it },
                                onSelectPreferredPaper = { draftUpscPaper = it }
                            )

                            // 1. Four Selectable Appearance Profiles (preserving custom overrides per profile)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("INTERFACE PROFILE", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppearanceProfile.entries.forEach { profile ->
                                        val isSelected = draftAppearance.profile == profile
                                        val snapshot = draftProfileSnapshots[profile] ?: AppearanceSettings.defaultsFor(profile)
                                        val badgeLabel = when {
                                            snapshot.isCustomized -> "Custom"
                                            profile == AppearanceProfile.MINIMAL -> "Default"
                                            else -> "Preset"
                                        }
                                        Surface(
                                            onClick = { switchDraftProfile(profile) },
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = if (isSelected) colors.teal else colors.surfaceVariant.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.2.dp else 0.8.dp,
                                                color = if (isSelected) colors.teal else colors.border
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .semantics(mergeDescendants = true) {
                                                    this.selected = isSelected
                                                    this.role = Role.Tab
                                                }
                                                .testTag("appearance_profile_${profile.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = profile.title,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) contrastOn(colors.teal) else colors.inkBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Text(
                                                    text = badgeLabel,
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) contrastOn(colors.teal).copy(alpha = 0.88f) else colors.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Mode Selector (System, Light, Dark)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("THEME MODE", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(tokens.controlRadius))
                                        .background(colors.surfaceVariant)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val modes = listOf(
                                        Triple(ThemeMode.SYSTEM, "System", Icons.Default.BrightnessAuto),
                                        Triple(ThemeMode.LIGHT, "Light", Icons.Default.LightMode),
                                        Triple(ThemeMode.DARK, "Dark", Icons.Default.DarkMode)
                                    )
                                    modes.forEach { (mode, label, icon) ->
                                        val isSelected = draftThemeMode == mode
                                        val btnBg by animateColorAsState(
                                            targetValue = if (isSelected) colors.surface else Color.Transparent,
                                            animationSpec = tween(tokens.motionDurationMs(180)),
                                            label = "mode_bg"
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape((tokens.controlRadius - 2.dp).coerceAtLeast(6.dp)))
                                                .clickable { draftThemeMode = mode }
                                                .semantics(mergeDescendants = true) {
                                                    this.selected = isSelected
                                                    this.role = Role.Tab
                                                }
                                                .testTag("theme_mode_${mode.name.lowercase()}"),
                                            shape = RoundedCornerShape((tokens.controlRadius - 2.dp).coerceAtLeast(6.dp)),
                                            color = btnBg,
                                            border = if (isSelected) BorderStroke(1.dp, colors.border) else null
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) colors.teal else colors.inkMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) colors.inkBold else colors.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                            // 3. Color Themes Category Filter & Presets
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeadingLabel("COLOR PALETTES (${filteredPresets.size})", colors)
                                    Text(
                                        text = "Previewed live above",
                                        fontSize = 10.5.sp,
                                        color = colors.inkMuted
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeCategory.entries.forEach { cat ->
                                        val isCatSelected = selectedCategory == cat
                                        FilterChip(
                                            selected = isCatSelected,
                                            onClick = { selectedCategory = cat },
                                            label = {
                                                Text(
                                                    text = cat.label,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.teal,
                                                selectedLabelColor = contrastOn(colors.teal),
                                                containerColor = colors.surfaceVariant,
                                                labelColor = colors.ink
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isCatSelected,
                                                borderColor = colors.border,
                                                selectedBorderColor = colors.teal
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("theme_category_${cat.name.lowercase()}")
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredPresets.forEach { preset ->
                                        val isSelected = draftPreset == preset
                                        val previewPalette = remember(preset, draftIsDark, context) {
                                            resolveExamColorPalette(preset, draftIsDark, context)
                                        }

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(tokens.cardRadius))
                                                .clickable { draftPreset = preset }
                                                .semantics(mergeDescendants = true) {
                                                    this.selected = isSelected
                                                    this.role = Role.RadioButton
                                                }
                                                .testTag("color_preset_${preset.name.lowercase()}"),
                                            shape = RoundedCornerShape(tokens.cardRadius),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) {
                                                    colors.tealLight.copy(alpha = if (colors.isDark) 0.55f else 0.7f)
                                                } else {
                                                    colors.surfaceVariant.copy(alpha = 0.45f)
                                                }
                                            ),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.8.dp else 1.dp,
                                                color = if (isSelected) colors.teal else colors.border
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(tokens.pillRadius))
                                                        .border(1.dp, colors.border, RoundedCornerShape(tokens.pillRadius)),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(modifier = Modifier.size(width = 11.dp, height = 26.dp).background(previewPalette.background))
                                                    Box(modifier = Modifier.size(width = 11.dp, height = 26.dp).background(previewPalette.surface))
                                                    Box(modifier = Modifier.size(width = 11.dp, height = 26.dp).background(previewPalette.teal))
                                                    Box(modifier = Modifier.size(width = 11.dp, height = 26.dp).background(previewPalette.navyBanner))
                                                }

                                                Spacer(modifier = Modifier.width(12.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = preset.title,
                                                            fontSize = 14.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                            color = if (isSelected) colors.inkBold else colors.ink,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (preset.styleTag.isNotBlank()) {
                                                            Surface(
                                                                shape = RoundedCornerShape(tokens.pillRadius),
                                                                color = if (preset == ColorSchemePreset.MINIMAL || preset == ColorSchemePreset.EYE_COMFORT) {
                                                                    colors.tealLight
                                                                } else {
                                                                    colors.surface
                                                                },
                                                                border = BorderStroke(0.6.dp, colors.border)
                                                            ) {
                                                                Text(
                                                                    text = preset.styleTag,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = if (preset == ColorSchemePreset.MINIMAL || preset == ColorSchemePreset.EYE_COMFORT) {
                                                                        colors.tealDark
                                                                    } else {
                                                                        colors.inkMuted
                                                                    },
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = preset.subtitle,
                                                        fontSize = 11.5.sp,
                                                        color = colors.inkMuted,
                                                        lineHeight = 15.sp
                                                    )
                                                }

                                                if (isSelected) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(colors.teal),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Selected theme",
                                                            tint = contrastOn(colors.teal),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Style & Layout Tab: Typography, Font Scale, Density, Card Surface, Corner Radius, Navigation, Motion, Accessibility
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("TYPEFACE (DEFAULT: INTER)", colors)
                                // [DEPRECATED 2026-12-03] Reason: FlowRow wrapped typeface pills across multiple rows; single horizontal scroll strip matches studio ergonomics. Restore if: wrapping grid is preferred.
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppFontChoice.entries.forEach { fontChoice ->
                                        OptionPillChip(
                                            label = fontChoice.title,
                                            selected = draftAppearance.fontChoice == fontChoice,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(fontChoice = fontChoice) } },
                                            modifier = Modifier.testTag("appearance_font_${fontChoice.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("TEXT SCALING & ACCESSIBILITY", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppFontScaleMode.entries.forEach { scaleMode ->
                                        val shortLabel = scaleMode.title.substringBefore(" (")
                                        OptionPillChip(
                                            label = shortLabel,
                                            selected = draftFontScaleMode == scaleMode,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { draftFontScaleMode = scaleMode },
                                            modifier = Modifier.testTag("appearance_scale_${scaleMode.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("CONTENT DENSITY", colors)
                                // [DEPRECATED 2026-12-03] Reason: Weighted row clipped "Comfortable" on narrow screens; horizontal scroll preserves full chip labels. Restore if: equal-width tabs are desired.
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ContentDensity.entries.forEach { d ->
                                        OptionPillChip(
                                            label = d.title,
                                            selected = draftAppearance.density == d,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(density = d) } },
                                            modifier = Modifier.testTag("appearance_density_${d.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("CARD SURFACE STYLE", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CardSurfaceStyle.entries.forEach { cs ->
                                        OptionPillChip(
                                            label = cs.title,
                                            selected = draftAppearance.cardStyle == cs,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(cardStyle = cs) } },
                                            modifier = Modifier.testTag("appearance_card_${cs.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("CORNER RADIUS", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CornerRadiusPreset.entries.forEach { cr ->
                                        OptionPillChip(
                                            label = cr.title,
                                            selected = draftAppearance.cornerRadius == cr,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(cornerRadius = cr) } },
                                            modifier = Modifier.testTag("appearance_radius_${cr.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("NAVIGATION LAYOUT", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavigationLayoutPreference.entries.forEach { navPref ->
                                        OptionPillChip(
                                            label = navPref.title,
                                            selected = draftAppearance.navigationLayout == navPref,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(navigationLayout = navPref) } },
                                            modifier = Modifier.testTag("appearance_nav_${navPref.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("ANIMATION INTENSITY", colors)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimationIntensity.entries.forEach { anim ->
                                        OptionPillChip(
                                            label = anim.title,
                                            selected = draftAppearance.animationIntensity == anim,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { updateDraftAppearance { it.copy(animationIntensity = anim) } },
                                            modifier = Modifier.testTag("appearance_motion_${anim.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        updateDraftAppearance { it.copy(distractionFreeReading = !it.distractionFreeReading) }
                                    }
                                    .semantics(mergeDescendants = true) {
                                        this.role = Role.Switch
                                        this.toggleableState = ToggleableState(draftAppearance.distractionFreeReading)
                                    }
                                    .testTag("appearance_distraction_free_toggle")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Distraction-Free Reading",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkBold
                                        )
                                        Text(
                                            text = "Generous line spacing & calm study typography across tests and notes",
                                            fontSize = 11.5.sp,
                                            color = colors.inkMuted,
                                            lineHeight = 15.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = draftAppearance.distractionFreeReading,
                                        onCheckedChange = null
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Predictable Cancel / Apply footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("appearance_cancel_button"),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = "Cancel",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.inkBold
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.applyAppearanceStudioSelection(
                                    themeMode = draftThemeMode,
                                    colorSchemePreset = draftPreset,
                                    appearanceSettings = draftAppearance,
                                    fontScaleMode = draftFontScaleMode,
                                    profileSnapshots = draftProfileSnapshots.toMap()
                                )
                                viewModel.updateUpscWorkspaceSettings(
                                    mode = draftExamMode,
                                    targetYear = draftUpscYear,
                                    preferredPaper = draftUpscPaper
                                )
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("theme_dialog_done"),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            )
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeadingLabel(text: String, colors: ExamColorPalette) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = colors.inkMuted,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun OptionPillChip(
    label: String,
    selected: Boolean,
    colors: ExamColorPalette,
    radius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(radius),
        color = if (selected) colors.teal else colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) colors.teal else colors.border
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { this.selected = selected }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) contrastOn(colors.teal) else colors.inkBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
