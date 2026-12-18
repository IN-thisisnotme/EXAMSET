package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FolderItem
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.QuestionPromptConfig
import com.example.ui.theme.ExamTheme

internal fun buildSheetQuestionPrompt(
    countVal: Int,
    promptExam: String,
    promptSubject: String,
    promptTopic: String,
    promptQuestionLanguage: String,
    promptExplanationChoice: String,
    effectivePromptExplanationLanguage: String,
    promptDifficulty: String,
    promptQuestionType: String,
    promptExplainAllFourOptions: Boolean,
    promptIncludeFormulasAndDiagrams: Boolean,
    promptEnableQuantityCorrectionRule: Boolean
): String {
    val topicDisplay = buildString {
        if (promptSubject.isNotBlank()) {
            append(promptSubject.trim())
            if (promptTopic.isNotBlank()) {
                append(" - ")
                append(promptTopic.trim())
            }
        } else if (promptTopic.isNotBlank()) {
            append(promptTopic.trim())
        } else {
            append("Comprehensive Subject Curriculum")
        }
    }
    val qLangVal = promptQuestionLanguage.trim().ifBlank { "English" }
    val expLangVal = effectivePromptExplanationLanguage
    val examVal = promptExam.trim().ifBlank { "Competitive Examination" }

    return buildString {
        append("Act as a senior psychometrician and chief examination paper setter for $examVal.\n\n")
        append("Generate exactly $countVal multiple-choice questions (MCQs) for $topicDisplay at $promptDifficulty difficulty (Question Pattern: $promptQuestionType) in $qLangVal.\n\n")

        append("### 1. LANGUAGE & SCRIPT CONVENTIONS\n")
        if (expLangVal == qLangVal || promptExplanationChoice == "Same as Question") {
            append("- Language: Write the question stems, options, and explanations entirely in $qLangVal using natural, academically rigorous terminology.\n")
        } else {
            append("- Language: Write question stems and options in $qLangVal, and explanations in $expLangVal, using natural, academically rigorous terminology.\n")
        }
        append("- Structural Markers: Regardless of the language used, keep question labels as \"Q1.\", \"Q2.\" and option keys strictly as \"(A)\", \"(B)\", \"(C)\", \"(D)\" for universal OMR and parser compatibility.\n\n")

        append("### 2. PSYCHOMETRIC & DISTRACTOR RULES\n")
        when (promptDifficulty) {
            "Easy" -> append("1. COGNITIVE LEVEL (Easy / Foundational): Direct conceptual recall, core standard definitions, basic formulas, and straightforward identification with unambiguous distractors.\n")
            "Moderate" -> append("1. COGNITIVE LEVEL (Moderate / Standard): Standard examination caliber requiring multi-step comprehension, application of principles, and analytical deduction.\n")
            "Hard" -> append("1. COGNITIVE LEVEL (Hard / Advanced): Advanced analytical rigor, intricate edge cases, multi-layered calculations, and trap options diagnosing common misconceptions.\n")
            "Extreme" -> append("1. COGNITIVE LEVEL (Extreme Olympiad / Rank-Decider): Deep synthesis, Olympiad-level multi-concept integration, subtle distractor nuances, and demanding problem-solving.\n")
            else -> append("1. COGNITIVE LEVEL (Mixed Difficulty): Balanced distribution spanning ~25% Foundational, ~50% Standard/Moderate, and ~25% High-Rigor/Challenging questions.\n")
        }
        when (promptQuestionType) {
            "Conceptual & Theory" -> append("2. QUESTION FORMAT FOCUS: Strictly conceptual & theoretical questions evaluating core laws, principles, and cause-effect reasoning.\n")
            "Numerical & Calculation" -> append("2. QUESTION FORMAT FOCUS: Quantitative & numerical problem-solving with exact formulas, numerical options, and clear calculation steps.\n")
            "Assertion-Reason & Statement-Based" -> append("2. QUESTION FORMAT FOCUS: Deep analytical items including 'Assertion (A) & Reason (R)', 'Statement I & Statement II', and 'Which of the statements given above is/are correct?'.\n")
            "Case Study & Passage-Based" -> append("2. QUESTION FORMAT FOCUS: Practical context-driven scenarios, experimental setups, clinical/field case studies, or passage evaluation.\n")
            "Multiple-Select (MSQ)" -> append("2. QUESTION FORMAT FOCUS (STRICT MSQ): All questions MUST be Multiple-Selection Questions with 2+ correct options. Prefix every stem with '[MSQ] ' (or include 'Select all that apply.') and format Phase 2 keys as Q1: (A, C).\n")
            "Mixed Objective (MCQ + MSQ)" -> append("2. QUESTION FORMAT FOCUS (MIXED MCQ + MSQ): Include ~65% single-choice MCQs and ~35% true MSQs (2+ correct options). Tag ONLY MSQ items with '[MSQ] ' and format their keys as Q2: (A, C); keep single-choice MCQs untagged.\n")
            else -> append("2. QUESTION FORMAT FOCUS: Dynamic mix of direct conceptual items, multi-statement questions, numerical application, and scenario analysis.\n")
        }
        append("3. DISTRACTOR HOMOGENEITY: All 4 options must be mutually exclusive and grammatically parallel (all identical parts of speech/sentence structure).\n")
        append("4. LENGTH CONTROL: The correct option must NOT be the longest option by default. Maintain a tight word-count ratio across all 4 options (no option exceeding 1.25x the length of the shortest).\n")
        append("5. ORDERING: If options contain numerical values, dates, or quantitative ranges, order them strictly from lowest to highest.\n")
        append("6. PROHIBITED PHRASES: Never use \"All of the above\", \"None of the above\", or \"Both A and B\".\n")
        append("7. NEGATIVE STEMS: Avoid negative questions where possible. If unavoidable, highlight the negative operator in uppercase bold (e.g., **NOT**, **EXCEPT**, **LEAST**).\n")
        if (promptIncludeFormulasAndDiagrams) {
            append("8. SCIENTIFIC & MATH NOTATION: Enclose all mathematical expressions, chemical equations, units, and formulas in standard LaTeX using single dollar signs (e.g., \$E = mc^2\$, \$H_2SO_4\$, \$9.8\\text{ m/s}^2\$).\n")
            append("9. DIAGRAMS: If a question references a diagram, chart, or figure, include: Diagram: [Figure title or description | Optional URL].\n")
        } else {
            append("8. SCIENTIFIC & MATH NOTATION: Enclose all mathematical expressions, chemical equations, units, and formulas in standard LaTeX using single dollar signs (e.g., \$E = mc^2\$, \$H_2SO_4\$, \$9.8\\text{ m/s}^2\$).\n")
        }
        append("\n")

        append("### 3. STATISTICAL BALANCE & ZERO-DISCREPANCY\n")
        append("1. BALANCED KEY DISTRIBUTION: Distribute correct answers roughly evenly (~25% each across A, B, C, D). Never allow more than two consecutive identical answer keys (e.g., A, A is allowed; A, A, A is strictly prohibited).\n")
        append("2. PHASE SYNC: The option declared in Phase 2 MUST match the option identified as \"Correct\" in Phase 3 without exception.\n")
        append("3. ZERO CHATTER: Output starts immediately with \"Phase 1: Questions\". No introductory remarks, disclaimers, or closing text.\n")
        append("4. NO DIVIDER LINES: Do NOT use markdown horizontal divider lines (---) anywhere in the questions or explanations.\n\n")

        append("### EXACT OUTPUT FORMAT TEMPLATE:\n\n")
        append("Phase 1: Questions\n")
        append(if (promptQuestionType == "Multiple-Select (MSQ)") "Q1. [MSQ] [Clear question stem with 2+ correct options (Select all that apply)]\n" else "Q1. [Clear, unambiguous question stem or scenario]\n")
        append("(A) [Option A]\n")
        append("(B) [Option B]\n")
        append("(C) [Option C]\n")
        append("(D) [Option D]\n\n")
        append("[Repeat through Q$countVal]\n\n")

        append("Phase 2: Answer Key\n")
        when (promptQuestionType) {
            "Multiple-Select (MSQ)" -> {
                append("Q1: (A, C)\n")
                append("Q2: (B, D)\n")
            }
            "Mixed Objective (MCQ + MSQ)" -> {
                append("Q1: (A)\n")
                append("Q2: (A, C)\n")
            }
            else -> {
                append("Q1: (A)\n")
                append("Q2: (C)\n")
            }
        }
        append("[Repeat through Q$countVal]\n\n")

        append("Phase 3: Explanations & Solution\n")
        if (promptExplainAllFourOptions) {
            append("Q1.\n")
            append("• Core Concept & Reasoning: [1-2 concise sentences stating the governing principle, theorem, or calculation path]\n")
            append("• Option Breakdown:\n")
            append("  - (A) [Correct/Incorrect]: [Direct explanation with underlying reason]\n")
            append("  - (B) [Correct/Incorrect]: [Direct explanation with underlying reason]\n")
            append("  - (C) [Correct/Incorrect]: [Direct explanation with underlying reason]\n")
            append("  - (D) [Correct/Incorrect]: [Direct explanation with underlying reason]\n")
            append("• Key Takeaway / Memory Anchor: [Single memorable takeaway, key formula, or mental model]\n\n")
        } else {
            append("Q1.\n")
            append("• Core Concept & Reasoning: [1-2 concise sentences stating the governing principle, theorem, or calculation path]\n")
            append("• Why Correct: [Direct explanation with underlying reason for the correct option]\n")
            append("• Distractor Breakdown: [Key distinctions explaining why incorrect options fail]\n")
            append("• Key Takeaway / Memory Anchor: [Single memorable takeaway, key formula, or mental model]\n\n")
        }
        append("[Repeat through Q$countVal without any horizontal divider lines (---)]\n\n")

        if (promptEnableQuantityCorrectionRule) {
            append("Phase 4: Format & Quantity Enforcement (Truncation Guard Active)\n")
            append("1. Strict Quantity Check: Generate exactly all $countVal questions from 1 to $countVal without stopping early or omitting questions.\n")
            append("2. High-Density Token Budget: To fit all $countVal questions and explanations completely without token limit cutoffs, keep each option's explanation to 2 to 3 concise, high-impact sentences (30–45 words).\n")
            append("3. Depth Uniformity: Maintain identical pedagogical depth from Question 1 through Question $countVal. Do not rush or shorten later questions.\n\n")
        }

        append("Execute the instructions now, starting directly with Phase 1: Questions.")
    }
}

