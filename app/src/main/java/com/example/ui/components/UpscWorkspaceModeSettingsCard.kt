package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExamMode
import com.example.model.UpscPaperTarget
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

@Composable
internal fun UpscWorkspaceModeSettingsCard(
    draftExamMode: ExamMode,
    draftTargetYear: Int,
    draftPreferredPaper: UpscPaperTarget,
    onSelectExamMode: (ExamMode) -> Unit,
    onSelectTargetYear: (Int) -> Unit,
    onSelectPreferredPaper: (UpscPaperTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "WORKSPACE MODE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = colors.inkMuted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExamMode.entries.forEach { mode ->
                val isSelected = draftExamMode == mode
                val subtitle = if (mode == ExamMode.UPSC_CSE) {
                    "Prelims Studio & Custom Drills"
                } else {
                    "Folders, OMR & General Sets"
                }
                Surface(
                    onClick = { onSelectExamMode(mode) },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (isSelected) colors.teal else colors.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isSelected) 1.2.dp else 0.8.dp,
                        color = if (isSelected) colors.teal else colors.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .semantics(mergeDescendants = true) {
                            selected = isSelected
                            role = Role.Tab
                        }
                        .testTag("settings_exam_mode_${mode.code.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) contrastOn(colors.teal) else colors.inkBold,
                            maxLines = 1
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            color = if (isSelected) contrastOn(colors.teal).copy(alpha = 0.88f) else colors.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (draftExamMode == ExamMode.UPSC_CSE) {
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Prelims Target Year",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (2025..2030).forEach { yr ->
                            val isSelected = draftTargetYear == yr
                            Surface(
                                onClick = { onSelectTargetYear(yr) },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = if (isSelected) colors.teal else colors.surface,
                                border = BorderStroke(0.8.dp, if (isSelected) colors.teal else colors.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_upsc_year_$yr")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$yr",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) contrastOn(colors.teal) else colors.inkBold
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Default Marking Profile",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UpscPaperTarget.entries.forEach { target ->
                            val isSelected = draftPreferredPaper == target
                            val marksNote = if (target == UpscPaperTarget.CSAT_PAPER_II) {
                                "+2.5 / -5/6"
                            } else {
                                "+2 / -2/3"
                            }
                            Surface(
                                onClick = { onSelectPreferredPaper(target) },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (isSelected) colors.tealLight else colors.surface,
                                border = BorderStroke(1.dp, if (isSelected) colors.teal else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_upsc_paper_${target.code.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = target.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.tealDark else colors.inkBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = marksNote,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) colors.teal else colors.inkMuted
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
