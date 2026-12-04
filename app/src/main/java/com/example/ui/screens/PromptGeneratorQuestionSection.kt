package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FolderItem
import com.example.model.QuestionPromptConfig
import com.example.ui.components.AdaptivePromptHeader
import com.example.ui.components.SingleLineEllipsizedPlaceholder
import com.example.ui.components.UserFolderDropdownMenu
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamDesignTokens
import com.example.ui.theme.MonospaceFontFamily

internal fun LazyListScope.questionPromptBuilderItems(
    qState: QuestionPromptState,
    qConfig: QuestionPromptConfig,
    countInt: Int,
    effectiveExplanationLanguage: String,
    generatedPrompt: String,
    copied: Boolean,
    onCopyPrompt: () -> Unit,
    onNavigateToCreator: () -> Unit,
    showAdvancedSettings: Boolean,
    onExpandAdvancedSettings: () -> Unit,
    folders: List<FolderItem>,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    fieldColors: TextFieldColors,
    context: Context,
    haptic: HapticFeedback
) {
    // Card 1: Examination Parameters (Exam & Subject Details)
    item(key = "exam_params") {
        QuestionExamParametersCard(
            qState = qState,
            folders = folders,
            colors = colors,
            tokens = tokens,
            fieldColors = fieldColors
        )
    }

    if (!showAdvancedSettings) {
        item(key = "question_collapsed_settings_summary") {
            QuestionCollapsedSettingsCard(
                qConfig = qConfig,
                onExpand = onExpandAdvancedSettings,
                colors = colors,
                tokens = tokens
            )
        }
    }

    if (showAdvancedSettings) {
        // Card 2: Question Volume, Difficulty, Format & Option Count
        item(key = "question_volume_format") {
            QuestionVolumeAndFormatCard(
                qState = qState,
                countInt = countInt,
                colors = colors,
                tokens = tokens,
                haptic = haptic
            )
        }

        // Card 3: Language Configuration
        item(key = "language_config") {
            QuestionLanguageConfigCard(
                qState = qState,
                effectiveExplanationLanguage = effectiveExplanationLanguage,
                colors = colors,
                tokens = tokens,
                fieldColors = fieldColors,
                haptic = haptic
            )
        }

        // Card 4: Output Format, Explanation Rules, Phasing & Guard
        item(key = "output_format_reasoning") {
            QuestionOutputFormatReasoningCard(
                qState = qState,
                countInt = countInt,
                colors = colors,
                tokens = tokens,
                context = context,
                haptic = haptic
            )
        }
    }

    // Card 5: Live Generated Prompt Card
    item(key = "constructed_prompt") {
        QuestionConstructedPromptCard(
            generatedPrompt = generatedPrompt,
            enableQuantityCorrectionRule = qState.enableQuantityCorrectionRule,
            copied = copied,
            onCopyPrompt = onCopyPrompt,
            onNavigateToCreator = onNavigateToCreator,
            colors = colors,
            tokens = tokens
        )
    }
}

