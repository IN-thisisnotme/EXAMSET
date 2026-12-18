package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
// [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed inside Dialog windows; replaced with decorView-backed safe floor. Restore if: reverting to raw navigationBarsPadding.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
// [DEPRECATED 2026-12-16] Reason: Replaced Material OutlinedTextField with iOS filled well BasicTextField. Restore if: reverting custom MB limit field to M3 OutlinedTextField.
// import androidx.compose.material3.OutlinedTextField
// import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.model.BottomQuickActionConfig
import com.example.model.FloatingToolbarOrientation
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.QuickActionId
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.PdfAnnotationUiTokens
import com.example.ui.theme.resolvePdfAnnotationUiTokens

private val IosSwitchGreen = Color(0xFF34C759)

@Composable
internal fun PdfStudioSettingsDialog(
    quotaState: ImportQuotaState,
    defaultAppearance: ReadingAppearance,
    defaultReadingMode: ReadingMode,
    onDismiss: () -> Unit,
    onSaveQuotaSettings: (
        preset: ImportPolicyPreset,
        customPerFileLimitMb: Int
    ) -> Unit,
    onSetDefaultAppearance: (ReadingAppearance) -> Unit,
    onSetDefaultReadingMode: (ReadingMode) -> Unit,
    tabLayoutMode: TabLayoutMode = TabLayoutMode.ADAPTIVE,
    onSetTabLayoutMode: (TabLayoutMode) -> Unit = {},
    restoreWorkspaceOnStartup: Boolean = true,
    onSetRestoreWorkspaceOnStartup: (Boolean) -> Unit = {},
    workspaceVisibility: WorkspaceVisibility = WorkspaceVisibility.STANDARD,
    onSetWorkspaceVisibility: (WorkspaceVisibility) -> Unit = {},
    quickActionConfig: BottomQuickActionConfig = BottomQuickActionConfig(),
    onSaveQuickActionConfig: (BottomQuickActionConfig) -> Unit = {},
    onResetToolbars: () -> Unit = {},
    immersiveSystemBars: Boolean = false
) {
    val colors = ExamTheme.colors
    val uiTokens = remember(colors.isDark) { resolvePdfAnnotationUiTokens(isLight = !colors.isDark) }

    var selectedPreset by remember(quotaState) { mutableStateOf(quotaState.policyPreset) }
    var customLimitMbText by remember(quotaState) {
        mutableStateOf((quotaState.customPerFileLimitBytes / (1024L * 1024L)).toInt().coerceIn(10, 2048).toString())
    }
    var selectedAppearance by remember(defaultAppearance) { mutableStateOf(defaultAppearance) }
    var selectedReadingMode by remember(defaultReadingMode) { mutableStateOf(defaultReadingMode) }
    var selectedTabLayoutMode by remember(tabLayoutMode) { mutableStateOf(tabLayoutMode) }
    var selectedRestoreOnStartup by remember(restoreWorkspaceOnStartup) { mutableStateOf(restoreWorkspaceOnStartup) }
    var selectedVisibility by remember(workspaceVisibility) { mutableStateOf(workspaceVisibility) }
    var draftQuickConfig by remember(quickActionConfig) { mutableStateOf(quickActionConfig) }

    val customMbParsed = customLimitMbText.trim().toIntOrNull()
    val isCustomMbValid = selectedPreset != ImportPolicyPreset.CUSTOM ||
        (customMbParsed != null && customMbParsed in 10..2048)
    val canSave = isCustomMbValid

    val handleSave: () -> Unit = {
        if (canSave) {
            val safeCustomMb = (customMbParsed ?: 250).coerceIn(10, 2048)
            onSaveQuotaSettings(
                selectedPreset,
                safeCustomMb
            )
            onSetDefaultAppearance(selectedAppearance)
            onSetDefaultReadingMode(selectedReadingMode)
            onSetTabLayoutMode(selectedTabLayoutMode)
            onSetRestoreWorkspaceOnStartup(selectedRestoreOnStartup)
            onSetWorkspaceVisibility(selectedVisibility)
            onSaveQuickActionConfig(draftQuickConfig)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        SyncPdfDialogSystemBars(enabled = immersiveSystemBars)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isWide = maxWidth >= 600.dp
            val isLandscape = maxWidth > maxHeight
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val stableNavBottom = if (immersiveSystemBars) 0.dp else rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
            val minGestureFloor = if (immersiveSystemBars) 12.dp else 28.dp
            val sheetBottomInset = if (imeBottomDp > 0.dp) 0.dp else maxOf(composeNavBottom, stableNavBottom, minGestureFloor)
            val composeTopInset = maxOf(
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            )
            val topSafeInset = if (immersiveSystemBars) {
                composeTopInset
            } else {
                maxOf(composeTopInset, rememberStableSafeDrawingTopDp(isLandscape = isLandscape))
            }
            // [DEPRECATED 2026-12-16] Reason: Uncapped sheetMaxHeight and raw navigationBarsPadding() could clip status/gesture bars. Restore if: reverting custom detent sizing.
            // val sheetMaxHeight = (maxHeight * 0.90f).coerceAtLeast(360.dp)
            // val outerBottomPadding = if (isWide) 24.dp else 0.dp
            val availableSheetHeight = (maxHeight - topSafeInset - 12.dp).coerceAtLeast(220.dp)
            val sheetMaxHeight = minOf(maxHeight * 0.94f, availableSheetHeight)
            val sheetShape = if (isWide) {
                RoundedCornerShape(26.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            val outerBottomPadding = if (isWide) maxOf(24.dp, sheetBottomInset + 12.dp) else 0.dp
            val innerBottomPadding = if (isWide) 0.dp else sheetBottomInset

            Surface(
                shape = sheetShape,
                color = uiTokens.sheetSurface,
                contentColor = uiTokens.textPrimary,
                border = BorderStroke(0.6.dp, uiTokens.border.copy(alpha = 0.65f)),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .padding(bottom = outerBottomPadding)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("pdf_studio_settings_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // .navigationBarsPadding()
                        .padding(bottom = innerBottomPadding)
                ) {
                    // iOS Sheet Navigation Header (Grabber + Cancel | Title | Save)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(width = 36.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(uiTokens.textSecondary.copy(alpha = 0.38f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 8.dp)
                                    .semantics { contentDescription = "Cancel" }
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                            }

                            Text(
                                text = "Reader Settings",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = uiTokens.textPrimary,
                                modifier = Modifier.align(Alignment.Center)
                            )

                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = canSave, onClick = handleSave)
                                    .padding(horizontal = 10.dp)
                                    .semantics { contentDescription = "Save Settings" }
                                    .testTag("pdf_save_settings_btn")
                            ) {
                                Text(
                                    text = "Save",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canSave) uiTokens.amberAccent else uiTokens.textSecondary.copy(alpha = 0.4f)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.5f))
                    }

                    // Scrollable Grouped Body (uses Column + verticalScroll so performScrollTo() in UI tests works directly)
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section 1: Import Policy
                        IosSectionHeader("IMPORT POLICY", uiTokens)
                        IosSettingsGroupCard(uiTokens) {
                            ImportPolicyPreset.entries.forEachIndexed { idx, preset ->
                                if (idx > 0) {
                                    HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                                }
                                val isSelected = selectedPreset == preset
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { selectedPreset = preset }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("pdf_preset_card_${preset.wireName}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = uiTokens.textPrimary
                                        )
                                        Text(
                                            text = preset.description,
                                            fontSize = 11.5.sp,
                                            color = uiTokens.textSecondary
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected ${preset.label}",
                                            tint = uiTokens.amberAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (selectedPreset == ImportPolicyPreset.CUSTOM) {
                                HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Custom limit (10 – 2048 MB)",
                                        fontSize = 12.sp,
                                        color = uiTokens.textSecondary
                                    )
                                    BasicTextField(
                                        value = customLimitMbText,
                                        onValueChange = { customLimitMbText = it.filter { ch -> ch.isDigit() } },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(fontSize = 16.sp, color = uiTokens.textPrimary),
                                        cursorBrush = SolidColor(uiTokens.amberAccent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_custom_limit_input"),
                                        decorationBox = { inner ->
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(uiTokens.sheetSurface)
                                                    .border(
                                                        width = 0.8.dp,
                                                        color = if (isCustomMbValid) uiTokens.border.copy(alpha = 0.6f) else uiTokens.danger,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                if (customLimitMbText.isEmpty()) {
                                                    Text("250", fontSize = 16.sp, color = uiTokens.textSecondary.copy(alpha = 0.65f))
                                                }
                                                inner()
                                            }
                                        }
                                    )
                                    if (!isCustomMbValid) {
                                        Text(
                                            text = "Enter 10 – 2048 MB.",
                                            fontSize = 11.5.sp,
                                            color = uiTokens.danger
                                        )
                                    }
                                }
                            }
                        }

                        // [DEPRECATED 2026-12-13] Reason: Monthly Budget section removed from UI per Krishna's decision. Restore if: cumulative monthly import allowance returns.

                        // Section 3: Reader Defaults
                        IosSectionHeader("READER DEFAULTS", uiTokens)
                        IosSettingsGroupCard(uiTokens) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Reading Mode",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                                IosSegmentedRow(
                                    items = ReadingMode.entries,
                                    selected = selectedReadingMode,
                                    labelOf = { mode ->
                                        when (mode) {
                                            ReadingMode.CONTINUOUS -> "Continuous"
                                            ReadingMode.SINGLE_PAGE -> "Single"
                                            ReadingMode.TWO_PAGE -> "2-Page"
                                        }
                                    },
                                    tagOf = { "pdf_default_mode_${it.wireName}" },
                                    uiTokens = uiTokens,
                                    onSelect = { selectedReadingMode = it }
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Paper Appearance",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                                IosSegmentedRow(
                                    items = ReadingAppearance.entries,
                                    selected = selectedAppearance,
                                    labelOf = { it.label },
                                    tagOf = { "pdf_default_appearance_${it.wireName}" },
                                    uiTokens = uiTokens,
                                    onSelect = { selectedAppearance = it }
                                )
                            }
                        }

                        // Section 4: Tabs & Workspace
                        IosSectionHeader("TABS & WORKSPACE", uiTokens)
                        IosSettingsGroupCard(uiTokens) {
                            TabLayoutMode.entries.forEachIndexed { idx, mode ->
                                if (idx > 0) {
                                    HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                                }
                                val active = selectedTabLayoutMode == mode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { selectedTabLayoutMode = mode }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("pdf_tab_layout_${mode.wireName}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = uiTokens.textPrimary
                                    )
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected ${mode.label}",
                                            tint = uiTokens.amberAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                            IosSwitchRow(
                                title = "Restore Tabs on Launch",
                                subtitle = "Reopen tabs, zoom & page positions",
                                checked = selectedRestoreOnStartup,
                                uiTokens = uiTokens,
                                tag = "pdf_restore_startup_switch",
                                onCheckedChange = { selectedRestoreOnStartup = it }
                            )

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Chrome Visibility",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                                IosSegmentedRow(
                                    items = WorkspaceVisibility.entries,
                                    selected = selectedVisibility,
                                    labelOf = { it.label },
                                    tagOf = { "pdf_visibility_chip_${it.wireName}" },
                                    uiTokens = uiTokens,
                                    onSelect = { selectedVisibility = it }
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Auto-Hide Delay",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                                val delayOptions = remember {
                                    listOf(2000L to "2.0s", 3500L to "3.5s", 5000L to "5.0s", 8000L to "8.0s")
                                }
                                IosSegmentedRow(
                                    items = delayOptions,
                                    selected = delayOptions.firstOrNull { it.first == draftQuickConfig.autoHideImmersiveMs }
                                        ?: delayOptions[1],
                                    labelOf = { it.second },
                                    tagOf = { "pdf_autohide_delay_${it.first}" },
                                    uiTokens = uiTokens,
                                    onSelect = { pair ->
                                        draftQuickConfig = draftQuickConfig.copy(autoHideImmersiveMs = pair.first)
                                    }
                                )
                            }
                        }

                        // Section 5: Floating Capsule & Quick Bar
                        IosSectionHeader("TOOLBAR & CAPSULE", uiTokens)
                        IosSettingsGroupCard(uiTokens) {
                            IosSwitchRow(
                                title = "Bottom Dock Bar",
                                subtitle = "Zero reserved height when off",
                                checked = draftQuickConfig.visible,
                                uiTokens = uiTokens,
                                tag = "pdf_show_bottom_quick_bar_switch",
                                onCheckedChange = { draftQuickConfig = draftQuickConfig.copy(visible = it) }
                            )
                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                            IosSwitchRow(
                                title = "Compact Dock on Phones",
                                subtitle = null,
                                checked = draftQuickConfig.compactOnPhone,
                                uiTokens = uiTokens,
                                tag = "pdf_compact_quick_bar_switch",
                                onCheckedChange = { draftQuickConfig = draftQuickConfig.copy(compactOnPhone = it) }
                            )
                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Capsule Axis",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                                IosSegmentedRow(
                                    items = FloatingToolbarOrientation.entries,
                                    selected = draftQuickConfig.floatingToolbarOrientation,
                                    labelOf = { it.label },
                                    tagOf = { "pdf_settings_capsule_orient_${it.wireName.lowercase()}" },
                                    uiTokens = uiTokens,
                                    onSelect = { orient ->
                                        draftQuickConfig = draftQuickConfig.copy(
                                            floatingToolbarOrientation = orient,
                                            portraitLayout = draftQuickConfig.portraitLayout?.copy(orientation = orient),
                                            landscapeLayout = draftQuickConfig.landscapeLayout?.copy(orientation = orient)
                                        )
                                    }
                                )
                            }

                            HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        draftQuickConfig = draftQuickConfig.copy(
                                            floatingToolbarXNorm = 0.94f,
                                            floatingToolbarYNorm = 0.45f,
                                            floatingToolbarOrientation = FloatingToolbarOrientation.VERTICAL,
                                            portraitLayout = null,
                                            landscapeLayout = null
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("pdf_settings_capsule_reset_btn")
                            ) {
                                Text(
                                    text = "Reset Capsule Position",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = uiTokens.amberAccent
                                )
                            }
                        }

                        // Section 6: Quick-Action Reordering
                        IosSectionHeader("DOCK ACTIONS (${draftQuickConfig.actions.size})", uiTokens)
                        val orderedAllActions = remember(draftQuickConfig.actions) {
                            draftQuickConfig.actions + QuickActionId.entries.filter { it !in draftQuickConfig.actions }
                        }
                        IosSettingsGroupCard(uiTokens) {
                            orderedAllActions.forEachIndexed { idx, action ->
                                if (idx > 0) {
                                    HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                                }
                                val enabled = action in draftQuickConfig.actions
                                val enabledIdx = draftQuickConfig.actions.indexOf(action)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { on ->
                                            val nextList = if (on) {
                                                draftQuickConfig.actions + action
                                            } else {
                                                val filtered = draftQuickConfig.actions.filterNot { it == action }
                                                if (filtered.isEmpty()) draftQuickConfig.actions else filtered
                                            }
                                            draftQuickConfig = draftQuickConfig.copy(actions = nextList)
                                        },
                                        colors = iosSwitchColors(uiTokens),
                                        modifier = Modifier.testTag("pdf_qa_toggle_${action.wireName.lowercase()}")
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = action.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (enabled) uiTokens.textPrimary else uiTokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (enabled) {
                                        IconButton(
                                            onClick = {
                                                if (enabledIdx > 0) {
                                                    val mutable = draftQuickConfig.actions.toMutableList()
                                                    val item = mutable.removeAt(enabledIdx)
                                                    mutable.add(enabledIdx - 1, item)
                                                    draftQuickConfig = draftQuickConfig.copy(actions = mutable)
                                                }
                                            },
                                            enabled = enabledIdx > 0,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_qa_up_${action.wireName.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowUpward,
                                                contentDescription = "Move ${action.label} up",
                                                tint = if (enabledIdx > 0) uiTokens.textPrimary else uiTokens.textSecondary.copy(alpha = 0.3f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (enabledIdx in 0 until draftQuickConfig.actions.lastIndex) {
                                                    val mutable = draftQuickConfig.actions.toMutableList()
                                                    val item = mutable.removeAt(enabledIdx)
                                                    mutable.add(enabledIdx + 1, item)
                                                    draftQuickConfig = draftQuickConfig.copy(actions = mutable)
                                                }
                                            },
                                            enabled = enabledIdx in 0 until draftQuickConfig.actions.lastIndex,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_qa_down_${action.wireName.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowDownward,
                                                contentDescription = "Move ${action.label} down",
                                                tint = if (enabledIdx in 0 until draftQuickConfig.actions.lastIndex) {
                                                    uiTokens.textPrimary
                                                } else {
                                                    uiTokens.textSecondary.copy(alpha = 0.3f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Reset All Toolbars Inset Row
                        IosSettingsGroupCard(uiTokens) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        draftQuickConfig = BottomQuickActionConfig()
                                        selectedTabLayoutMode = TabLayoutMode.ADAPTIVE
                                        selectedVisibility = WorkspaceVisibility.STANDARD
                                        onResetToolbars()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("pdf_reset_toolbars_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = uiTokens.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reset Toolbars to Default",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = uiTokens.danger
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun IosSectionHeader(title: String, uiTokens: PdfAnnotationUiTokens) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = uiTokens.textSecondary,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun IosSettingsGroupCard(
    uiTokens: PdfAnnotationUiTokens,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(uiTokens.tileSurface),
        content = content
    )
}

@Composable
private fun IosSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    uiTokens: PdfAnnotationUiTokens,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = uiTokens.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = uiTokens.textSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = iosSwitchColors(uiTokens),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun <T> IosSegmentedRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    tagOf: (T) -> String,
    uiTokens: PdfAnnotationUiTokens,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(uiTokens.sheetSurface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEach { item ->
            val active = item == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) uiTokens.tileSurface else Color.Transparent)
                    .then(
                        if (active) {
                            Modifier.border(
                                0.6.dp,
                                uiTokens.border.copy(alpha = 0.55f),
                                RoundedCornerShape(8.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 4.dp)
                    .testTag(tagOf(item))
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) uiTokens.amberAccent else uiTokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun iosSwitchColors(uiTokens: PdfAnnotationUiTokens) = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = IosSwitchGreen,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = uiTokens.trackInactive,
    uncheckedBorderColor = Color.Transparent
)

// [DEPRECATED 2026-12-16] Reason: Replaced OutlinedTextField with iOS BasicTextField well above. Restore if: reverting custom MB limit field to M3 OutlinedTextField.
// @Composable
// private fun iosTextFieldColors(uiTokens: PdfAnnotationUiTokens) = OutlinedTextFieldDefaults.colors(...)
