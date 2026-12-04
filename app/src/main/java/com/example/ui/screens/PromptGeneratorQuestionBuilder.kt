package com.example.ui.screens

internal fun resolveEffectiveExplanationLanguage(
    questionLanguage: String,
    explanationChoice: String,
    customExplanationLanguage: String
): String {
    val q = questionLanguage.trim().ifBlank { "English" }
    val customLang = customExplanationLanguage.trim()
    return when (explanationChoice) {
        "Same as Question" -> "$q (same language as questions)"
        "Bilingual" -> {
            if (q.equals("English", ignoreCase = true)) {
                if (customLang.isNotBlank()) "Bilingual (English & $customLang)"
                else "Bilingual (English & Second Language)"
            } else {
                val secondLang = customLang.ifBlank { "English" }
                "Bilingual ($secondLang & $q)"
            }
        }
        "English" -> "English"
        "Hindi" -> "Hindi"
        "Custom" -> customLang.ifBlank { q }
        else -> explanationChoice
    }
}

internal fun buildQuestionSetPrompt(
    qState: QuestionPromptState,
    effectiveExplanationLanguage: String
): String {
    val countInt = qState.questionCount.toInt()
    val qLang = qState.questionLanguage.trim().ifBlank { "English" }
    val targetExam = qState.examType.trim().ifBlank { "Competitive Examination" }
    val cleanModule = qState.moduleCode.trim()
    val moduleScopeSuffix = if (cleanModule.isNotBlank()) " [Module / Paper: $cleanModule]" else ""
    val targetSubject = buildString {
        if (qState.subject.isNotBlank()) {
            append(qState.subject.trim())
            if (qState.topic.isNotBlank()) {
                append(" (Focus: ${qState.topic.trim()})")
            }
        } else if (qState.topic.isNotBlank()) {
            append("Focus: ${qState.topic.trim()}")
        } else {
            append("Comprehensive Subject Curriculum")
        }
        append(moduleScopeSuffix)
    }

    val cognitiveCalibration = when (qState.difficulty) {
        "Easy" -> "Cognitive Level (Easy / Foundational): Direct conceptual recall, core definitions, standard formulas, and clear distractors."
        "Moderate" -> "Cognitive Level (Moderate / Standard): Competitive examination caliber requiring multi-step comprehension, application, and deduction."
        "Hard" -> "Cognitive Level (Hard / Advanced): High analytical rigor, edge cases, multi-step calculations, and distractors targeting subtle misconceptions."
        "Extreme" -> "Cognitive Level (Extreme Olympiad / Rank-Decider): Deep multi-concept synthesis, subtle distractor nuances, and demanding problem-solving."
        else -> "Cognitive Level (Mixed Difficulty): Balanced ~25% Foundational, ~50% Standard/Moderate, and ~25% High-Rigor/Challenging items."
    }
    val patternCalibration = when (qState.questionType) {
        "Conceptual & Theory" -> "Pattern Focus: Strictly conceptual & theoretical items evaluating governing laws, principles, and cause-effect reasoning."
        "Numerical & Calculation" -> "Pattern Focus: Quantitative & numerical problem-solving with exact formulas, numeric options ordered lowest-to-highest, and verified calculation steps."
        "Assertion-Reason & Statement-Based" -> "Pattern Focus: Analytical items alternating between 'Assertion (A) & Reason (R)' and 'Statement I & Statement II / Consider the following statements'."
        "Case Study & Passage-Based" -> "Pattern Focus: Context-driven scenarios, experimental setups, or clinical/field case studies evaluating applied judgment."
        "Multiple-Select (MSQ)" -> "Pattern Focus: STRICTLY Multiple-Selection Questions (MSQ) where 2 or more options (e.g., A & C, or B, C & D) are simultaneously correct—or occasionally 1 when tagged [MSQ]. Include clear multi-select stems such as '(Select all that apply)'."
        "Mixed Objective (MCQ + MSQ)" -> "Pattern Focus: Mix Single-Choice MCQs (~60–70%) and Multiple-Selection MSQs (~30–40%) cleanly. Prefix or tag MSQ items clearly with '(Select all that apply)' and reserve multi-letter answer keys strictly for MSQ items."
        else -> "Pattern Diversity: Actively distribute the $countInt questions across direct conceptual, statement-evaluation, numerical/application, and assertion/analytical formats rather than repeating single-sentence recall."
    }
    val isMsqPattern = qState.questionType == "Multiple-Select (MSQ)" || qState.questionType == "Mixed Objective (MCQ + MSQ)"
    val validOptionLettersList = if (qState.optionCount == 5) "A, B, C, D, or E" else "A, B, C, or D"
    val correctAnswerRuleText = when (qState.questionType) {
        "Multiple-Select (MSQ)" -> "The \"correctAnswer\" value MUST list ALL correct uppercase letters sorted alphabetically and comma-separated (e.g., \"A,C\" or \"B,C,D\" using letters from $validOptionLettersList), and include \"questionType\": \"MSQ\"."
        "Mixed Objective (MCQ + MSQ)" -> "For single-choice MCQs, \"correctAnswer\" must be exactly one uppercase letter ($validOptionLettersList). For MSQ items, \"correctAnswer\" must list all correct uppercase letters sorted alphabetically and comma-separated (e.g., \"A,C\") and set \"questionType\": \"MSQ\"."
        else -> "The \"correctAnswer\" value must be exactly one uppercase letter: ${if (qState.optionCount == 5) "\"A\", \"B\", \"C\", \"D\", or \"E\"" else "\"A\", \"B\", \"C\", or \"D\""}. It must identify the option that is factually and logically correct."
    }

    return if (qState.targetOutputFormat == "Strict JSON") {
        buildString {
            append(
                """
                Act as a senior psychometrician and chief examination paper setter for $targetExam.

                Generate exactly $countInt ${if (isMsqPattern) "objective questions" else "multiple-choice questions (MCQs)"} for $targetSubject in $qLang at ${qState.difficulty} difficulty (Question Pattern: ${qState.questionType}).

                ### 1. STRICT JSON OUTPUT REQUIREMENTS
                Output only a valid JSON array containing the complete question set, correct answers, and explanations. Do not include introductory remarks, Markdown code fences, or trailing commentary.

                ### 2. JSON SCHEMA
                [
                    {
                        "num": 1,
                        "question": "${if (isMsqPattern) "[MSQ] Question text here (Select all that apply)" else "Question text here"}",
                        "options": {
                        "a": "Option A text",
                        "b": "Option B text",
                        "c": "Option C text",
                        "d": "Option D text"${if (qState.optionCount == 5) ",\n                                \"e\": \"Option E text\"" else ""}
                        },
                        ${if (isMsqPattern) "\"questionType\": \"MSQ\",\n                                \"correctAnswer\": \"A,C\"," else "\"correctAnswer\": \"A\","}
                        "explanation": "Explanation text here"
                    }
                ]

                ### 3. QUESTION QUALITY AND ANSWER RULES
                1. Generate exactly $countInt questions relevant to $targetSubject and appropriate for $targetExam.
                2. $cognitiveCalibration
                3. $patternCalibration
                4. Each question must contain EXACTLY ${qState.optionCount} options, with keys ${if (qState.optionCount == 5) "\"a\", \"b\", \"c\", \"d\", and \"e\"" else "\"a\", \"b\", \"c\", and \"d\""}.${if (qState.optionCount == 4) " Never include an option \"e\" or any additional options." else ""}
                5. Distractor Quality: Make all options plausible, mutually exclusive, and grammatically parallel. Never use "All of the above", "None of the above", or "Both A and B". Order numeric/date options lowest to highest, and do not make the correct option noticeably longest.
                6. $correctAnswerRuleText
                7. Distribute correct answers approximately evenly across ${if (qState.optionCount == 5) "A, B, C, D, and E" else "A, B, C, and D"} when feasible. Never compromise correctness to balance the answer key.
                ${if (qState.promptPhasingStyle == "Reasoning-First") "8. Reasoning-First Answer Verification: For every item, mentally derive the complete solution and verify all calculations/logic BEFORE committing the \"correctAnswer\" key so the key never contradicts the explanation." else ""}

                ### 4. EXPLANATION REQUIREMENTS
                Write every explanation in $effectiveExplanationLanguage. Ensure that the reasoning is accurate, specific to the question, and sufficient to justify the answer. Avoid repetition, filler, vague claims, and unrelated background information.
                """.trimIndent()
            )

            append("\n\n")

            if (qState.promptDensity == "Concise") {
                append(
                    """
                    EXPLANATION DEPTH
                    Keep explanations concise but complete. State the decisive reasoning and include only the concepts, key terms, formulas, or calculations needed to establish the answer.
                    """.trimIndent()
                )
            } else {
                append(
                    """
                    EXPLANATION DEPTH
                    Provide a detailed, logically organized explanation. Explain the relevant concepts, key terms, principles, formulas, and calculations where applicable. Show why the reasoning leads to the answer rather than merely restating the correct option.
                    """.trimIndent()
                )
            }

            if (qState.enableQuantityCorrectionRule) {
                append("\n\n")
                append(
                    """
                    TRUNCATION GUARD (STRICT EXPLANATION BUDGET)
                    Keep each explanation strictly within 2–3 concise sentences so all $countInt questions complete without output truncation.
                    """.trimIndent()
                )
            }

            append("\n\n")

            if (qState.explainAllFourOptions) {
                append(
                    """
                    OPTION-BY-OPTION EXPLANATION
                    Explain options ${if (qState.optionCount == 5) "A, B, C, D, and E" else "A, B, C, and D"} individually and in that order. For each option, explicitly state whether it is correct or incorrect and give a specific reason. Explain why the correct option is valid and why each distractor fails. Do not repeat the same reasoning in different words.
                    """.trimIndent()
                )
            } else {
                append(
                    """
                    ANSWER EXPLANATION
                    Explain why the correct answer is right and identify the decisive reasoning. Do not provide a separate explanation for every incorrect option.
                    """.trimIndent()
                )
            }

            append("\n\n")

            append(
                """
                ### 5. ADAPT EXPLANATIONS TO THE QUESTION TYPE
                - Conceptual questions: Explain the governing concept and connect it directly to the answer.
                - Definition-based questions: Clarify the key term or definition that determines the answer.
                - Numerical questions: Identify the relevant given information, state the applicable formula or principle, show substitution and essential calculations, and state the final result.
                - Formula-based questions: Explain the relevant formula and how it applies to the problem.
                - Statement-based questions: Evaluate the relevant statements and explain the reasoning behind the answer.
                - Comparison questions: Explain the decisive similarities, differences, or relationships.
                - Process-based questions: Explain the relevant stages or causal relationships in logical order.

                Use only the explanation elements relevant to each question. Do not force conceptual questions into numerical steps or use an identical explanation structure for every question.
                """.trimIndent()
            )

            if (qState.includeFormulasAndDiagrams) {
                append("\n\n")
                append(
                    """
                    ### 6. MATHEMATICAL NOTATION
                    Use LaTeX formatting for mathematical expressions and chemical formulas when it improves clarity. Ordinary text is acceptable when sufficient. Do not add unnecessary formulas, LaTeX delimiters, or backslashes.
                    """.trimIndent()
                )
            }

            append("\n\n")

            append(
                """
                ### 7. JSON STRING ESCAPING
                Use ordinary text wherever possible. Do not add unnecessary escape characters. When a JSON string contains a literal backslash, escape it as two consecutive backslashes. Escape double quotes and control characters according to JSON rules. Represent line breaks inside JSON string values using the JSON newline escape sequence, not an unescaped line break. Ensure that all strings are valid JSON strings.

                ### 8. FINAL VALIDATION
                Before returning the result, verify that:
                - The array contains exactly $countInt question objects.
                - Question numbers are sequential, starting at 1.
                - Every object contains exactly the fields "num", "question", "options", "correctAnswer", and "explanation".
                - Every options object contains exactly the keys ${if (qState.optionCount == 5) "\"a\", \"b\", \"c\", \"d\", and \"e\"" else "\"a\", \"b\", \"c\", and \"d\""}.
                - Every correctAnswer matches the correct option(s) and uses ${if (isMsqPattern) "uppercase letter(s) like \"A\" for MCQ or sorted \"A,C\" for MSQ" else "one uppercase letter"}.
                - Explanations follow the selected explanation depth and option-explanation setting.
                - All JSON strings are correctly escaped and there are no trailing commas or comments.

                Return ONLY the valid JSON array, beginning with [ and ending with ].
                """.trimIndent()
            )
        }
    } else if (qState.targetOutputFormat == "Markdown Table") {
        buildString {
            append("Act as a senior psychometrician and examination paper setter for $targetExam.\n\n")
            append("Generate exactly $countInt ${if (isMsqPattern) "objective questions" else "multiple-choice questions (MCQs)"} for $targetSubject at ${qState.difficulty} difficulty in $qLang (Question Pattern: ${qState.questionType}).\n\n")
            append("OUTPUT FORMAT: MARKDOWN TABLE\n")
            append("Format the entire question set as a clean, standardized Markdown table with the following column headers:\n")
            if (qState.optionCount == 5) {
                append("| # | Question | Option A | Option B | Option C | Option D | Option E | Answer | Explanation |\n")
                append("|---|---|---|---|---|---|---|:---:|---|\n\n")
            } else {
                append("| # | Question | Option A | Option B | Option C | Option D | Answer | Explanation |\n")
                append("|---|---|---|---|---|---|:---:|---|\n\n")
            }
            val optionStrategyNote = if (qState.explainAllFourOptions) {
                "briefly noting why the right answer works and why distractors fail"
            } else {
                "focusing concisely on the decisive reasoning"
            }
            append("Rules:\n")
            append("1. $cognitiveCalibration\n")
            append("2. $patternCalibration\n")
            append("3. STRICT ${qState.optionCount}-OPTION CONSTRAINT: Each question must have EXACTLY ${qState.optionCount} options (${if (qState.optionCount == 5) "Option A, B, C, D, E" else "Option A, B, Option C, Option D"}). Never use 'All of the above' or 'None of the above'; keep options parallel and length-balanced.\n")
            append("4. SINGLE-ROW INTEGRITY: Put each question in a single table row and NEVER place raw `|` characters or line breaks inside cell text (use words or `\\lvert x \\rvert`).\n")
            append(
                "5. In the 'Answer' column, write ${if (isMsqPattern) "comma-separated uppercase letters like 'A, C' for MSQ rows (or single 'A'..'${if (qState.optionCount == 5) "E" else "D"}' for MCQ rows)" else "strictly ${if (qState.optionCount == 5) "'A', 'B', 'C', 'D', or 'E'" else "'A', 'B', 'C', or 'D'"}"}.\n"
            )
            append("6. In the 'Explanation' column, provide a ${if (qState.promptDensity == "Concise") "concise" else "detailed"} rationale in $effectiveExplanationLanguage, $optionStrategyNote${if (qState.enableQuantityCorrectionRule) ", kept strictly within 2–3 sentences to prevent truncation" else ""}.\n")
            append("7. Balanced key distribution across ${if (qState.optionCount == 5) "A, B, C, D, and E" else "A, B, C, and D"}.\n")
            var nextTableRule = 8
            if (qState.promptPhasingStyle == "Reasoning-First") {
                append("$nextTableRule. Reasoning-First Verification: Derive the decisive proof mentally before choosing each row's Answer letter so the Answer column and Explanation column always agree.\n")
                nextTableRule++
            }
            if (qState.includeFormulasAndDiagrams) {
                append("$nextTableRule. Use single-line inline `\$...\$` LaTeX formatting for mathematical expressions and chemical formulas where appropriate.\n")
                nextTableRule++
            }
            append("$nextTableRule. Do not include extra commentary or greeting text before or after the table.")
        }
    } else {
        buildString {
            append("Act as a senior psychometrician and chief examination paper setter for $targetExam.\n\n")
            append("Generate exactly $countInt multiple-choice questions (MCQs) for $targetSubject at ${qState.difficulty} difficulty (Question Pattern: ${qState.questionType}) in $qLang.\n\n")

            append("### 1. LANGUAGE & SCRIPT CONVENTIONS\n")
            if (effectiveExplanationLanguage == qLang || qState.explanationChoice == "Same as Question") {
                append("- Language: Write the question stems, options, and explanations entirely in $qLang using natural, academically rigorous terminology.\n")
            } else {
                append("- Language: Write question stems and options in $qLang, and explanations in $effectiveExplanationLanguage, using natural, academically rigorous terminology.\n")
            }
            append("- Structural Markers: Regardless of the language used, keep question labels as \"Q1.\", \"Q2.\" and option keys strictly as ${if (qState.optionCount == 5) "\"(A)\", \"(B)\", \"(C)\", \"(D)\", \"(E)\"" else "\"(A)\", \"(B)\", \"(C)\", \"(D)\""} for universal OMR and parser compatibility.\n\n")

            append("### 2. PSYCHOMETRIC & DISTRACTOR RULES\n")
            when (qState.difficulty) {
                "Easy" -> append("1. COGNITIVE LEVEL (Easy / Foundational): Direct conceptual recall, core standard definitions, basic formulas, and straightforward identification with unambiguous distractors.\n")
                "Moderate" -> append("1. COGNITIVE LEVEL (Moderate / Standard): Standard examination caliber requiring multi-step comprehension, application of principles, and analytical deduction.\n")
                "Hard" -> append("1. COGNITIVE LEVEL (Hard / Advanced): Advanced analytical rigor, intricate edge cases, multi-layered calculations, and trap options diagnosing common misconceptions.\n")
                "Extreme" -> append("1. COGNITIVE LEVEL (Extreme Olympiad / Rank-Decider): Deep synthesis, Olympiad-level multi-concept integration, subtle distractor nuances, and demanding problem-solving.\n")
                else -> append("1. COGNITIVE LEVEL (Mixed Difficulty): Balanced distribution spanning ~25% Foundational, ~50% Standard/Moderate, and ~25% High-Rigor/Challenging questions.\n")
            }
            when (qState.questionType) {
                "Conceptual & Theory" -> append("2. QUESTION FORMAT FOCUS: Strictly conceptual & theoretical questions evaluating core laws, principles, and cause-effect reasoning.\n")
                "Numerical & Calculation" -> append("2. QUESTION FORMAT FOCUS: Quantitative & numerical problem-solving with exact formulas, numerical options, and clear calculation steps.\n")
                "Assertion-Reason & Statement-Based" -> append("2. QUESTION FORMAT FOCUS: Deep analytical items alternating between 'Assertion (A) & Reason (R)' and 'Statement I & Statement II / Consider the following statements'.\n")
                "Case Study & Passage-Based" -> append("2. QUESTION FORMAT FOCUS: Practical context-driven scenarios, experimental setups, clinical/field case studies, or passage evaluation.\n")
                "Multiple-Select (MSQ)" -> append("2. QUESTION FORMAT FOCUS (STRICT MSQ): All $countInt questions MUST be Multiple-Selection Questions with 2+ correct options. Prefix every stem with '[MSQ] ' and format Answer Key lines as Q1: (A, C).\n")
                "Mixed Objective (MCQ + MSQ)" -> append("2. QUESTION FORMAT FOCUS (MIXED MCQ + MSQ): Combine ~65% single-choice MCQs (key Q1: (A)) with ~35% MSQs (prefix stem with '[MSQ] ' and format key as Q2: (A, C)).\n")
                else -> {
                    append("2. MANDATORY FORMAT DIVERSITY (AUTHENTIC COMPETITIVE EXAM BLUEPRINT):\n")
                    append("   Do NOT generate only plain, single-sentence recall questions. You MUST actively distribute these $countInt questions across diverse examination formats.\n")
                }
            }
            append("3. STRICT ${qState.optionCount}-OPTION CONSTRAINT: Every question must contain EXACTLY ${qState.optionCount} options labeled (A), (B), (C), (D)${if (qState.optionCount == 5) ", and (E)" else ""}.\n")
            append("4. DISTRACTOR HOMOGENEITY: All ${qState.optionCount} options must be mutually exclusive and grammatically parallel.\n")
            append("5. LENGTH CONTROL: The correct option must NOT be the longest option by default.\n")
            append("6. ORDERING: If options contain numerical values or dates, order them strictly from lowest to highest.\n")
            append("7. PROHIBITED PHRASES: Never use \"All of the above\", \"None of the above\", or \"Both A and B\".\n")
            if (qState.includeFormulasAndDiagrams) {
                append("8. SCIENTIFIC & MATH NOTATION: Enclose all mathematical expressions in LaTeX (e.g. \$E = mc^2\$).\n")
            }
            if (qState.enableQuantityCorrectionRule) {
                append("9. TRUNCATION GUARD: Keep each explanation strictly within 2–3 concise sentences so all $countInt questions finish completely without token truncation.\n")
            } else if (qState.promptDensity == "Concise") {
                append("9. EXPLANATION DEPTH: Keep explanations concise, focusing on the decisive reasoning.\n")
            }
            append("\n")

            append("### 3. STATISTICAL BALANCE & ZERO-DISCREPANCY\n")
            append("1. BALANCED KEY DISTRIBUTION: Distribute correct answers roughly evenly (~${100 / qState.optionCount}% each across ${if (qState.optionCount == 5) "A, B, C, D, E" else "A, B, C, D"}).\n")
            append("2. ZERO CHATTER: Output starts immediately with \"Phase 1: Questions\". No introductory remarks or disclaimers.\n\n")

            append("### 4. PLAIN-TEXT FORMATTING RULES\n")
            append("1. ZERO INDENTATION: Every line starts flush-left.\n")
            append("2. ANTI-LIST RULE: Do not use bullet points or markdown lists. Use Q1., (A), (B), (C), (D)${if (qState.optionCount == 5) ", (E)" else ""}.\n\n")

            append("### EXACT OUTPUT FORMAT TEMPLATE:\n\n")
            append("Phase 1: Questions\n\n")
            append("Q1. [Question stem]\n")
            append("(A) [Option A]\n")
            append("(B) [Option B]\n")
            append("(C) [Option C]\n")
            append("(D) [Option D]\n")
            if (qState.optionCount == 5) {
                append("(E) [Option E]\n\n")
            } else {
                append("\n")
            }
            append("[Repeat through Q$countInt]\n\n")

            if (qState.promptPhasingStyle == "Reasoning-First") {
                append("Phase 2: Explanations & Solution\n\n")
                append("Q1.\n")
                append("Core Concept & Reasoning: [Reasoning]\n")
                append("Option (A) [Correct/Incorrect]: [Explanation]\n")
                append("Option (B) [Correct/Incorrect]: [Explanation]\n")
                append("Option (C) [Correct/Incorrect]: [Explanation]\n")
                append("Option (D) [Correct/Incorrect]: [Explanation]\n")
                if (qState.optionCount == 5) {
                    append("Option (E) [Correct/Incorrect]: [Explanation]\n")
                }
                append("\nPhase 3: Answer Key\n\n")
                append(if (qState.questionType == "Multiple-Select (MSQ)") "Q1: (A, C)\nQ2: (B, D)\n\n" else if (qState.questionType == "Mixed Objective (MCQ + MSQ)") "Q1: (A)\nQ2: (B, D)\n\n" else "Q1: (A)\nQ2: (C)\n\n")
            } else {
                append("Phase 2: Answer Key\n\n")
                append(if (qState.questionType == "Multiple-Select (MSQ)") "Q1: (A, C)\nQ2: (B, D)\n\n" else if (qState.questionType == "Mixed Objective (MCQ + MSQ)") "Q1: (A)\nQ2: (B, D)\n\n" else "Q1: (A)\nQ2: (C)\n\n")
                append("Phase 3: Explanations & Solution\n\n")
                append("Q1.\n")
                append("Core Concept & Reasoning: [Reasoning]\n")
                if (qState.explainAllFourOptions) {
                    append("Why Correct & Distractor Breakdown: [Option-by-option evaluation]\n\n")
                } else {
                    append("Why Correct: [Reason for correct option]\n")
                    append("Distractor Breakdown: [Why other options fail]\n\n")
                }
            }

            append("Execute the instructions now, starting directly with Phase 1: Questions.")
        }
    }
}

