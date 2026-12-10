package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ExamConfig
import com.example.model.OmrBubblingMode
import com.example.model.PrintMode
import com.example.model.QuestionPaper
import com.example.ui.theme.ExamTheme
import com.example.util.ExamExportFormat
import com.example.util.PrintDocumentHelper
import com.example.util.SavedExamExportResult

@Composable
fun PrintConfigDialog(
    paper: QuestionPaper,
    initialConfig: ExamConfig,
    onDismiss: () -> Unit,
    onPrintTriggered: (ExamConfig) -> Unit
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var config by remember { mutableStateOf(initialConfig) }
    var isSavingPdf by remember { mutableStateOf(false) }
    var savedResult by remember { mutableStateOf<SavedExamExportResult?>(null) }

    val pdfDestination = remember(paper, config) {
        PrintDocumentHelper.resolveExportDestination(paper, config, ExamExportFormat.PDF)
    }

    val savePdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            isSavingPdf = true
            onPrintTriggered(config)
            PrintDocumentHelper.writePdfToUri(
                context = context,
                paper = paper,
                config = config,
                targetUri = uri,
                onSuccess = { res ->
                    isSavingPdf = false
                    savedResult = res
                },
                onError = { errorMsg ->
                    isSavingPdf = false
                    android.widget.Toast.makeText(
                        context,
                        errorMsg,
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(tokens.dialogRadius),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = ExamTheme.adaptive.dialogMaxWidthDp)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(tokens.spacingMd)
                    .verticalScroll(rememberScrollState())
            ) {
                // Dialog Title Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Print Examination Paper",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.muted)
                    }
                }

                Text(
                    text = "Configure student question set for printing on A4 paper",
                    fontSize = 12.sp,
                    color = colors.muted
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Selector Chips (Student Paper vs Master Booklet)
                Text(
                    text = "Select Document Type",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeSelectorPill(
                        title = "Student Paper",
                        subtitle = "Exam ready (No ans)",
                        isSelected = config.printMode == PrintMode.STUDENT_PAPER,
                        onClick = { config = config.copy(printMode = PrintMode.STUDENT_PAPER) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectorPill(
                        title = "OMR Only",
                        subtitle = "A4 Answer Sheet",
                        isSelected = config.printMode == PrintMode.OMR_ONLY,
                        onClick = { config = config.copy(printMode = PrintMode.OMR_ONLY) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectorPill(
                        title = "Master Booklet",
                        subtitle = "Full PDF + Sol",
                        isSelected = config.printMode == PrintMode.MASTER_BOOKLET,
                        onClick = { config = config.copy(printMode = PrintMode.MASTER_BOOKLET) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val tfColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.teal,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.inkBold,
                    unfocusedTextColor = colors.ink
                )

                // Institution / Organization Name
                OutlinedTextField(
                    value = config.institutionName,
                    onValueChange = { config = config.copy(institutionName = it) },
                    label = { Text("Institution / Exam Board") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("institution_input"),
                    shape = RoundedCornerShape(tokens.controlRadius)
                )

                Spacer(modifier = Modifier.height(tokens.spacingSm))

                // Exam Title
                OutlinedTextField(
                    value = config.examTitle,
                    onValueChange = { config = config.copy(examTitle = it) },
                    label = { Text("Examination Title") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_title_input"),
                    shape = RoundedCornerShape(tokens.controlRadius)
                )

                Spacer(modifier = Modifier.height(tokens.spacingSm))

                // Series & Time Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                ) {
                    OutlinedTextField(
                        value = config.seriesCode,
                        onValueChange = { config = config.copy(seriesCode = it) },
                        label = { Text("Set / Code") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.controlRadius)
                    )
                    OutlinedTextField(
                        value = config.timeAllowed,
                        onValueChange = { config = config.copy(timeAllowed = it) },
                        label = { Text("Time Allowed") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.controlRadius)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spacingSm))

                // Max Marks & Negative Marking Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                ) {
                    OutlinedTextField(
                        value = config.maxMarks,
                        onValueChange = { config = config.copy(maxMarks = it) },
                        label = { Text("Max Marks") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.controlRadius)
                    )
                    OutlinedTextField(
                        value = config.negativeMarking,
                        onValueChange = { config = config.copy(negativeMarking = it) },
                        label = { Text("Negative Mark") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.controlRadius)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Layout and Print Options
                if (config.printMode == PrintMode.STUDENT_PAPER || config.printMode == PrintMode.MASTER_BOOKLET) {
                    Text(
                        text = if (config.printMode == PrintMode.STUDENT_PAPER) "Examination Paper Options" else "Master Booklet Print Options",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (config.printMode == PrintMode.STUDENT_PAPER) {
                        ConfigSwitchRow(
                            title = "Candidate Details Box",
                            subtitle = "Includes Name & Signature fields (no roll number)",
                            checked = config.includeCandidateDetails,
                            onCheckedChange = { config = config.copy(includeCandidateDetails = it) }
                        )

                        ConfigSwitchRow(
                            title = "General Instructions",
                            subtitle = "Standard examination rules at top",
                            checked = config.includeInstructions,
                            onCheckedChange = { config = config.copy(includeInstructions = it) }
                        )

                        ConfigSwitchRow(
                            title = "Printable OMR Answer Sheet",
                            subtitle = "Standard magenta OMR response sheet with continuous 50-row columns",
                            checked = config.includeOmrSheet,
                            onCheckedChange = { config = config.copy(includeOmrSheet = it) }
                        )
                    }

                    ConfigSwitchRow(
                        title = "2-Column Examination Layout",
                        subtitle = "Paper-saving 2-column continuous format for questions",
                        checked = config.twoColumns,
                        onCheckedChange = { config = config.copy(twoColumns = it) }
                    )
                }

                // OMR Sheet Options
                val showOmrOptions = config.printMode == PrintMode.OMR_ONLY ||
                        (config.printMode == PrintMode.STUDENT_PAPER && config.includeOmrSheet)
                if (showOmrOptions) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "OMR Sheet Options",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    ConfigSwitchRow(
                        title = "Autofill Roll Number",
                        subtitle = "Pre-fill roll number digits (leave OFF to use sheet for any question set)",
                        checked = config.omrBubblingMode != OmrBubblingMode.BLANK_CANDIDATE,
                        onCheckedChange = { isChecked ->
                            config = config.copy(
                                omrBubblingMode = if (isChecked) OmrBubblingMode.PRE_PRINTED_DIGITS else OmrBubblingMode.BLANK_CANDIDATE
                            )
                        },
                        modifier = Modifier.testTag("omr_autofill_roll_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                ExportDestinationPreviewCard(
                    destination = pdfDestination,
                    printMode = config.printMode
                )

                savedResult?.let { result ->
                    Spacer(modifier = Modifier.height(10.dp))
                    SavedExportResultBanner(
                        result = result,
                        onOpen = {
                            if (!PrintDocumentHelper.openSavedDocument(context, result)) {
                                android.widget.Toast.makeText(
                                    context,
                                    "No PDF viewer app installed. Saved at ${result.displayPath}",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        onShare = {
                            if (!PrintDocumentHelper.shareSavedDocument(context, result)) {
                                android.widget.Toast.makeText(
                                    context,
                                    "Unable to share ${result.actualFileName}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onDismiss = { savedResult = null }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { savePdfPickerLauncher.launch(pdfDestination.fileName) },
                    enabled = !isSavingPdf,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = tokens.minTouchTarget)
                        .testTag("choose_folder_dialog_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Choose folder for PDF",
                        modifier = Modifier.size(18.dp),
                        tint = colors.teal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Choose Another Folder…",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spacingSm))

                // Unified Action Buttons: Save PDF to Documents and Print via System Spooler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                ) {
                    // Direct Save PDF Button
                    OutlinedButton(
                        onClick = {
                            isSavingPdf = true
                            onPrintTriggered(config)
                            PrintDocumentHelper.savePdfDirectly(
                                context = context,
                                paper = paper,
                                config = config,
                                onSuccess = { savedPath ->
                                    isSavingPdf = false
                                    android.widget.Toast.makeText(
                                        context,
                                        "Saved to $savedPath",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                },
                                onError = { errorMsg ->
                                    isSavingPdf = false
                                    android.widget.Toast.makeText(
                                        context,
                                        errorMsg,
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                },
                                onSuccessResult = { res ->
                                    savedResult = res
                                }
                            )
                        },
                        enabled = !isSavingPdf,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.inkBold
                        ),
                        border = BorderStroke(1.2.dp, colors.teal),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("save_pdf_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SaveAlt,
                            contentDescription = "Save PDF",
                            modifier = Modifier.size(18.dp),
                            tint = colors.teal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSavingPdf) "Saving…" else "Save PDF",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }

                    // Print via System Spooler Button
                    Button(
                        onClick = {
                            onPrintTriggered(config)
                            PrintDocumentHelper.printQuestionPaper(context, paper, config)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navyBanner,
                            contentColor = colors.navyBannerText
                        ),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = tokens.minTouchTarget)
                            .testTag("start_print_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Print",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Print",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSelectorPill(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.controlRadius),
        color = if (isSelected) colors.tealLight else tokens.cardContainerColor(colors),
        border = tokens.cardBorderStroke(colors, highlighted = isSelected, highlightColor = colors.teal),
        shadowElevation = tokens.cardShadowElevation(colors)
    ) {
        Column(
            modifier = Modifier
                .wrapContentHeight()
                .padding(tokens.spacingSm),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) colors.tealDark else colors.inkBold,
                maxLines = 2,
                softWrap = true,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = colors.muted,
                lineHeight = 13.sp,
                maxLines = 2,
                softWrap = true,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            Text(text = subtitle, fontSize = 10.5.sp, color = colors.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.teal
            )
        )
    }
}