@Composable
internal fun InputSheetPromptBuilderTab(
    folders: List<FolderItem>,
    onOpenPromptBuilder: (() -> Unit)?,
    promptPresets: List<PromptPreset>,
    localActiveQuestionPresetId: String?,
    onLocalActiveQuestionPresetIdChange: (String?) -> Unit,
    clearedSheetPromptUndo: Triple<QuestionPromptConfig, String, String?>?,
    onClearedSheetPromptUndoChange: (Triple<QuestionPromptConfig, String, String?>?) -> Unit,
    sheetCurrentConfig: QuestionPromptConfig,
    applySheetQuestionConfig: (QuestionPromptConfig, Boolean) -> Unit,
    onSelectQuestionPreset: (PromptPreset) -> Unit,
    onSaveNewQuestionPreset: (String, QuestionPromptConfig) -> Unit,
    onUpdateQuestionPreset: (String, String?, QuestionPromptConfig) -> Unit,
    onRenamePromptPreset: (String, String) -> Unit,
    onDuplicatePromptPreset: (String) -> Unit,
    onTogglePinPromptPreset: (String) -> Unit,
    onDeletePromptPreset: (String) -> Unit,
    onClearQuestionPreset: () -> Unit,
    promptExam: String,
    onPromptExamChange: (String) -> Unit,
    promptSubject: String,
    onPromptSubjectChange: (String) -> Unit,
    promptTopic: String,
    onPromptTopicChange: (String) -> Unit,
    promptMcqCount: String,
    onPromptMcqCountChange: (String) -> Unit,
    promptSyllabus: String,
    onPromptSyllabusChange: (String) -> Unit,
    promptQuestionLanguage: String,
    onPromptQuestionLanguageChange: (String) -> Unit,
    promptExplanationChoice: String,
    onPromptExplanationChoiceChange: (String) -> Unit,
    promptCustomExplanationLanguage: String,
    onPromptCustomExplanationLanguageChange: (String) -> Unit,
    effectivePromptExplanationLanguage: String,
    promptDifficulty: String,
    onPromptDifficultyChange: (String) -> Unit,
    promptQuestionType: String,
    onPromptQuestionTypeChange: (String) -> Unit,
    promptExplainAllFourOptions: Boolean,
    onPromptExplainAllFourOptionsChange: (Boolean) -> Unit,
    promptIncludeFormulasAndDiagrams: Boolean,
    onPromptIncludeFormulasAndDiagramsChange: (Boolean) -> Unit,
    promptEnableQuantityCorrectionRule: Boolean,
    onPromptEnableQuantityCorrectionRuleChange: (Boolean) -> Unit,
    fullPrompt: String
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // Explanatory Banner Card with Fullscreen Link
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.tealLight.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.teal.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI MCQ Prompt Builder",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Zero-drift prompts for Gemini, Claude, and ChatGPT",
                                fontSize = 11.5.sp,
                                color = colors.muted
                            )
                        }
                    }

                    if (onOpenPromptBuilder != null) {
                        Surface(
                            modifier = Modifier.clickable { onOpenPromptBuilder() },
                            shape = RoundedCornerShape(20.dp),
                            color = colors.teal,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Full Screen", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Saved Question Presets Bar (Shared across AI Prompt Studio & Create Question Set)
        val sheetActivePreset = promptPresets.firstOrNull {
            it.id == localActiveQuestionPresetId && it.mode == PromptPresetMode.QUESTION_SET
        }
        val sheetIsModified = sheetActivePreset != null && sheetActivePreset.questionConfig?.let { saved ->
            saved.copy(
                optionCount = sheetCurrentConfig.optionCount,
                promptPhasingStyle = sheetCurrentConfig.promptPhasingStyle,
                targetOutputFormat = sheetCurrentConfig.targetOutputFormat,
                promptDensity = sheetCurrentConfig.promptDensity
            ).normalized() != sheetCurrentConfig
        } == true
        val sheetMatchingPreset = promptPresets.firstOrNull { preset ->
            preset.mode == PromptPresetMode.QUESTION_SET && preset.questionConfig?.let { saved ->
                saved.copy(
                    optionCount = sheetCurrentConfig.optionCount,
                    promptPhasingStyle = sheetCurrentConfig.promptPhasingStyle,
                    targetOutputFormat = sheetCurrentConfig.targetOutputFormat,
                    promptDensity = sheetCurrentConfig.promptDensity
                ).normalized() == sheetCurrentConfig
            } == true
        }
        PromptPresetBar(
            mode = PromptPresetMode.QUESTION_SET,
            presets = promptPresets,
            activePreset = sheetActivePreset,
            isModified = sheetIsModified,
            suggestedPresetName = sheetCurrentConfig.suggestName(),
            matchingConfigPreset = sheetMatchingPreset,
            canUndoClear = clearedSheetPromptUndo != null,
            onSelectPreset = { preset ->
                preset.questionConfig?.let { applySheetQuestionConfig(it, true) }
                onLocalActiveQuestionPresetIdChange(preset.id)
                onClearedSheetPromptUndoChange(null)
                onSelectQuestionPreset(preset)
                Toast.makeText(context, "Loaded preset \"${preset.name}\"", Toast.LENGTH_SHORT).show()
            },
            onSaveNewPreset = { name ->
                onSaveNewQuestionPreset(name, sheetCurrentConfig)
                Toast.makeText(context, "Saved preset \"$name\"", Toast.LENGTH_SHORT).show()
            },
            onUpdateExistingPreset = { presetId, newName ->
                val existing = promptPresets.firstOrNull { it.id == presetId }?.questionConfig
                val merged = if (existing != null) {
                    sheetCurrentConfig.copy(
                        optionCount = existing.optionCount,
                        promptPhasingStyle = existing.promptPhasingStyle,
                        targetOutputFormat = existing.targetOutputFormat,
                        promptDensity = existing.promptDensity
                    )
                } else sheetCurrentConfig
                onUpdateQuestionPreset(presetId, newName, merged)
                Toast.makeText(context, "Preset updated", Toast.LENGTH_SHORT).show()
            },
            onRenamePreset = { presetId, newName ->
                onRenamePromptPreset(presetId, newName)
                Toast.makeText(context, "Renamed to \"$newName\"", Toast.LENGTH_SHORT).show()
            },
            onDuplicatePreset = { presetId ->
                onDuplicatePromptPreset(presetId)
                Toast.makeText(context, "Preset duplicated", Toast.LENGTH_SHORT).show()
            },
            onTogglePinPreset = onTogglePinPromptPreset,
            onDeletePreset = { presetId ->
                if (localActiveQuestionPresetId == presetId) onLocalActiveQuestionPresetIdChange(null)
                onDeletePromptPreset(presetId)
                Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
            },
            onClearForm = {
                onClearedSheetPromptUndoChange(Triple(sheetCurrentConfig, promptTopic, localActiveQuestionPresetId))
                applySheetQuestionConfig(QuestionPromptConfig(), false)
                onLocalActiveQuestionPresetIdChange(null)
                onClearQuestionPreset()
            },
            onUndoClear = {
                clearedSheetPromptUndo?.let { (cfg, prevTopic, prevId) ->
                    applySheetQuestionConfig(cfg, false)
                    onPromptTopicChange(prevTopic)
                    onLocalActiveQuestionPresetIdChange(prevId)
                    onClearedSheetPromptUndoChange(null)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // SECTION 1: EXAMINATION & TOPIC PARAMETERS CARD (Matching Tools Tab styling)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(0.8.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "EXAMINATION PARAMETERS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    letterSpacing = 0.5.sp
                )

                // [DEPRECATED 2026-11-25] Reason: Replaced static examPresets & quickSubjects strips with on-demand UserFolderDropdownMenu using user folders (Parent > Child > Sub-Child > L4+). Restore if: Static preset strips are explicitly requested again.
                /*
                val examPresets = listOf(
                    "UPSC Civil Services", "State PCS", "SSC CGL / Banking", "Railways / RRB",
                    "NEET / Biology", "JEE / Physics", "GATE / Engineering", "USMLE / Clinical",
                    "BAR / Law Exam", "SAT / ACT", "School Board"
                )
                val quickSubjects = listOf(
                    "General Science", "Modern Indian History", "Polity & Governance",
                    "Geography & Climate", "Quantitative Aptitude", "Clinical Medicine",
                    "Physics & Mechanics", "English Comprehension"
                )
                */

                var isPromptExamDropdownOpen by remember { mutableStateOf(false) }
                var isPromptSubjectDropdownOpen by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = promptExam,
                        onValueChange = onPromptExamChange,
                        label = { Text("Exam", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { SingleLineEllipsizedPlaceholder("e.g., GRE, SAT, Bar Exam, University Finals", fontSizeSp = 11f, color = colors.muted) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        trailingIcon = {
                            if (folders.isNotEmpty()) {
                                IconButton(
                                    onClick = { isPromptExamDropdownOpen = !isPromptExamDropdownOpen },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("sheet_prompt_exam_dropdown_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Choose Exam from User Folders",
                                        tint = colors.muted
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("prompt_field_exam")
                    )

                    UserFolderDropdownMenu(
                        expanded = isPromptExamDropdownOpen && folders.isNotEmpty(),
                        query = promptExam,
                        folders = folders,
                        onDismissRequest = { isPromptExamDropdownOpen = false },
                        onSelectEntry = { entry ->
                            val segs = entry.fullPath.split(">").map { it.trim() }.filter { it.isNotEmpty() }
                            onPromptExamChange(segs.firstOrNull() ?: entry.leafName)
                            if (segs.size > 1) {
                                onPromptSubjectChange(segs.drop(1).joinToString(" > "))
                            }
                            isPromptExamDropdownOpen = false
                        }
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = promptSubject,
                        onValueChange = { newSub ->
                            onPromptSubjectChange(if (newSub.contains("//")) newSub else newSub.replace("/", " > "))
                        },
                        label = { Text("Subject / Folder Path", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { SingleLineEllipsizedPlaceholder("e.g., Organic Chemistry or Parent > Child > Sub-Child", fontSizeSp = 11f, color = colors.muted) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        trailingIcon = {
                            if (folders.isNotEmpty()) {
                                IconButton(
                                    onClick = { isPromptSubjectDropdownOpen = !isPromptSubjectDropdownOpen },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("sheet_prompt_subject_dropdown_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Choose Subject from User Folders",
                                        tint = colors.muted
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("prompt_field_subject")
                    )

                    UserFolderDropdownMenu(
                        expanded = isPromptSubjectDropdownOpen && folders.isNotEmpty(),
                        query = promptSubject,
                        folders = folders,
                        onDismissRequest = { isPromptSubjectDropdownOpen = false },
                        onSelectEntry = { entry ->
                            onPromptSubjectChange(entry.fullPath)
                            isPromptSubjectDropdownOpen = false
                        }
                    )
                }

                OutlinedTextField(
                    value = promptTopic,
                    onValueChange = onPromptTopicChange,
                    label = { Text("Topic", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { SingleLineEllipsizedPlaceholder("e.g., Thermodynamics, Constitutional Law, Calculus", fontSizeSp = 11f, color = colors.muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("prompt_field_topic")
                )

                // Question Count Selector & Chips
                val parsedCount = promptMcqCount.trim().toIntOrNull() ?: 20
                val presetCounts = listOf(5, 10, 25, 50, 100, 180)
                val isPreset = parsedCount in presetCounts

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Question Count", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isPreset) "Preset" else "Custom",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isPreset) colors.teal else colors.muted
                            )
                            Text("$parsedCount MCQs", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Preset Count Chips (5, 10, 25, 50, 100, 180) - synchronized with Tools Tab
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        presetCounts.forEach { cnt ->
                            val isSelected = parsedCount == cnt
                            Surface(
                                onClick = { onPromptMcqCountChange(cnt.toString()) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border)
                            ) {
                                Text(
                                    text = "$cnt Qs",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Slider strictly aligned to multiples of 5 from 5 to 200
                    Slider(
                        value = parsedCount.toFloat().coerceIn(5f, 200f),
                        onValueChange = { newVal ->
                            val snapped = kotlin.math.round(newVal / 5f) * 5f
                            val clamped = snapped.toInt().coerceIn(5, 200)
                            onPromptMcqCountChange(clamped.toString())
                        },
                        valueRange = 5f..200f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Syllabus Specification
                OutlinedTextField(
                    value = promptSyllabus,
                    onValueChange = onPromptSyllabusChange,
                    label = { Text("Syllabus", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { SingleLineEllipsizedPlaceholder("NCERT", fontSizeSp = 11f, color = colors.muted) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("prompt_field_syllabus"),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    trailingIcon = {
                        if (promptSyllabus.isNotEmpty()) {
                            IconButton(
                                onClick = { onPromptSyllabusChange("") },
                                modifier = Modifier.size(tokens.minTouchTarget)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // SECTION 2: LANGUAGE & EXPLANATION SETTINGS (Matching Tools Tab)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(0.8.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LANGUAGE & EXPLANATIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    letterSpacing = 0.5.sp
                )

                // Question Language
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Question Language",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            "Any language supported",
                            fontSize = 10.sp,
                            color = colors.teal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        "Universal (A)-(D) option labels are preserved across all languages",
                        fontSize = 10.sp,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    OutlinedTextField(
                        value = promptQuestionLanguage,
                        onValueChange = onPromptQuestionLanguageChange,
                        placeholder = { SingleLineEllipsizedPlaceholder("English", fontSizeSp = 11.5f, color = colors.muted) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick preset language chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        com.example.util.PaperLanguageDetector.PRESET_LANGUAGES.forEach { lang ->
                            val isSelected = promptQuestionLanguage.trim().equals(lang, ignoreCase = true)
                            Surface(
                                onClick = { onPromptQuestionLanguageChange(lang) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border)
                            ) {
                                Text(
                                    text = lang,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.5.dp, vertical = 3.5.dp)
                                )
                            }
                        }
                    }
                }

                // Explanation Language
                Column {
                    val activeQLang = promptQuestionLanguage.trim().ifBlank { "English" }
                    val bilingualPresetName = if (activeQLang.equals("English", ignoreCase = true)) {
                        if (promptCustomExplanationLanguage.isNotBlank()) "Bilingual (Eng & ${promptCustomExplanationLanguage.trim()})"
                        else "Bilingual (Dual)"
                    } else {
                        "Bilingual (Eng & $activeQLang)"
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Explanation Language",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            "Active: $effectivePromptExplanationLanguage",
                            fontSize = 10.5.sp,
                            color = colors.teal,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val explanationOptions = listOf(
                            "Same as Question" to "Same as Question",
                            "English" to "English",
                            "Bilingual" to bilingualPresetName,
                            "Custom" to "Custom..."
                        )

                        explanationOptions.forEach { (key, displayLabel) ->
                            val isSelected = promptExplanationChoice == key
                            Surface(
                                onClick = { onPromptExplanationChoiceChange(key) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, if (isSelected) colors.teal else colors.border)
                            ) {
                                Text(
                                    text = displayLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.5.dp, vertical = 3.5.dp)
                                )
                            }
                        }
                    }

                    if (promptExplanationChoice == "Custom" || (promptExplanationChoice == "Bilingual" && activeQLang.equals("English", ignoreCase = true))) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = promptCustomExplanationLanguage,
                            onValueChange = onPromptCustomExplanationLanguageChange,
                            placeholder = {
                                Text(
                                    if (promptExplanationChoice == "Bilingual") "Second language (e.g. Spanish, Hindi, French)..."
                                    else "Language",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 1. Difficulty Level Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Difficulty Level", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                        Text(promptDifficulty, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Easy", "Moderate", "Hard", "Extreme", "Mixed").forEach { diff ->
                            val label = when (diff) {
                                "Easy" -> "Easy"
                                "Moderate" -> "Moderate"
                                "Hard" -> "Hard"
                                "Extreme" -> "Extreme (Olympiad)"
                                else -> "Mixed Difficulty"
                            }
                            val isSelected = promptDifficulty == diff
                            Surface(
                                modifier = Modifier.clickable { onPromptDifficultyChange(diff) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(0.5.dp, colors.border)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Question Types & Formats Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Question Format & Pattern", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, softWrap = true)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(promptQuestionType, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.teal, softWrap = true, modifier = Modifier.weight(1f, fill = false))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "Mixed Formats",
                            "Conceptual & Theory",
                            "Numerical & Calculation",
                            "Assertion-Reason & Statement-Based",
                            "Case Study & Passage-Based",
                            "Multiple-Select (MSQ)",
                            "Mixed Objective (MCQ + MSQ)"
                        ).forEach { qType ->
                            val isSelected = promptQuestionType == qType
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clickable { onPromptQuestionTypeChange(qType) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(0.5.dp, colors.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = qType,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) androidx.compose.ui.graphics.Color.White else colors.inkBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Option Explanations Checkbox
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = promptExplainAllFourOptions,
                        onCheckedChange = onPromptExplainAllFourOptionsChange
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Explain All 4 Options Individually",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Explains why correct option is right and why each distractor is wrong",
                            fontSize = 10.5.sp,
                            color = colors.muted
                        )
                    }
                }

                // Formulas & Diagrams Checkbox
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = promptIncludeFormulasAndDiagrams,
                        onCheckedChange = onPromptIncludeFormulasAndDiagramsChange
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Include Formulas & Diagram References",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Formats equations and figures so the app renders them visually",
                            fontSize = 10.5.sp,
                            color = colors.muted
                        )
                    }
                }

                // Format & Quantity Truncation Guard
                val parsedCountGuard = promptMcqCount.trim().toIntOrNull() ?: 20
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (promptEnableQuantityCorrectionRule) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(0.8.dp, if (promptEnableQuantityCorrectionRule) colors.teal else colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPromptEnableQuantityCorrectionRuleChange(!promptEnableQuantityCorrectionRule) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (promptEnableQuantityCorrectionRule) colors.teal else colors.muted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Format & Quantity Truncation Guard",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (promptEnableQuantityCorrectionRule) colors.teal else colors.inkBold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (promptEnableQuantityCorrectionRule) {
                                    "ACTIVE: Enforces a strict 2–3 sentence explanation budget to prevent token cutoffs for 20–25+ question sets."
                                } else {
                                    "DISABLED (Default): Unrestricted full stream. Generates all $parsedCountGuard questions continuously without artificial limits."
                                },
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                color = if (promptEnableQuantityCorrectionRule) colors.tealDark else colors.muted
                            )
                        }

                        Switch(
                            checked = promptEnableQuantityCorrectionRule,
                            onCheckedChange = onPromptEnableQuantityCorrectionRuleChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                                checkedTrackColor = colors.teal
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Generated Copiable Prompt",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
            Text(
                text = "Tap box to copy",
                fontSize = 11.sp,
                color = colors.teal,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clip = android.content.ClipData.newPlainText("ExamSet Prompt", fullPrompt)
                    clipboard?.setPrimaryClip(clip)
                    Toast.makeText(context, "Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = fullPrompt,
                    fontSize = 12.sp,
                    fontFamily = com.example.ui.theme.MonospaceFontFamily,
                    color = colors.inkBold,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