internal fun buildQuestionFormatSample(
    targetOutputFormat: String,
    optionCount: Int
): String = when (targetOutputFormat) {
    "Strict JSON" -> if (optionCount == 5) {
        """[
  {
    "num": 1,
    "question": "Which gas is most abundant in Earth's atmosphere?",
    "options": {
      "a": "Oxygen",
      "b": "Nitrogen",
      "c": "Carbon Dioxide",
      "d": "Argon",
      "e": "Neon"
    },
    "correctAnswer": "B",
    "explanation": "Nitrogen accounts for approximately 78% of Earth's atmosphere by volume."
  }
]"""
    } else {
        """[
  {
    "num": 1,
    "question": "Which gas is most abundant in Earth's atmosphere?",
    "options": {
      "a": "Oxygen",
      "b": "Nitrogen",
      "c": "Carbon Dioxide",
      "d": "Argon"
    },
    "correctAnswer": "B",
    "explanation": "Nitrogen accounts for approximately 78% of Earth's atmosphere by volume."
  }
]"""
    }
    "Markdown Table" -> if (optionCount == 5) {
        """| # | Question | Option A | Option B | Option C | Option D | Option E | Answer | Explanation |
|---|---|---|---|---|---|---|:---:|---|
| 1 | Which gas is most abundant in Earth's atmosphere? | Oxygen | Nitrogen | Carbon Dioxide | Argon | Neon | B | Nitrogen accounts for approximately 78% of Earth's atmosphere by volume. |"""
    } else {
        """| # | Question | Option A | Option B | Option C | Option D | Answer | Explanation |
|---|---|---|---|---|---|:---:|---|
| 1 | Which gas is most abundant in Earth's atmosphere? | Oxygen | Nitrogen | Carbon Dioxide | Argon | B | Nitrogen accounts for approximately 78% of Earth's atmosphere by volume. |"""
    }
    else -> if (optionCount == 5) {
        """Phase 1: Questions

Q1. Which gas is most abundant in Earth's atmosphere?
(A) Oxygen
(B) Nitrogen
(C) Carbon Dioxide
(D) Argon
(E) Neon

Phase 2: Answer Key
Q1: (B)

Phase 3: Explanations & Solution
Q1. Nitrogen accounts for approximately 78% of Earth's atmosphere by volume."""
    } else {
        """Phase 1: Questions

Q1. Which gas is most abundant in Earth's atmosphere?
(A) Oxygen
(B) Nitrogen
(C) Carbon Dioxide
(D) Argon

Phase 2: Answer Key
Q1: (B)

Phase 3: Explanations & Solution
Q1. Nitrogen accounts for approximately 78% of Earth's atmosphere by volume."""
    }
}
