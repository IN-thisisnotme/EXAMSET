package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppFontScaleMode
import com.example.data.AppearanceProfile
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePaletteDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val activePreset by viewModel.colorSchemePreset.collectAsStateWithLifecycle()
    val appearance by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val fontScaleMode by viewModel.fontScaleMode.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var activeSectionTab by remember { mutableIntStateOf(0) } // 0 = Profiles & Theme, 1 = Style & Layout

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == ThemeCategory.ALL) {
            ColorSchemePreset.entries
        } else {
            ColorSchemePreset.entries.filter { it.category == selectedCategory }
        }
    }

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
                    .widthIn(max = if (isTablet) 620.dp else 560.dp)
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
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.tealLight)
                                .border(1.dp, colors.borderLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Appearance and Theme",
                                tint = colors.tealDark,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Appearance & Studio",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "${appearance.profile.title} • ${activePreset.title} • ${if (colors.isDark) "Dark" else "Light"}",
                                fontSize = 12.sp,
                                color = colors.inkMuted
                            )
                        }
                        TextButton(
                            onClick = { viewModel.resetAppearanceToProfile(AppearanceProfile.MINIMAL) },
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
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Clean 2-tab switcher keeps options structured & uncluttered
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

                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeSectionTab == 0) {
                        // 1. Four Selectable Appearance Profiles
                        SectionHeadingLabel("APPEARANCE PROFILE", colors)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppearanceProfile.entries.forEach { profile ->
                                val isSelected = appearance.profile == profile
                                Surface(
                                    onClick = { viewModel.selectAppearanceProfile(profile) },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = if (isSelected) colors.teal else colors.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                        color = if (isSelected) colors.teal else colors.border
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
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
                                        if (profile == AppearanceProfile.MINIMAL) {
                                            Text(
                                                text = "Default",
                                                fontSize = 10.sp,
                                                color = if (isSelected) contrastOn(colors.teal).copy(alpha = 0.85f) else colors.inkMuted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 2. Mode Selector (System, Light, Dark)
                        SectionHeadingLabel("THEME MODE", colors)
                        Spacer(modifier = Modifier.height(6.dp))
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
                                val isSelected = currentThemeMode == mode
                                val btnBg by animateColorAsState(
                                    targetValue = if (isSelected) colors.surface else Color.Transparent,
                                    animationSpec = tween(tokens.motionDurationMs(200)),
                                    label = "mode_bg"
                                )
                                val btnText = if (isSelected) colors.inkBold else colors.inkMuted
                                val btnIcon = if (isSelected) colors.teal else colors.inkMuted

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.setThemeMode(mode) }
                                        .testTag("theme_mode_${mode.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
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
                                            contentDescription = label,
                                            tint = btnIcon,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = btnText,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Category Filter Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeadingLabel("COLOR THEMES (${filteredPresets.size})", colors)
                            Text(
                                text = "Applies instantly",
                                fontSize = 10.5.sp,
                                color = colors.inkMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeCategory.entries.forEach { cat ->
                                val isCatSelected = selectedCategory == cat
                                val selectedFg = contrastOn(colors.teal)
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
                                        selectedLabelColor = selectedFg,
                                        containerColor = colors.surfaceVariant,
                                        labelColor = colors.ink
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isCatSelected,
                                        borderColor = colors.border,
                                        selectedBorderColor = colors.teal
                                    ),
                                    modifier = Modifier.testTag("theme_category_${cat.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 4. Color Schemes List
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 110.dp, max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(filteredPresets, key = { it.name }) { preset ->
                                val isSelected = activePreset == preset
                                val previewPalette = resolveExamColorPalette(preset, colors.isDark, context)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewModel.setColorSchemePreset(preset) }
                                        .testTag("color_preset_${preset.name.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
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
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.size(width = 12.dp, height = 28.dp).background(previewPalette.background))
                                            Box(modifier = Modifier.size(width = 12.dp, height = 28.dp).background(previewPalette.surface))
                                            Box(modifier = Modifier.size(width = 12.dp, height = 28.dp).background(previewPalette.teal))
                                            Box(modifier = Modifier.size(width = 12.dp, height = 28.dp).background(previewPalette.navyBanner))
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = preset.title,
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) colors.inkBold else colors.ink,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (preset.styleTag.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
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
                                                            maxLines = 1,
                                                            softWrap = false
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
                    } else {
                        // Style & Layout Customization Tab
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Font Family
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("TYPEFACE (DEFAULT: INTER)", colors)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppFontChoice.entries.forEach { fontChoice ->
                                        OptionPillChip(
                                            label = fontChoice.title,
                                            selected = appearance.fontChoice == fontChoice,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setAppFontChoice(fontChoice) },
                                            modifier = Modifier.testTag("appearance_font_${fontChoice.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Text Scaling
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("TEXT SCALE", colors)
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
                                            selected = fontScaleMode == scaleMode,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setFontScaleMode(scaleMode) },
                                            modifier = Modifier.testTag("appearance_scale_${scaleMode.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Content Density
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeadingLabel("CONTENT DENSITY", colors)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ContentDensity.entries.forEach { d ->
                                        OptionPillChip(
                                            label = d.title,
                                            selected = appearance.density == d,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setContentDensity(d) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("appearance_density_${d.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Card Style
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
                                            selected = appearance.cardStyle == cs,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setCardSurfaceStyle(cs) },
                                            modifier = Modifier.testTag("appearance_card_${cs.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Corner Radius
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
                                            selected = appearance.cornerRadius == cr,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setCornerRadiusPreset(cr) },
                                            modifier = Modifier.testTag("appearance_radius_${cr.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Navigation Layout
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
                                            selected = appearance.navigationLayout == navPref,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setNavigationLayoutPreference(navPref) },
                                            modifier = Modifier.testTag("appearance_nav_${navPref.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Animation Intensity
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
                                            selected = appearance.animationIntensity == anim,
                                            colors = colors,
                                            radius = tokens.pillRadius,
                                            onClick = { viewModel.setAnimationIntensity(anim) },
                                            modifier = Modifier.testTag("appearance_motion_${anim.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Distraction-Free Reading Toggle
                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setDistractionFreeReading(!appearance.distractionFreeReading)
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
                                        checked = appearance.distractionFreeReading,
                                        onCheckedChange = { viewModel.setDistractionFreeReading(it) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Done Button
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("theme_dialog_done"),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        )
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
        modifier = modifier.heightIn(min = 48.dp)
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
