package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BottomQuickActionConfig
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.QuickActionId
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.StudyDocumentGeometry
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioSettingsDialog(
    quotaState: ImportQuotaState,
    defaultAppearance: ReadingAppearance,
    defaultReadingMode: ReadingMode,
    onDismiss: () -> Unit,
    onSaveQuotaSettings: (
        preset: ImportPolicyPreset,
        customPerFileLimitMb: Int,
        monthlyBudgetEnabled: Boolean,
        monthlyBudgetMb: Int,
        monthlyLockEnabled: Boolean
    ) -> Unit,
    onResetMonthlyQuota: () -> Unit,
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
    val tokens = ExamTheme.tokens

    var selectedPreset by remember(quotaState) { mutableStateOf(quotaState.policyPreset) }
    var customLimitMbText by remember(quotaState) {
        mutableStateOf((quotaState.customPerFileLimitBytes / (1024L * 1024L)).toInt().coerceIn(10, 2048).toString())
    }
    var monthlyEnabled by remember(quotaState) { mutableStateOf(quotaState.monthlyBudgetEnabled) }
    var monthlyBudgetMbText by remember(quotaState) {
        mutableStateOf((quotaState.monthlyBudgetBytes / (1024L * 1024L)).toInt().coerceIn(50, 10240).toString())
    }
    var monthlyLockEnabled by remember(quotaState) { mutableStateOf(quotaState.monthlyLockEnabled) }
    var selectedAppearance by remember(defaultAppearance) { mutableStateOf(defaultAppearance) }
    var selectedReadingMode by remember(defaultReadingMode) { mutableStateOf(defaultReadingMode) }
    var selectedTabLayoutMode by remember(tabLayoutMode) { mutableStateOf(tabLayoutMode) }
    var selectedRestoreOnStartup by remember(restoreWorkspaceOnStartup) { mutableStateOf(restoreWorkspaceOnStartup) }
    var selectedVisibility by remember(workspaceVisibility) { mutableStateOf(workspaceVisibility) }
    var draftQuickConfig by remember(quickActionConfig) { mutableStateOf(quickActionConfig) }

    val customMbParsed = customLimitMbText.trim().toIntOrNull()
    val isCustomMbValid = selectedPreset != ImportPolicyPreset.CUSTOM ||
        (customMbParsed != null && customMbParsed in 10..2048)

    val monthlyMbParsed = monthlyBudgetMbText.trim().toIntOrNull()
    val isMonthlyMbValid = !monthlyEnabled || (monthlyMbParsed != null && monthlyMbParsed in 50..10240)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        modifier = Modifier.testTag("pdf_studio_settings_dialog"),
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = immersiveSystemBars)
                Text(
                    text = "PDF Studio Settings & Quota",
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "File Size & Import Policy",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )

                ImportPolicyPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (isSelected) colors.tealLight else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (isSelected) colors.teal else colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { selectedPreset = preset }
                            .testTag("pdf_preset_card_${preset.wireName}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedPreset = preset },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.tealDark)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = preset.description,
                                    fontSize = 11.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }

                if (selectedPreset == ImportPolicyPreset.CUSTOM) {
                    OutlinedTextField(
                        value = customLimitMbText,
                        onValueChange = { customLimitMbText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Custom per-file limit (10 – 2048 MB)") },
                        singleLine = true,
                        isError = !isCustomMbValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = if (!isCustomMbValid) {
                            { Text("Enter a limit between 10 MB and 2048 MB.") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_custom_limit_input")
                    )
                }

                HorizontalDivider(color = colors.borderLight)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Monthly Import Budget (${quotaState.periodKey})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Track cumulative monthly PDF/image imports.",
                            fontSize = 11.sp,
                            color = colors.inkMuted
                        )
                    }
                    Switch(
                        checked = monthlyEnabled,
                        onCheckedChange = { monthlyEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                        modifier = Modifier.testTag("pdf_monthly_budget_switch")
                    )
                }

                if (monthlyEnabled) {
                    OutlinedTextField(
                        value = monthlyBudgetMbText,
                        onValueChange = { monthlyBudgetMbText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Monthly budget cap (50 – 10240 MB)") },
                        singleLine = true,
                        isError = !isMonthlyMbValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = if (!isMonthlyMbValid) {
                            { Text("Enter a budget between 50 MB and 10240 MB.") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_monthly_budget_mb_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Lock imports when monthly budget exhausted",
                            fontSize = 11.5.sp,
                            color = colors.inkBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = monthlyLockEnabled,
                            onCheckedChange = { monthlyLockEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                            modifier = Modifier.testTag("pdf_monthly_lock_switch")
                        )
                    }

                    val budgetBytes = (monthlyMbParsed ?: 1024).toLong() * 1024L * 1024L
                    val usedPct = if (budgetBytes > 0L) {
                        (quotaState.monthlyUsedBytes.toFloat() / budgetBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Used this month: ${StudyDocumentGeometry.formatBytesHuman(quotaState.monthlyUsedBytes)} / ${StudyDocumentGeometry.formatBytesHuman(budgetBytes)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tealDark
                        )
                        LinearProgressIndicator(
                            progress = { usedPct },
                            color = if (usedPct >= 0.95f) colors.red else colors.teal,
                            trackColor = colors.borderLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                        OutlinedButton(
                            onClick = onResetMonthlyQuota,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_reset_monthly_quota_btn")
                        ) {
                            Text("Reset Monthly Used Counter", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = colors.borderLight)

                Text(
                    text = "Default Reader Preferences",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )

                Text(
                    text = "Default Reading Mode",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReadingMode.entries.forEach { mode ->
                        val active = selectedReadingMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { selectedReadingMode = mode },
                            label = { Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_default_mode_${mode.wireName}")
                        )
                    }
                }

                Text(
                    text = "Default Reading Appearance",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReadingAppearance.entries.forEach { appearance ->
                        val active = selectedAppearance == appearance
                        FilterChip(
                            selected = active,
                            onClick = { selectedAppearance = appearance },
                            label = { Text(appearance.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_default_appearance_${appearance.wireName}")
                        )
                    }
                }

                HorizontalDivider(color = colors.borderLight)

                Text(
                    text = "Tabs, Visibility & Workspace Toolbars",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )

                Text(
                    text = "Document Tab Strip Layout",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TabLayoutMode.entries.forEach { mode ->
                        val active = selectedTabLayoutMode == mode
                        Surface(
                            onClick = { selectedTabLayoutMode = mode },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (active) colors.tealLight else colors.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) colors.teal else colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pdf_tab_layout_${mode.wireName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = active,
                                    onClick = { selectedTabLayoutMode = mode },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.tealDark)
                                )
                                Text(
                                    text = mode.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Restore previous open tabs on launch",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Reopen last active tabs, zoom, and reading positions.",
                            fontSize = 10.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    Switch(
                        checked = selectedRestoreOnStartup,
                        onCheckedChange = { selectedRestoreOnStartup = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                        modifier = Modifier.testTag("pdf_restore_startup_switch")
                    )
                }

                Text(
                    text = "Workspace Chrome Visibility",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkspaceVisibility.entries.forEach { vis ->
                        val active = selectedVisibility == vis
                        FilterChip(
                            selected = active,
                            onClick = { selectedVisibility = vis },
                            label = { Text(vis.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_visibility_chip_${vis.wireName}")
                        )
                    }
                }

                Text(
                    text = "Immersive Auto-Hide Delay",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2000L to "2.0s", 3500L to "3.5s", 5000L to "5.0s", 8000L to "8.0s").forEach { (ms, label) ->
                        val active = draftQuickConfig.autoHideImmersiveMs == ms
                        FilterChip(
                            selected = active,
                            onClick = { draftQuickConfig = draftQuickConfig.copy(autoHideImmersiveMs = ms) },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Bottom Quick-Action Bar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Hiding removes all reserved bottom bar space.",
                            fontSize = 10.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    Switch(
                        checked = draftQuickConfig.visible,
                        onCheckedChange = { draftQuickConfig = draftQuickConfig.copy(visible = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                        modifier = Modifier.testTag("pdf_show_bottom_quick_bar_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Compact Icon-Only Bar on Phones",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = draftQuickConfig.compactOnPhone,
                        onCheckedChange = { draftQuickConfig = draftQuickConfig.copy(compactOnPhone = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                        modifier = Modifier.testTag("pdf_compact_quick_bar_switch")
                    )
                }

                // [DEPRECATED 2026-12-11] Legacy Float Left/Right dock chips retired in Chunk 4C; replaced with Vertical/Horizontal capsule orientation + Reset Position.
                Text(
                    text = "Floating Annotation Capsule Orientation",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.model.FloatingToolbarOrientation.entries.forEach { orient ->
                        val selected = draftQuickConfig.floatingToolbarOrientation == orient
                        FilterChip(
                            selected = selected,
                            onClick = {
                                draftQuickConfig = draftQuickConfig.copy(
                                    floatingToolbarOrientation = orient,
                                    portraitLayout = draftQuickConfig.portraitLayout?.copy(orientation = orient),
                                    landscapeLayout = draftQuickConfig.landscapeLayout?.copy(orientation = orient)
                                )
                            },
                            label = { Text(orient.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_settings_capsule_orient_${orient.wireName.lowercase()}")
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        draftQuickConfig = draftQuickConfig.copy(
                            floatingToolbarXNorm = 0.94f,
                            floatingToolbarYNorm = 0.45f,
                            floatingToolbarOrientation = com.example.model.FloatingToolbarOrientation.VERTICAL,
                            portraitLayout = null,
                            landscapeLayout = null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_settings_capsule_reset_btn")
                ) {
                    Text("Reset Floating Capsule Position", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "Customise & Reorder Quick Actions",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )

                val orderedAllActions = remember(draftQuickConfig.actions) {
                    draftQuickConfig.actions + QuickActionId.entries.filter { it !in draftQuickConfig.actions }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    orderedAllActions.forEach { action ->
                        val enabled = action in draftQuickConfig.actions
                        val enabledIdx = draftQuickConfig.actions.indexOf(action)
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (enabled) colors.surfaceVariant else colors.surface,
                            border = BorderStroke(0.8.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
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
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                                    modifier = Modifier.testTag("pdf_qa_toggle_${action.wireName.lowercase()}")
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                Text(
                                    text = action.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
                                    color = if (enabled) colors.inkBold else colors.inkMuted,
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
                                        modifier = Modifier.testTag("pdf_qa_up_${action.wireName.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Move ${action.label} up"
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
                                        modifier = Modifier.testTag("pdf_qa_down_${action.wireName.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Move ${action.label} down"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        draftQuickConfig = BottomQuickActionConfig()
                        selectedTabLayoutMode = TabLayoutMode.ADAPTIVE
                        selectedVisibility = WorkspaceVisibility.STANDARD
                        onResetToolbars()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_reset_toolbars_btn")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Reset Toolbars to Default", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeCustomMb = (customMbParsed ?: 250).coerceIn(10, 2048)
                    val safeMonthlyMb = (monthlyMbParsed ?: 1024).coerceIn(50, 10240)
                    onSaveQuotaSettings(
                        selectedPreset,
                        safeCustomMb,
                        monthlyEnabled,
                        safeMonthlyMb,
                        monthlyLockEnabled
                    )
                    onSetDefaultAppearance(selectedAppearance)
                    onSetDefaultReadingMode(selectedReadingMode)
                    onSetTabLayoutMode(selectedTabLayoutMode)
                    onSetRestoreWorkspaceOnStartup(selectedRestoreOnStartup)
                    onSetWorkspaceVisibility(selectedVisibility)
                    onSaveQuickActionConfig(draftQuickConfig)
                    onDismiss()
                },
                enabled = isCustomMbValid && isMonthlyMbValid,
                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_save_settings_btn")
            ) {
                Text("Save Settings", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colors.inkMuted)
            }
        }
    )
}
