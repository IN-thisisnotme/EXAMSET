package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.model.QuestionPaper
import com.example.ui.theme.ExamTheme

@Composable
internal fun InputSheetSetDetailsCard(
    customTitle: String,
    onCustomTitleChange: (String) -> Unit,
    customSubject: String,
    onCustomSubjectChange: (String) -> Unit,
    customTopic: String,
    onCustomTopicChange: (String) -> Unit,
    customSetNumber: String,
    onCustomSetNumberChange: (String) -> Unit,
    selectedCategory: PaperCategory,
    onSelectedCategoryChange: (PaperCategory) -> Unit,
    customDurationMinutesStr: String,
    onDurationChange: (String) -> Unit,
    customPositiveMarksStr: String,
    onPositiveMarksChange: (String) -> Unit,
    customNegativeMarksStr: String,
    onNegativeMarksChange: (String) -> Unit,
    customUnattendedMarksStr: String,
    onUnattendedMarksChange: (String) -> Unit,
    showCategorizationSection: Boolean,
    onToggleCategorizationSection: () -> Unit,
    isSubjectDropdownOpen: Boolean,
    onSubjectDropdownOpenChange: (Boolean) -> Unit,
    folders: List<FolderItem>,
    savedPapers: List<PaperEntity>,
    resolvedTargetFolderId: String?,
    resolvedFolderDisplayPath: String?,
    existingPapersInDestination: List<PaperEntity>,
    recommendedSetNumber: String,
    hasManuallyEditedSetNumber: Boolean,
    onResetAutoSetNumber: () -> Unit,
    isSetDuplicate: Boolean,
    summarySubject: String,
    summarySet: String,
    summaryDuration: String,
    summaryPos: String,
    summaryNeg: String,
    fieldColors: TextFieldColors
) {
    val colors = ExamTheme.colors

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(0.9.dp, if (isSetDuplicate) colors.red else colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleCategorizationSection() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSetDuplicate) Icons.Default.Warning else Icons.Default.Tag,
                        contentDescription = null,
                        tint = if (isSetDuplicate) colors.red else colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Set Details & Marking",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isSetDuplicate) {
                                "Duplicate: $summarySubject • Set $summarySet (Tap to change)"
                            } else {
                                "$summarySubject • Set $summarySet • ${summaryDuration}m (+$summaryPos / -$summaryNeg)"
                            },
                            fontSize = 11.sp,
                            color = if (isSetDuplicate) colors.red else colors.muted,
                            fontWeight = if (isSetDuplicate) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (showCategorizationSection) "Hide" else "Edit",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tealDark
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (showCategorizationSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showCategorizationSection) "Collapse setup" else "Expand setup",
                        tint = colors.muted
                    )
                }
            }

            AnimatedVisibility(visible = showCategorizationSection) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    // Title field full width
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = onCustomTitleChange,
                        label = { Text("Title", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("import_title_field"),
                        shape = RoundedCornerShape(6.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Subject / Folder Path full width (strictly user-folder Parent > Child > Sub-Child suggestions)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customSubject,
                            onValueChange = onCustomSubjectChange,
                            label = { Text("Subject / Folder Path", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            placeholder = { SingleLineEllipsizedPlaceholder("e.g. Parent > Child > Sub-Child", fontSizeSp = 11.5f, color = colors.muted) },
                            singleLine = true,
                            colors = fieldColors,
                            trailingIcon = {
                                if (folders.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSubjectDropdownOpenChange(!isSubjectDropdownOpen) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("import_subject_dropdown_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Browse User Folders",
                                            tint = colors.muted
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("import_subject_field"),
                            shape = RoundedCornerShape(6.dp)
                        )

                        UserFolderDropdownMenu(
                            expanded = isSubjectDropdownOpen && folders.isNotEmpty(),
                            query = customSubject,
                            folders = folders,
                            onDismissRequest = { onSubjectDropdownOpenChange(false) },
                            onSelectEntry = { entry ->
                                onCustomSubjectChange(entry.fullPath)
                                if (!hasManuallyEditedSetNumber) {
                                    val nextFolderId = resolveFolderBySubjectPath(entry.fullPath, folders)?.id
                                    onCustomSetNumberChange(
                                        computeNextSetForSubject(
                                            subject = entry.fullPath,
                                            papers = savedPapers,
                                            targetFolderId = nextFolderId,
                                            folders = folders
                                        )
                                    )
                                }
                                onSubjectDropdownOpenChange(false)
                            }
                        )
                    }

                    // [DEPRECATED 2026-11-25] Reason: Auto-appearing chip bar below Subject felt like an unsolicited popup; replaced by on-demand UserFolderDropdownMenu on drop-down icon click. Restore if: Inline suggestion chips while typing are explicitly requested again.
                    /*
                    if (customSubject.isNotBlank() && folderSuggestions.isNotEmpty()) {
                        LazyRow(...) { ... }
                    }
                    */

                    Spacer(modifier = Modifier.height(8.dp))

                    // Topic & Set No in one row (stacked cleanly on mini windows or high text scale)
                    if (ExamTheme.adaptive.shouldStackPairedControls) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customTopic,
                                onValueChange = onCustomTopicChange,
                                label = { Text("Topic", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("import_topic_field"),
                                shape = RoundedCornerShape(6.dp)
                            )

                            OutlinedTextField(
                                value = customSetNumber,
                                onValueChange = onCustomSetNumberChange,
                                label = { Text("Set", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("import_set_number_field"),
                                shape = RoundedCornerShape(6.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customTopic,
                                onValueChange = onCustomTopicChange,
                                label = { Text("Topic", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(2.5f)
                                    .heightIn(min = 56.dp)
                                    .testTag("import_topic_field"),
                                shape = RoundedCornerShape(6.dp)
                            )

                            OutlinedTextField(
                                value = customSetNumber,
                                onValueChange = onCustomSetNumberChange,
                                label = { Text("Set", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("import_set_number_field"),
                                shape = RoundedCornerShape(6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Test Section Category",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            PaperCategory.AUTO,
                            PaperCategory.MOCK_TEST,
                            PaperCategory.PYQ,
                            PaperCategory.SECTIONAL
                        ).forEach { cat ->
                            val isSelected = selectedCategory == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectedCategoryChange(cat) },
                                label = { Text(cat.label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.tealLight,
                                    selectedLabelColor = colors.tealDark
                                ),
                                modifier = Modifier.testTag("import_category_${cat.code.lowercase()}")
                            )
                        }
                    }

                    if (customSubject.isNotBlank() || resolvedTargetFolderId != null || existingPapersInDestination.isNotEmpty() || isSetDuplicate || hasManuallyEditedSetNumber) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val isExistingFolder = resolvedTargetFolderId != null || existingPapersInDestination.isNotEmpty()
                        val existingCount = existingPapersInDestination.size
                        val destLabel = resolvedFolderDisplayPath ?: customSubject.trim().ifBlank { "Root / General" }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSetDuplicate) colors.red.copy(alpha = 0.1f) else colors.surfaceVariant,
                            border = BorderStroke(0.6.dp, if (isSetDuplicate) colors.red else colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSetDuplicate) Icons.Default.Warning else Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = if (isSetDuplicate) colors.red else colors.teal,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSetDuplicate) {
                                            "Set $summarySet already exists in $destLabel. Use Set $recommendedSetNumber or change set number."
                                        } else if (isExistingFolder) {
                                            "Saving to: $destLabel ($existingCount sets) • Set: $summarySet"
                                        } else {
                                            "New Folder: $destLabel • Starting Set: $summarySet"
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSetDuplicate) colors.red else colors.inkBold
                                    )
                                }
                                if (hasManuallyEditedSetNumber || isSetDuplicate) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = colors.teal.copy(alpha = 0.14f),
                                        border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .clickable { onResetAutoSetNumber() }
                                            .testTag("auto_set_reset_button")
                                    ) {
                                        Text(
                                            text = "Auto ($recommendedSetNumber)",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val placeholder = "\u0000LITERAL_SLASH\u0000"
                        val normalizedSubject = customSubject.replace("//", placeholder)
                        val hasStructuralHierarchy = normalizedSubject.contains("/") || normalizedSubject.contains(">")

                        if (hasStructuralHierarchy) {
                            val pathSegments = normalizedSubject.split("/", ">")
                                .map { it.replace(placeholder, "/").trim() }
                                .filter { it.isNotBlank() }
                            if (pathSegments.size > 1) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.teal.copy(alpha = 0.08f),
                                    border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SubdirectoryArrowRight,
                                            contentDescription = null,
                                            tint = colors.teal,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Auto-Hierarchy: ",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark
                                        )
                                        Text(
                                            text = pathSegments.joinToString(" > "),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else if (customSubject.contains("//")) {
                            val literalName = customSubject.replace("//", "/").trim()
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.teal.copy(alpha = 0.08f),
                                border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Literal Folder: ",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark
                                    )
                                    Text(
                                        text = literalName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Examination Parameters (Duration & Marks)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.6.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Exam Parameters (Duration & Marks)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                            }

                            if (ExamTheme.adaptive.shouldStackPairedControls) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customDurationMinutesStr,
                                        onValueChange = { input ->
                                            onDurationChange(input.filter { it.isDigit() }.take(4))
                                        },
                                        label = { Text("Duration (m)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("60", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    OutlinedTextField(
                                        value = customPositiveMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onPositiveMarksChange(input)
                                            }
                                        },
                                        label = { Text("Correct (+)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("4.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    OutlinedTextField(
                                        value = customNegativeMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onNegativeMarksChange(input)
                                            }
                                        },
                                        label = { Text("Penalty (-)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("1.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    OutlinedTextField(
                                        value = customUnattendedMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onUnattendedMarksChange(input)
                                            }
                                        },
                                        label = { Text("Unattended (-)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("0.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customDurationMinutesStr,
                                        onValueChange = { input ->
                                            onDurationChange(input.filter { it.isDigit() }.take(4))
                                        },
                                        label = { Text("Duration (m)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("60", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    OutlinedTextField(
                                        value = customPositiveMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onPositiveMarksChange(input)
                                            }
                                        },
                                        label = { Text("Correct (+)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("4.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customNegativeMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onNegativeMarksChange(input)
                                            }
                                        },
                                        label = { Text("Penalty (-)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("1.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    OutlinedTextField(
                                        value = customUnattendedMarksStr,
                                        onValueChange = { input ->
                                            if (input.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                                                onUnattendedMarksChange(input)
                                            }
                                        },
                                        label = { Text("Unattended (-)", fontSize = 11.sp) },
                                        placeholder = { SingleLineEllipsizedPlaceholder("0.0", fontSizeSp = 11f, color = colors.muted) },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                }
                            }

                            // Universal & Regional Scoring Scheme Presets
                            var scoringPresetCategory by remember { mutableStateOf("Universal") }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Marking Presets:", fontSize = 9.5.sp, color = colors.muted, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Universal", "Standard Schemes").forEach { cat ->
                                        val isCatSelected = scoringPresetCategory == cat
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCatSelected) colors.teal.copy(alpha = 0.2f) else colors.surface,
                                            border = BorderStroke(0.6.dp, if (isCatSelected) colors.teal else colors.border),
                                            modifier = Modifier.clickable { scoringPresetCategory = cat }
                                        ) {
                                            Text(
                                                text = cat,
                                                fontSize = 9.sp,
                                                fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isCatSelected) colors.tealDark else colors.ink,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Presets List
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // [DEPRECATED 2026-11-25] Reason: Replaced branded exam preset labels ("NEET/JEE", "SSC/RRB", "UPSC GS", "Banking", "GATE") with neutral fraction-based Standard Schemes labels. Restore if: Branded exam preset names are explicitly requested.
                                /*
                                listOf(
                                    Triple("NEET/JEE (+4, -1)", 4.0, 1.0),
                                    Triple("SSC/RRB (+2, -0.5)", 2.0, 0.5),
                                    Triple("UPSC GS (+2, -0.67)", 2.0, 0.67),
                                    Triple("Banking (+1, -0.25)", 1.0, 0.25),
                                    Triple("GATE (+1, -0.33)", 1.0, 0.33)
                                )
                                */
                                val activePresets = if (scoringPresetCategory == "Universal") {
                                    listOf(
                                        Triple("1 Pt (No Neg)", 1.0, 0.0),
                                        Triple("1 Pt (1/4 Neg)", 1.0, 0.25),
                                        Triple("1 Pt (1/3 Neg)", 1.0, 0.33),
                                        Triple("2 Pts (No Neg)", 2.0, 0.0),
                                        Triple("2 Pts (1/4 Neg)", 2.0, 0.50),
                                        Triple("4 Pts (1/4 Neg)", 4.0, 1.00)
                                    )
                                } else {
                                    listOf(
                                        Triple("4 Pts (1/4 Neg · -1.0)", 4.0, 1.0),
                                        Triple("2 Pts (1/3 Neg · -0.67)", 2.0, 0.67),
                                        Triple("2 Pts (1/4 Neg · -0.50)", 2.0, 0.5),
                                        Triple("1 Pt (1/3 Neg · -0.33)", 1.0, 0.33),
                                        Triple("1 Pt (1/4 Neg · -0.25)", 1.0, 0.25),
                                        Triple("5 Pts (No Neg)", 5.0, 0.0),
                                        Triple("10 Pts (No Neg)", 10.0, 0.0)
                                    )
                                }
                                items(activePresets) { (label, pos, neg) ->
                                    val isSelected = customPositiveMarksStr == pos.toString() && customNegativeMarksStr == neg.toString()
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) colors.tealLight else colors.surface,
                                        border = BorderStroke(0.7.dp, if (isSelected) colors.teal else colors.border),
                                        modifier = Modifier.clickable {
                                            onPositiveMarksChange(pos.toString())
                                            onNegativeMarksChange(neg.toString())
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.tealDark else colors.ink,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Quick duration chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Duration:", fontSize = 9.5.sp, color = colors.muted, fontWeight = FontWeight.Bold)
                                listOf(30, 45, 60, 90, 120, 180).forEach { mins ->
                                    val isSelected = customDurationMinutesStr == mins.toString()
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) colors.teal else colors.surface,
                                        border = BorderStroke(0.7.dp, if (isSelected) colors.teal else colors.border),
                                        modifier = Modifier.clickable { onDurationChange(mins.toString()) }
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else colors.ink,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
}

@Composable
internal fun InputSheetParserPreviewCard(
    isParsingPreview: Boolean,
    parsedPreview: QuestionPaper?
) {
    val colors = ExamTheme.colors

    if (isParsingPreview) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = colors.teal
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Analyzing question paper format...",
                    fontSize = 11.5.sp,
                    color = colors.muted
                )
            }
        }
    } else {
        parsedPreview?.let { preview ->
            var isPreviewExpanded by remember { mutableStateOf(false) }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.tealLight,
                border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isPreviewExpanded = !isPreviewExpanded }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Question Count Pill
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.navyBanner.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, colors.navyBanner.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = colors.navyBanner
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Detected: ${preview.questions.size} Questions",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Quick Answers Pill
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.tealLight,
                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = colors.tealDark
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${preview.quickAnswersCount} Answers",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Explanations Pill
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.greenLight,
                            border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = colors.green
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${preview.explanationsCount} Explanations",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.green,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Toggle Preview Pill
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surface,
                            border = BorderStroke(0.8.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPreviewExpanded) "Hide Details" else "Preview",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.tealDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = if (isPreviewExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle Preview",
                                    tint = colors.tealDark,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (isPreviewExpanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            preview.questions.forEach { q ->
                                QuestionCard(
                                    question = q,
                                    isCardBoxed = true,
                                    showAnswerIndicator = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