@Composable
internal fun QuestionExamParametersCard(
    qState: QuestionPromptState,
    folders: List<FolderItem>,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    fieldColors: TextFieldColors
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Text(
                text = "EXAMINATION PARAMETERS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                letterSpacing = 0.5.sp
            )

            // [DEPRECATED 2026-11-25] Reason: Replaced static examPresets & quickSubjects strips with on-demand user folder hierarchy dropdowns (Parent > Child > Sub-Child > L4+). Restore if: Static preset strips are explicitly requested again.
            var isExamDropdownOpen by remember { mutableStateOf(false) }
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = qState.examType,
                    onValueChange = { qState.examType = it },
                    label = { Text("Exam Name / Target Agency", fontSize = 12.sp) },
                    placeholder = { SingleLineEllipsizedPlaceholder("e.g. University Exam, Engineering, Certification") },
                    singleLine = true,
                    trailingIcon = if (folders.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { isExamDropdownOpen = !isExamDropdownOpen },
                                modifier = Modifier
                                    .size(tokens.minTouchTarget)
                                    .testTag("prompt_exam_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select folder for exam",
                                    tint = colors.muted
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("prompt_exam_input")
                )

                UserFolderDropdownMenu(
                    expanded = isExamDropdownOpen && folders.isNotEmpty(),
                    query = qState.examType,
                    folders = folders,
                    onDismissRequest = { isExamDropdownOpen = false },
                    onSelectEntry = { entry ->
                        val segs = entry.fullPath.split(">").map { it.trim() }.filter { it.isNotEmpty() }
                        qState.examType = segs.firstOrNull() ?: entry.fullPath
                        if (segs.size >= 2) {
                            qState.subject = segs.drop(1).joinToString(" > ")
                        }
                        isExamDropdownOpen = false
                    }
                )
            }

            var isSubjectDropdownOpen by remember { mutableStateOf(false) }
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = qState.subject,
                    onValueChange = { qState.subject = it },
                    label = { Text("Subject / Folder Path", fontSize = 12.sp) },
                    placeholder = { SingleLineEllipsizedPlaceholder("e.g. General Science, Mechanics, World History") },
                    singleLine = true,
                    trailingIcon = if (folders.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { isSubjectDropdownOpen = !isSubjectDropdownOpen },
                                modifier = Modifier
                                    .size(tokens.minTouchTarget)
                                    .testTag("prompt_subject_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select folder for subject",
                                    tint = colors.muted
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("prompt_subject_input")
                )

                UserFolderDropdownMenu(
                    expanded = isSubjectDropdownOpen && folders.isNotEmpty(),
                    query = qState.subject,
                    folders = folders,
                    onDismissRequest = { isSubjectDropdownOpen = false },
                    onSelectEntry = { entry ->
                        qState.subject = entry.fullPath
                        isSubjectDropdownOpen = false
                    }
                )
            }

            OutlinedTextField(
                value = qState.moduleCode,
                onValueChange = { qState.moduleCode = it },
                label = { Text("Module / Paper Code (Optional)", fontSize = 12.sp) },
                placeholder = { SingleLineEllipsizedPlaceholder("e.g. Paper I, Course-101, Unit 3") },
                singleLine = true,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("prompt_module_input")
            )

            OutlinedTextField(
                value = qState.topic,
                onValueChange = { qState.topic = it },
                label = { Text("Focus Topic (Optional)", fontSize = 12.sp) },
                placeholder = { SingleLineEllipsizedPlaceholder("e.g. Thermodynamics, Ecology & Climate Change") },
                singleLine = true,
                trailingIcon = if (qState.topic.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { qState.topic = "" },
                            modifier = Modifier
                                .size(tokens.minTouchTarget)
                                .testTag("prompt_clear_topic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear topic",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prompt_topic_input")
            )
        }
    }
}

@Composable
internal fun QuestionCollapsedSettingsCard(
    qConfig: QuestionPromptConfig,
    onExpand: () -> Unit,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens
) {
    val summaryChips = qConfig.specChips()
    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(tokens.cardRadius),
        color = tokens.cardContainerColor(colors),
        border = tokens.cardBorderStroke(colors),
        shadowElevation = tokens.cardShadowElevation(colors),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.minTouchTarget)
            .testTag("question_expand_settings_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = colors.teal,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Volume, Language & Output Format",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (listOf(qConfig.formatBadge()) + summaryChips.take(3)).joinToString(" · "),
                    fontSize = 11.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Customize",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.teal
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "Expand question settings",
                    tint = colors.teal,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun QuestionConstructedPromptCard(
    generatedPrompt: String,
    enableQuantityCorrectionRule: Boolean,
    copied: Boolean,
    onCopyPrompt: () -> Unit,
    onNavigateToCreator: () -> Unit,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
        border = tokens.cardBorderStroke(colors),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
    ) {
        Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
            AdaptivePromptHeader(
                kickerTitle = "CONSTRUCTED AI PROMPT",
                badgeText = if (enableQuantityCorrectionRule) "Guard Active" else "Full Stream (Default)",
                badgeContainerColor = colors.greenLight,
                badgeContentColor = colors.green
            )

            Spacer(modifier = Modifier.height(tokens.spacingSm))

            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(0.6.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = generatedPrompt,
                    fontSize = 11.5.sp,
                    fontFamily = MonospaceFontFamily,
                    color = colors.inkBold,
                    lineHeight = if (tokens.distractionFreeReading) 19.sp else 17.sp,
                    modifier = Modifier.padding(tokens.spacingSm)
                )
            }

            Spacer(modifier = Modifier.height(tokens.spacingSm))

            val stackFooterActions = LocalDensity.current.fontScale >= 1.35f
            if (stackFooterActions) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                ) {
                    Button(
                        onClick = onCopyPrompt,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("prompt_footer_copy_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (copied) colors.green else colors.navyBanner,
                            contentColor = colors.navyBannerText
                        )
                    ) {
                        Icon(
                            if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "Prompt Copied!" else "Copy AI Prompt",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToCreator,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("prompt_paste_response_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.teal,
                            containerColor = colors.surface
                        ),
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.teal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Paste Response",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCopyPrompt,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("prompt_footer_copy_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (copied) colors.green else colors.navyBanner,
                            contentColor = colors.navyBannerText
                        )
                    ) {
                        Icon(
                            if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "Prompt Copied!" else "Copy AI Prompt",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToCreator,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("prompt_paste_response_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.teal,
                            containerColor = colors.surface
                        ),
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.teal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Paste Response",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
