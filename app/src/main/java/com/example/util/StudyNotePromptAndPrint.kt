package com.example.util

import com.example.data.StudyNoteEntity
import com.example.model.FlashcardPromptStyle
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeDepth
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeLayerOrder

internal object StudyNotePromptAndPrint {

    fun compilePrompt(
        topic: String,
        collectionType: KnowledgeCollectionType,
        rule: KnowledgeFormatRule,
        examTarget: String = "",
        subject: String = "",
        itemCount: Int? = null,
        includeBilingualTerms: Boolean = false,
        includePyqTags: Boolean = false,
        moduleCode: String = "",
        answerWordTarget: String = ""
    ): String {
        val cleanTopic = topic.trim().ifBlank { "[ENTER YOUR SUBJECT / TOPIC HERE]" }
        val cleanSubject = subject.trim()
        val cleanExam = examTarget.trim()
        val cleanModule = moduleCode.trim()
        val cleanWordTarget = answerWordTarget.trim()
        val collectionTitle = rule.customCollectionLabel.trim().ifBlank { collectionType.label }
        val targetLang = rule.language.ifBlank { "English" }
        val isOneLinerMode = collectionType == KnowledgeCollectionType.ONE_LINERS
        val isTableMode = collectionType == KnowledgeCollectionType.COMPARISON_TABLE
        val isLongAnswerMode = collectionType == KnowledgeCollectionType.LONG_ANSWER
        val isFlashcardMode = collectionType == KnowledgeCollectionType.FLASHCARDS
        val resolvedCount = itemCount?.takeIf { it > 0 }

        if (isFlashcardMode) {
            val defaultStyle = when (rule.layerOrder) {
                KnowledgeLayerOrder.QA_SEPARATE_LINES -> FlashcardPromptStyle.QA_RETRIEVAL
                KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> FlashcardPromptStyle.CLOZE_SCENARIO
                else -> FlashcardPromptStyle.TERM_DEFINITION
            }
            return compileFlashcardPrompt(
                topic = topic,
                subject = subject,
                examTarget = examTarget,
                itemCount = resolvedCount ?: 20,
                style = defaultStyle,
                depth = rule.depth,
                language = targetLang,
                includeBilingualTerms = includeBilingualTerms,
                includeMnemonics = rule.includeCallouts,
                includeExamples = rule.preserveNestedBullets,
                includeLatexMath = rule.includeLatexMath,
                includeExamTraps = includePyqTags || rule.includeCallouts,
                atomicSrsMode = true,
                customInstruction = rule.customInstruction
            )
        }

        val roleLine = if (cleanExam.isNotBlank()) {
            "Act as a senior $cleanExam educator and curriculum designer."
        } else {
            "Act as a senior competitive-exam educator and curriculum designer."
        }

        val depthInstruction = when {
            isOneLinerMode -> "Keep every item ultra-crisp and high-yield on a single line (<= 140 characters after `->`) so One-Liner recall cards stay concise."
            isLongAnswerMode && cleanWordTarget.isNotBlank() ->
                "Write structured $cleanWordTarget examination-grade model answers with contextual Introduction, multi-dimensional Body sub-headings, supporting data/cases/equations, and a concise Conclusion / Way Forward."
            isLongAnswerMode -> when (rule.depth) {
                KnowledgeDepth.CRISP -> "Write structured ~150-word model answers with a crisp Introduction, bulleted Core Arguments (with Constitutional Articles/Data/Examples), and a 2-line Conclusion."
                KnowledgeDepth.BALANCED -> "Write comprehensive ~250-word examination-grade model answers with contextual Introduction, multi-dimensional Body sub-headings, supporting data/cases/equations, Challenges, and Way Forward."
                KnowledgeDepth.DEEP -> "Write exhaustive 400+ word analytical model answers covering historical/theoretical context, multi-dimensional arguments, counter-arguments, empirical data, derivations/LaTeX where relevant, and actionable Way Forward."
            }
            isTableMode -> when (rule.depth) {
                KnowledgeDepth.CRISP -> "Keep every table cell ultra-concise (3–8 words) for instant side-by-side revision."
                KnowledgeDepth.BALANCED -> "Keep every table cell clear and structured (<= 12 words per cell) highlighting core mechanisms, differences, and exam traps."
                KnowledgeDepth.DEEP -> "Include rich technical precision inside concise single-line table cells (exceptions, threshold values, examples) followed by `> Exam Tip:` takeaways."
            }
            else -> when (rule.depth) {
                KnowledgeDepth.CRISP -> "Keep every item crisp, high-yield, and exam-focused (1–2 lines max per takeaway)."
                KnowledgeDepth.BALANCED -> "Use balanced multi-layer structure: bold key concept followed by clear core reasoning and 1–2 nested sub-points where helpful."
                KnowledgeDepth.DEEP -> "Provide deep conceptual breakdowns with definitions, mechanisms, edge-cases, exceptions, and exam traps."
            }
        }

        val layerInstruction = when {
            isTableMode -> "Format comparison entries strictly as clean single-line Markdown table rows (`| Feature / Parameter | Item A | Item B |`) with a `| --- |` header separator."
            isLongAnswerMode -> when (rule.layerOrder) {
                KnowledgeLayerOrder.TERM_FIRST -> "Start each item as `1. **<Question / Directive>**` followed by multi-paragraph structured answer sections (`  - Introduction:`, `  - Core Arguments:`, `  - Way Forward:`)."
                KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> "Start with the core analytical conclusion/scenario clue followed by `-> **Core Concept / Theme**` and structured analytical paragraphs underneath (`  - Analytical Dimensions:`, `  - Way Forward:`)."
                else -> "Format each long-form question cleanly as `Q1: <Full Question / Analytical Directive>` on one line, followed on the next line by `A: <Introduction>` and multi-paragraph structured sections (`**Core Analytical Dimensions:**`, `  - Point ...`, `**Way Forward:**`)."
            }
            isOneLinerMode && rule.layerOrder == KnowledgeLayerOrder.AUTO_DETECT ->
                "Always put the Key Term / Concept FIRST in **bold**, followed by `->` and the concise 1-line explanation (`1. **Concept** -> Crisp fact`)."
            else -> when (rule.layerOrder) {
                KnowledgeLayerOrder.TERM_FIRST -> "Always put the Key Term / Title FIRST in **bold**, followed by `->` and the concise explanation (e.g., `1. **Article 32** -> Right to Constitutional Remedies`)."
                KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> "Format for active recall: state the scenario/symptom/clue FIRST, followed by `->` and the exact **Concept / Answer** in **bold** at the end of the line (keep trailing **Concept** short, <= 6 words)."
                KnowledgeLayerOrder.QA_SEPARATE_LINES -> "Format each item as `Q: <concept question>` on one line, followed IMMEDIATELY on the very next line by `A: <concise explanation>` with optional 2-space indented `- ` bullets (NO blank line between `Q:` and `A:`; leave one blank line between separate Q&A items)."
                KnowledgeLayerOrder.AUTO_DETECT -> "Use clean numbered items (`1. **Concept** -> Core Fact`) with optional 2-space indented `- sub-point` bullets for multi-liners."
            }
        }

        val countPrefix = resolvedCount?.let { "Generate exactly $it" }
        val styleRule = when (collectionType) {
            KnowledgeCollectionType.ONE_LINERS -> "${countPrefix ?: "Generate 20–30"} ultra-dense exam one-liners grouped under `## Section Headings`."
            KnowledgeCollectionType.MULTI_LINER -> "${countPrefix ?: "Generate 10–15"} Multi-Liner Concept Cards. Each numbered item has a **Concept Title** and 2–3 indented `- sub-points` (`- Mechanism:`, `- Example:`, `- Exception:`)."
            KnowledgeCollectionType.CONCEPT_CODEX -> "${resolvedCount?.let { "Generate exactly $it structured concept entries grouped under 4–8 `## Topic Headings` in" } ?: "Generate"} a comprehensive Concept Codex with `## Topic Headings`, **Core Principles**, indented sub-bullets, and `> Exam Trap:` callouts."
            KnowledgeCollectionType.LONG_ANSWER -> "${countPrefix ?: "Generate 3–5"} full-length subjective / long-form analytical Q&A cards grouped under `## Theme Headings`, without compressing or truncating multi-paragraph answers."
            KnowledgeCollectionType.COMPARISON_TABLE -> {
                if (resolvedCount != null && resolvedCount >= 25) {
                    "Cover $resolvedCount key comparison rows split cleanly across 2–5 focused Markdown tables under `## Section Headings` (`| Feature | Item A | Item B |`) followed by `> Key Difference:` insights."
                } else {
                    "${resolvedCount?.let { "Cover $it key comparison rows across" } ?: "Structure the core comparison as"} clean Markdown tables (`| Feature | Item A | Item B |`) followed by `> Key Difference:` insights."
                }
            }
            KnowledgeCollectionType.FORMULA_SHEET -> "${resolvedCount?.let { "Generate exactly $it important laws/formulas" } ?: "List every important law/formula"} grouped under `## Section Headings` with `  - Formula:`, `  - Units & Conditions:`, and numerical pitfall lines."
            KnowledgeCollectionType.FLASHCARDS -> "${countPrefix ?: "Generate 20"} atomic spaced-repetition flashcards grouped under `## Section Headings`."
            KnowledgeCollectionType.WEAK_AREA_REVIEW -> "${countPrefix ?: "Create 12–20"} targeted remediation cards using `  - Trap:`, `  - Correct Rule:`, and `  - Memory Anchor:` sub-lines to eliminate look-alike mistakes."
            KnowledgeCollectionType.CUSTOM -> "${resolvedCount?.let { "Generate exactly $it items formatted" } ?: "Structure the output"} cleanly as a '$collectionTitle' sheet tailored to exam mastery."
        }

        val sampleTemplate = buildSampleTemplate(
            collectionType = collectionType,
            layerOrder = rule.layerOrder,
            includeLatexMath = rule.includeLatexMath,
            includeCallouts = rule.includeCallouts,
            includePyqTags = includePyqTags
        )

        return buildString {
            appendLine(roleLine)
            appendLine("Create a high-yield **$collectionTitle** study sheet for: $cleanTopic")
            if (cleanSubject.isNotBlank() && !cleanSubject.equals(cleanTopic, ignoreCase = true)) {
                appendLine("Subject Domain: $cleanSubject")
            }
            if (cleanExam.isNotBlank()) {
                appendLine("Target Examination: $cleanExam")
            }
            if (cleanModule.isNotBlank()) {
                appendLine("Module / Paper Code: $cleanModule")
            }
            appendLine("Output Language: $targetLang")
            appendLine()
            appendLine("ACCURACY & COMPLETION STANDARD:")
            appendLine("- Accuracy Guard: Verify all constitutional articles, statutory sections, dates, SI units, physical constants, reactions, and clinical thresholds; never fabricate citations.")
            if ((resolvedCount != null && resolvedCount >= 25) || rule.depth == KnowledgeDepth.DEEP || isLongAnswerMode) {
                val targetTotal = resolvedCount?.toString() ?: "final"
                appendLine("- Completion Parity: Maintain uniform depth and quality from item 1 through item $targetTotal; never summarize, compress, skip later items, or end with 'etc.'.")
            }
            appendLine()
            appendLine("STRICT FORMATTING RULES (so ExamSet parses 100% cleanly):")
            appendLine("1. $styleRule")
            appendLine("2. $depthInstruction")
            appendLine("3. $layerInstruction")
            var ruleNum = 4
            when {
                isOneLinerMode -> appendLine("$ruleNum. Keep each numbered fact on a single crisp line with NO nested sub-bullets so One-Liner recall cards parse cleanly.")
                isTableMode -> appendLine("$ruleNum. Keep every table row on a single line; NEVER insert nested bullets or raw unescaped `|` characters inside table cells (use words or `\\lvert x \\rvert`).")
                isLongAnswerMode -> appendLine("$ruleNum. Inside each `Q:` / `A:` or numbered question card, you may use multiple paragraphs and 2-space indented `- sub-points`; only start a new numbered card / `Q2:` / `## Heading` when beginning the next question.")
                rule.preserveNestedBullets -> appendLine("$ruleNum. For multi-layer concepts, indent sub-points with exactly 2 spaces (`  - Sub-point`, `  - Formula: ...`, `  - Key Takeaway: ...`) directly under the parent item with no blank lines inside a card.")
                else -> appendLine("$ruleNum. Avoid nested sub-bullets; keep each fact concise without child lists.")
            }
            ruleNum++
            if (rule.includeLatexMath) {
                if (isLongAnswerMode) {
                    appendLine("$ruleNum. Wrap inline mathematical symbols/equations in `\$...\$` and multi-line derivations, matrices, or stacked fractions in display `\$\$...\$\$` blocks (including `\\ce{...}` for chemistry); keep LaTeX commands in ASCII and never wrap the whole response in code fences.")
                } else {
                    appendLine("$ruleNum. Wrap all mathematical formulas, chemical symbols, and equations in single-line inline `\$...\$` ONLY (keep LaTeX commands and variables in ASCII). NEVER use `\$\$...\$\$`, `\\\\[...\\\\]`, `\\\\(...\\\\)`, multi-line math blocks, or code blocks.")
                }
            } else {
                appendLine("$ruleNum. Write formulas in clean plain Unicode text without LaTeX delimiters.")
            }
            ruleNum++
            if (rule.includeCallouts) {
                appendLine("$ruleNum. Highlight high-risk exam traps and memory mnemonics using flush-left `> Exam Tip: ...` blockquotes between concepts.")
                ruleNum++
            }
            if (rule.includeComparisonTable && !isTableMode) {
                appendLine("$ruleNum. Include at least one Markdown comparison table (`| Parameter | ... |`); keep cells single-line without raw unescaped `|` inside cell text.")
                ruleNum++
            }
            if (includeBilingualTerms && !targetLang.equals("English", ignoreCase = true)) {
                appendLine("$ruleNum. Keep standard technical/scientific terms in English inside parentheses alongside $targetLang explanations (without splitting `->` delimiters or modifying `\$...\$` LaTeX).")
                ruleNum++
            }
            if (includePyqTags) {
                when {
                    isTableMode -> appendLine("$ruleNum. Append concise exam-relevance or PYQ markers (e.g., `[High-Yield]` or `[PYQ Focus]`) inside comparison notes or `> Key Difference:` insights where applicable.")
                    rule.layerOrder == KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> appendLine("$ruleNum. Append concise relevance or PYQ markers (e.g., `[High-Yield]` or `[PYQ Focus]`) at the end of the left-side clue BEFORE `->` or on a sub-bullet—NEVER after trailing `**Concept**`.")
                    else -> appendLine("$ruleNum. Append concise exam-relevance or PYQ markers (e.g., `[High-Yield]` or `[PYQ Focus]`) at the end of the explanation line—never between **Term** and `->`.")
                }
                ruleNum++
            }
            appendLine("$ruleNum. Output ONLY the structured notes directly (no intro chatter, no closing remarks, no outer ```markdown``` wrapper).")
            appendLine()
            appendLine("EXACT OUTPUT EXAMPLE (FOLLOW THIS SYNTAX LINE-FOR-LINE):")
            appendLine(sampleTemplate)
            if (rule.customInstruction.isNotBlank()) {
                appendLine()
                appendLine("USER CUSTOM REQUIREMENT:")
                appendLine(rule.customInstruction.trim())
            }
        }.trim()
    }

    fun buildSampleTemplate(
        collectionType: KnowledgeCollectionType,
        layerOrder: KnowledgeLayerOrder,
        includeLatexMath: Boolean = true,
        includeCallouts: Boolean = true,
        includePyqTags: Boolean = false
    ): String {
        val pyqSuffix = if (includePyqTags) " [PYQ Focus]" else ""
        val sampleLine = when (layerOrder) {
            KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST ->
                "1. Rapid voltage spike across an inductive load opposing current change$pyqSuffix -> **Lenz's Law**"
            KnowledgeLayerOrder.QA_SEPARATE_LINES ->
                "Q: What governs induced EMF direction?\nA: Lenz's Law — induced EMF always opposes the flux change producing it.$pyqSuffix"
            else ->
                "1. **Lenz's Law** -> Induced EMF always opposes the magnetic flux change causing it.$pyqSuffix"
        }
        val faradayFormula = if (includeLatexMath) "\$\\mathcal{E} = -N \\frac{d\\Phi_B}{dt}\$" else "ℰ = -N (dΦB / dt)"
        val thermoFormula = if (includeLatexMath) "\$\\Delta U = Q - W\$" else "ΔU = Q - W"
        val thermoCond = if (includeLatexMath) "Joules (J); \$W > 0\$ when work is done by the system." else "Joules (J); W > 0 when work is done by the system."
        val isoWork = if (includeLatexMath) "\$nRT \\ln(V_2/V_1)\$" else "nRT ln(V2/V1)"
        val adiaWork = if (includeLatexMath) "\$-\\Delta U\$" else "-ΔU"
        val tempSym = if (includeLatexMath) "Temperature (\$T\$)" else "Temperature (T)"
        val heatSym = if (includeLatexMath) "Entropy / Heat (\$Q = 0\$)" else "Entropy / Heat (Q = 0)"
        val isoZero = if (includeLatexMath) "\$\\Delta U = 0\$" else "ΔU = 0"
        val fiscalMath = if (includeLatexMath) "\$\$\\text{Fiscal Deficit} = \\text{Total Expenditure} - \\text{Total Receipts (excl. borrowings)}\$\$" else "Fiscal Deficit = Total Expenditure - Total Receipts (excl. borrowings)"

        return when (collectionType) {
            KnowledgeCollectionType.LONG_ANSWER -> buildString {
                appendLine("## Governance & Economic Framework")
                when (layerOrder) {
                    KnowledgeLayerOrder.TERM_FIRST -> {
                        appendLine("1. **Examine the significance of Fiscal Responsibility and Budget Management (FRBM) in balancing macroeconomic stability with capital expenditure.**$pyqSuffix")
                        appendLine("  - Introduction: Enacted in 2003, the FRBM framework institutionalizes fiscal prudence to contain public debt and anchor inflation expectations.")
                        appendLine("  - Core Arguments: Targets fiscal glide paths while preserving counter-cyclical capital outlay.")
                        appendLine(fiscalMath)
                        append("  - Way Forward: Adopt N.K. Singh Committee escape-clause transparency, medium-term debt ceilings, and outcome-linked CapEx.")
                    }
                    KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> {
                        appendLine("1. Institutionalizes fiscal glide paths to cap revenue deficit while safeguarding productive capital outlay$pyqSuffix -> **FRBM Framework (2003)**")
                        appendLine("  - Core Analytical Dimensions: Debt stabilization, crowding-in private CapEx, and counter-cyclical flexibility.")
                        appendLine(fiscalMath)
                        append("  - Way Forward: Operationalize N.K. Singh Committee escape clauses with medium-term debt anchors.")
                    }
                    else -> {
                        appendLine("Q1: Examine the significance of Fiscal Responsibility and Budget Management (FRBM) in balancing macroeconomic stability with capital expenditure.$pyqSuffix")
                        appendLine("A: **Introduction:** Enacted in 2003, the FRBM framework institutionalizes fiscal prudence to contain public debt and anchor inflation expectations.")
                        appendLine()
                        appendLine("**Core Analytical Dimensions:**")
                        appendLine("  - **Debt & Deficit Anchors:** Targets fiscal glide paths while preserving space for counter-cyclical public investment.")
                        appendLine("  - **Quality of Expenditure:** Distinguishes revenue deficit from capital outlay driving long-term multiplier growth.")
                        appendLine(fiscalMath)
                        appendLine()
                        append("**Way Forward:** Adopt N.K. Singh Committee escape-clause transparency, medium-term debt ceilings, and outcome-linked CapEx.")
                    }
                }
                if (includeCallouts) {
                    appendLine()
                    appendLine()
                    append("> Exam Tip: Substantiate long-form answers with committee/research citations, statutory or constitutional provisions, and balanced pros/cons.")
                }
            }.trimIndent()
            KnowledgeCollectionType.COMPARISON_TABLE -> buildString {
                appendLine("## Key Comparison")
                appendLine("| Parameter | Isothermal | Adiabatic |")
                appendLine("| --- | --- | --- |")
                appendLine("| Constant | $tempSym | $heatSym |")
                append("| Work Done | $isoWork | $adiaWork |")
                if (includeCallouts) {
                    appendLine()
                    appendLine()
                    append("> Exam Tip: Adiabatic curve is always steeper than isothermal at the same state point.$pyqSuffix")
                }
            }.trimIndent()
            KnowledgeCollectionType.FORMULA_SHEET -> buildString {
                appendLine("## Core Laws & Equations")
                when (layerOrder) {
                    KnowledgeLayerOrder.QA_SEPARATE_LINES -> {
                        appendLine("Q: State the First Law of Thermodynamics and its standard work convention.$pyqSuffix")
                        appendLine("A: Conservation of internal energy across heat transfer and thermodynamic work.")
                    }
                    KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> {
                        appendLine("1. Law equating internal energy change to heat supplied minus work done by the system$pyqSuffix -> **First Law of Thermodynamics**")
                    }
                    else -> {
                        appendLine("1. **First Law of Thermodynamics** -> Conservation of internal energy, heat, and work.$pyqSuffix")
                    }
                }
                appendLine("  - Formula: $thermoFormula")
                append("  - Units & Conditions: $thermoCond")
                if (includeCallouts) {
                    appendLine()
                    append("> Exam Tip: For an isolated system, $isoZero always holds.")
                }
            }.trimIndent()
            KnowledgeCollectionType.FLASHCARDS -> buildFlashcardSampleTemplate(
                style = when (layerOrder) {
                    KnowledgeLayerOrder.QA_SEPARATE_LINES -> FlashcardPromptStyle.QA_RETRIEVAL
                    KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> FlashcardPromptStyle.CLOZE_SCENARIO
                    else -> FlashcardPromptStyle.TERM_DEFINITION
                },
                includeLatexMath = includeLatexMath,
                includeMnemonics = includeCallouts,
                includeExamples = true,
                includeExamTraps = includePyqTags || includeCallouts
            )
            KnowledgeCollectionType.ONE_LINERS -> {
                val secondLine = when (layerOrder) {
                    KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST ->
                        "2. Enforces Fundamental Rights via five Supreme Court writs$pyqSuffix -> **Article 32**"
                    KnowledgeLayerOrder.QA_SEPARATE_LINES ->
                        "Q: Which Constitutional Article grants Supreme Court writ jurisdiction for Fundamental Rights?\nA: Article 32 — empowers the Supreme Court to issue five constitutional writs.$pyqSuffix"
                    else ->
                        "2. **Article 32** -> Right to Constitutional Remedies; enforceable via five Supreme Court writs.$pyqSuffix"
                }
                """
                ## High-Yield One-Liners
                $sampleLine
                $secondLine
                """.trimIndent()
            }
            KnowledgeCollectionType.WEAK_AREA_REVIEW -> buildString {
                appendLine("## High-Yield Mistake & Trap Log")
                appendLine(sampleLine)
                appendLine("  - Trap: Assuming the negative sign means negative EMF magnitude.")
                appendLine("  - Correct Rule: Minus sign indicates direction opposing changing flux ($faradayFormula).")
                append("  - Memory Anchor: Energy conservation forbids self-reinforcing flux growth.")
                if (includeCallouts) {
                    appendLine()
                    append("> Exam Tip: Always verify direction using right-hand grip rule before sign selection.")
                }
            }.trimIndent()
            else -> buildString {
                appendLine("## Core Concept Card")
                appendLine(sampleLine)
                appendLine("  - Formula: $faradayFormula")
                append("  - Exam Trap: Negative sign denotes opposition, not negative magnitude.")
                if (includeCallouts) {
                    appendLine()
                    append("> Exam Tip: Conservation of energy underpins Lenz's Law.")
                }
            }.trimIndent()
        }
    }

    fun compileFlashcardPrompt(
        topic: String,
        subject: String = "",
        examTarget: String = "",
        itemCount: Int = 20,
        style: FlashcardPromptStyle = FlashcardPromptStyle.QA_RETRIEVAL,
        depth: KnowledgeDepth = KnowledgeDepth.BALANCED,
        language: String = "English",
        includeBilingualTerms: Boolean = false,
        includeMnemonics: Boolean = true,
        includeExamples: Boolean = true,
        includeLatexMath: Boolean = true,
        includeExamTraps: Boolean = true,
        atomicSrsMode: Boolean = true,
        customInstruction: String = ""
    ): String {
        val cleanTopic = topic.trim().ifBlank { "[ENTER DECK TOPIC / CHAPTER HERE]" }
        val cleanSubject = subject.trim()
        val cleanExam = examTarget.trim()
        val targetLang = language.trim().ifBlank { "English" }
        val safeCount = itemCount.coerceIn(1, 100)

        val roleLine = if (cleanExam.isNotBlank()) {
            "Act as a senior cognitive-science educator and spaced-repetition flashcard designer for $cleanExam."
        } else {
            "Act as a senior cognitive-science educator and spaced-repetition flashcard designer."
        }

        val formatInstruction = when (style) {
            FlashcardPromptStyle.QA_RETRIEVAL ->
                "Format EVERY flashcard strictly with `Q<N>: <Focused active-recall prompt>` on line 1, followed immediately on line 2 by `A: <Direct core answer>` (zero blank line between Q and A; one blank line between separate flashcards)."
            FlashcardPromptStyle.TERM_DEFINITION ->
                "Format EVERY flashcard strictly as `<N>. **<Front Term / Law / Entity>** -> <Crisp, unambiguous back definition/rule>`."
            FlashcardPromptStyle.CLOZE_SCENARIO ->
                "Format EVERY flashcard for reverse active recall: `<N>. <Scenario, symptom, condition, or diagnostic clue> -> **<Exact Target Concept / Rule>**` (keep trailing **Concept** <= 6 words)."
            FlashcardPromptStyle.FORMULA_TRAP ->
                "Format EVERY flashcard strictly as `<N>. **<Law / Equation Name>** -> <What it relates & when it applies>`, followed on the next line by `  - Formula: <single-line equation>`."
        }

        val atomicityRule = if (atomicSrsMode) {
            "Minimum-Information Principle (SM-2 Ready): Test ONE atomic fact, causal link, threshold, or formula per card. Keep Front prompts short (1 line, <= 22 words) and never give away the answer keyword in the question."
        } else {
            "Group tightly related sub-facts onto unified recall cards where conceptual contrast aids retention."
        }

        val depthRule = when (depth) {
            KnowledgeDepth.CRISP -> "Keep every Back answer razor-sharp (<= 25 words) for rapid <10-second spaced-repetition reviews."
            KnowledgeDepth.BALANCED -> "Give a decisive 1-sentence core Back answer plus up to 1–2 concise 2-space indented helper bullets."
            KnowledgeDepth.DEEP -> "Include core retrieval answer plus crisp indented helper bullets covering mechanism, boundary conditions, and clinical/exam caveats."
        }

        val sample = buildFlashcardSampleTemplate(
            style = style,
            includeLatexMath = includeLatexMath,
            includeMnemonics = includeMnemonics,
            includeExamples = includeExamples,
            includeExamTraps = includeExamTraps
        )

        return buildString {
            appendLine(roleLine)
            appendLine("Create a high-yield **Spaced Repetition Flashcard Deck** of exactly **$safeCount cards** for: $cleanTopic")
            if (cleanSubject.isNotBlank() && !cleanSubject.equals(cleanTopic, ignoreCase = true)) {
                appendLine("Subject Domain: $cleanSubject")
            }
            if (cleanExam.isNotBlank()) {
                appendLine("Target Examination: $cleanExam")
            }
            appendLine("Output Language: $targetLang")
            appendLine()
            appendLine("SPACED REPETITION QUALITY & PARITY RULES:")
            appendLine("1. Card Count & Progression: Output strictly all $safeCount flashcards organized under 2–5 logical `## Deck Section` headings; maintain identical accuracy and card rigor from card 1 to card $safeCount (never summarize or write 'etc.').")
            appendLine("2. $atomicityRule")
            appendLine("3. $formatInstruction")
            appendLine("4. $depthRule")
            var ruleIdx = 5
            val enabledExtras = buildList {
                if (includeLatexMath && style != FlashcardPromptStyle.FORMULA_TRAP) add("`  - Formula: ...`")
                if (includeMnemonics) add("`  - Mnemonic: ...` (only when genuinely memorable)")
                if (includeExamples) add("`  - Example: ...`")
                if (includeExamTraps) add("`  - Exam Trap: ...` (common look-alike confuser)")
            }
            if (enabledExtras.isNotEmpty()) {
                appendLine("$ruleIdx. Optional 2-space indented back-of-card helpers directly under the answer (no blank lines inside a card): ${enabledExtras.joinToString(", ")}.")
            } else {
                appendLine("$ruleIdx. Keep flashcards strictly 2 lines / 1 line without extra sub-bullets for rapid-fire drilling.")
            }
            ruleIdx++
            if (includeLatexMath) {
                appendLine("$ruleIdx. Wrap equations and chemical symbols in single-line inline `\$...\$` LaTeX (keep commands ASCII, e.g. `\$\\Delta G = \\Delta H - T\\Delta S\$`). Never use `\$\$...\$\$` or outer code fences.")
            } else {
                appendLine("$ruleIdx. Write math/symbols in plain Unicode without LaTeX delimiters.")
            }
            ruleIdx++
            if (includeBilingualTerms && !targetLang.equals("English", ignoreCase = true)) {
                appendLine("$ruleIdx. Retain standard English terminology in parentheses alongside $targetLang text without altering `->`, `Q:`, or `\$...\$` syntax.")
                ruleIdx++
            }
            appendLine("$ruleIdx. Output ONLY the structured flashcard deck directly (zero conversational intro, zero closing tips, no markdown code fence).")
            appendLine()
            appendLine("EXACT OUTPUT EXAMPLE (FOLLOW THIS SYNTAX LINE-FOR-LINE):")
            appendLine(sample)
            if (customInstruction.isNotBlank()) {
                appendLine()
                appendLine("USER CUSTOM REQUIREMENT:")
                appendLine(customInstruction.trim())
            }
        }.trim()
    }

    fun buildFlashcardSampleTemplate(
        style: FlashcardPromptStyle,
        includeLatexMath: Boolean = true,
        includeMnemonics: Boolean = true,
        includeExamples: Boolean = true,
        includeExamTraps: Boolean = true
    ): String {
        val gibbsEq = if (includeLatexMath) "\$\\Delta G = \\Delta H - T\\Delta S\$" else "ΔG = ΔH - TΔS"
        val pHFormula = if (includeLatexMath) "\$\\text{pH} = \\text{p}K_a + \\log\\frac{[\\text{A}^-]}{[\\text{HA}]}\$" else "pH = pKa + log([A-]/[HA])"

        return buildString {
            appendLine("## Core Active-Recall Deck")
            when (style) {
                FlashcardPromptStyle.QA_RETRIEVAL -> {
                    appendLine("Q1: Under what thermodynamic condition is a process spontaneous at all temperatures?")
                    appendLine("A: When enthalpy is exothermic (\$\\Delta H < 0\$) and entropy increases (\$\\Delta S > 0\$), making \$\\Delta G\$ always negative.".let {
                        if (includeLatexMath) it else "A: When ΔH < 0 (exothermic) and ΔS > 0 (entropy increases), making ΔG always negative."
                    })
                    if (includeLatexMath) appendLine("  - Formula: $gibbsEq")
                    if (includeExamTraps) appendLine("  - Exam Trap: Exothermic alone does NOT guarantee spontaneity at high T if ΔS < 0.")
                    appendLine()
                    appendLine("Q2: Which Supreme Court writ stops a lower tribunal from exceeding its jurisdiction?")
                    append("A: Writ of Prohibition — issued before a final order is pronounced.")
                    if (includeMnemonics) append("\n  - Mnemonic: Prohibition = Prevent; Certiorari = Correct/Quash after order.")
                }
                FlashcardPromptStyle.TERM_DEFINITION -> {
                    appendLine("1. **Henderson–Hasselbalch Equation** -> Relates buffer solution pH to acid pKa and conjugate base/acid ratio.")
                    if (includeLatexMath) appendLine("  - Formula: $pHFormula")
                    if (includeExamples) appendLine("  - Example: Half-equivalence point gives pH = pKa.")
                    if (includeExamTraps) append("  - Exam Trap: Fails for very dilute (<10⁻⁶ M) or strongly acidic buffers.")
                    appendLine()
                    append("2. **Article 143 (Constitution)** -> Authorizes President to seek advisory opinion from Supreme Court; non-binding except pre-constitution treaties.")
                    if (includeMnemonics) append("\n  - Mnemonic: 1-4-3 = Advisory plea from President to SC.")
                }
                FlashcardPromptStyle.CLOZE_SCENARIO -> {
                    appendLine("1. Unilateral shift in buffer pH equals pKa when [A-] equals [HA] ratio of 1:1 -> **Half-Equivalence Point**")
                    if (includeLatexMath) appendLine("  - Formula: $pHFormula")
                    if (includeExamTraps) append("  - Exam Trap: Maximum buffer capacity occurs strictly at pH = pKa.")
                    appendLine()
                    append("2. Supreme Court advisory opinion binding on pre-1950 treaty disputes but optional otherwise -> **Article 143(2) vs 143(1)**")
                    if (includeMnemonics) append("\n  - Mnemonic: 143(1) Optional advice; 143(2) Obligatory SC answer.")
                }
                FlashcardPromptStyle.FORMULA_TRAP -> {
                    appendLine("1. **Gibbs Free Energy Criterion** -> Predicts reaction spontaneity at constant temperature and pressure.")
                    appendLine("  - Formula: $gibbsEq")
                    appendLine("  - Exam Trap: Negative ΔG indicates thermodynamic favorability, NOT reaction speed (kinetics).")
                    if (includeExamples) appendLine("  - Example: Diamond -> Graphite has ΔG < 0 yet proceeds negligibly slowly at 298 K.")
                    appendLine()
                    appendLine("2. **Henderson–Hasselbalch Equation** -> Relates buffer solution pH to pKa and salt-to-acid ratio.")
                    append("  - Formula: $pHFormula")
                    if (includeMnemonics) append("\n  - Mnemonic: Base/Salt stays UP in the log numerator.")
                }
            }
        }.trimIndent()
    }

    private fun formatRichHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withLatex = if (LatexHelper.hasLatex(raw)) LatexHelper.toRichTextString(raw) else raw
        val withSubSup = RichTextHelper.sanitizeSubSuper(withLatex)
        val escaped = withSubSup
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        return escaped
            .replace(Regex("""&lt;(/?)(b|i|u|sub|sup)&gt;""", RegexOption.IGNORE_CASE), "<$1$2>")
            .replace(Regex("""\*\*\*(.+?)\*\*\*"""), "<strong><em>$1</em></strong>")
            .replace(Regex("""\*\*(.+?)\*\*"""), "<strong>$1</strong>")
            .replace(Regex("""(?<!_)__([^\s_](?:[\s\S]*?[^\s_])?)__(?!_)"""), "<strong>$1</strong>")
            .replace(Regex("""\*([^*\n]+?)\*"""), "<em>$1</em>")
            .replace(Regex("""`([^`\n]+?)`"""), "<code>$1</code>")
            .replace("\n", "<br/>")
    }

    fun generatePrintableHtml(note: StudyNoteEntity): String {
        val rule = note.parsedFormatRule()
        val blocks = StudyNoteBlockParser.parseBlocks(note.rawContent, rule)
        val bookmarked = note.getBookmarkedIndices()
        val esc: (String) -> String = { s ->
            s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
        }
        return buildString {
            append("""
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="utf-8"/>
                  <title>${esc(note.title)}</title>
                  <style>
                    body { font-family: 'Segoe UI', Roboto, Arial, sans-serif; color: #0F172A; margin: 28px; line-height: 1.6; }
                    .header { border-bottom: 2px solid #0D9488; padding-bottom: 12px; margin-bottom: 18px; }
                    .badge { display: inline-block; background: #CCFBF1; color: #0F766E; padding: 3px 9px; border-radius: 6px; font-size: 11px; font-weight: 700; }
                    h1 { margin: 6px 0 4px 0; font-size: 20px; }
                    h2 { font-size: 16px; color: #0F172A; margin: 18px 0 8px 0; border-left: 4px solid #2563EB; padding-left: 8px; }
                    h3 { font-size: 14px; color: #334155; margin: 12px 0 6px 0; }
                    .oneliner, .multicard { padding: 11px 13px; margin: 9px 0; background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 6px; }
                    .oneliner.star, .multicard.star { border-left: 4px solid #F59E0B; background: #FFFBEB; }
                    .idx { font-weight: 700; color: #0D9488; margin-right: 6px; }
                    .lead { font-weight: 700; color: #0F172A; }
                    .formula { margin: 8px 0; padding: 7px 10px; background: #EFF6FF; border-left: 3px solid #0D9488; border-radius: 4px; font-family: 'Cambria Math', 'Segoe UI', serif; font-size: 13px; }
                    ul.nested { margin: 6px 0 2px 18px; padding-left: 8px; }
                    ul.nested li { margin: 4px 0; font-size: 13px; }
                    .callout { padding: 10px 12px; background: #EFF6FF; border-left: 4px solid #2563EB; border-radius: 6px; margin: 10px 0; }
                    table { width: 100%; border-collapse: collapse; margin: 12px 0; font-size: 12.5px; }
                    th, td { border: 1px solid #CBD5E1; padding: 6px 8px; text-align: left; }
                    th { background: #F1F5F9; font-weight: 700; }
                    p { margin: 8px 0; font-size: 13.5px; }
                    code { background: #F1F5F9; padding: 1px 4px; border-radius: 3px; font-family: monospace; font-size: 12px; }
                  </style>
                </head>
                <body>
                  <div class="header">
                    <span class="badge">${esc(note.effectiveBadgeLabel())}</span>
                    ${if (note.subject.isNotBlank()) "<span class='badge' style='background:#EFF6FF;color:#1D4ED8;margin-left:6px;'>${esc(note.subject)}</span>" else ""}
                    <h1>${esc(note.title)}</h1>
                  </div>
            """.trimIndent())

            for (block in blocks) {
                when (block) {
                    is StudyNoteBlock.Heading -> {
                        val tag = if (block.level <= 2) "h2" else "h3"
                        append("<$tag>${formatRichHtml(block.text)}</$tag>\n")
                    }
                    is StudyNoteBlock.OneLiner -> {
                        val starClass = if (block.blockIndex in bookmarked) " star" else ""
                        val starMark = if (block.blockIndex in bookmarked) "★ " else ""
                        append("<div class='oneliner$starClass'>")
                        append("<span class='idx'>$starMark${esc(block.displayIndex)}.</span>")
                        if (block.leadTerm.isNotBlank()) {
                            append("<span class='lead'>${formatRichHtml(block.leadTerm)}</span> — ")
                        }
                        append("${formatRichHtml(block.detail)}</div>\n")
                    }
                    is StudyNoteBlock.MultiLinerCard -> {
                        val starClass = if (block.blockIndex in bookmarked) " star" else ""
                        val starMark = if (block.blockIndex in bookmarked) "★ " else ""
                        append("<div class='multicard$starClass'>")
                        append("<div><span class='idx'>$starMark${esc(block.displayIndex)}.</span><span class='lead'>${formatRichHtml(block.title)}</span>")
                        if (block.questionType.isNotBlank()) {
                            append(" <span class='badge' style='margin-left:6px;'>${esc(block.questionType)}</span>")
                        }
                        if (block.statusTag.isNotBlank()) {
                            append(" <span class='badge' style='background:#FEE2E2;color:#991B1B;margin-left:4px;'>${esc(block.statusTag)}</span>")
                        }
                        append("</div>")
                        if (block.optionsList.isNotEmpty()) {
                            append("<ul class='nested' style='list-style-type:none;padding-left:0;'>")
                            block.optionsList.forEach { (l, txt) ->
                                append("<li><strong>(${esc(l)})</strong> ${formatRichHtml(txt)}</li>")
                            }
                            append("</ul>")
                        }
                        if (block.richSections.isNotEmpty()) {
                            var inBulletList = false
                            fun closeListIfOpen() {
                                if (inBulletList) {
                                    append("</ul>")
                                    inBulletList = false
                                }
                            }
                            block.richSections.forEach { sec ->
                                when (sec) {
                                    is StudyNoteCardSection.Subheading -> {
                                        closeListIfOpen()
                                        append("<div style='margin:12px 0 4px 0;font-size:15.5px;font-weight:700;text-decoration:underline;color:#0F172A;'>${formatRichHtml(sec.text)}:</div>")
                                    }
                                    is StudyNoteCardSection.Paragraph -> {
                                        closeListIfOpen()
                                        append("<p style='margin:7px 0 5px 0;'>${formatRichHtml(sec.text)}</p>")
                                    }
                                    is StudyNoteCardSection.Bullet -> {
                                        if (!inBulletList) {
                                            append("<ul class='nested'>")
                                            inBulletList = true
                                        }
                                        val indentStyle = if (sec.level > 1) " style='margin-left:14px;'" else ""
                                        append("<li$indentStyle>${formatRichHtml(sec.text)}</li>")
                                    }
                                    is StudyNoteCardSection.Formula -> {
                                        closeListIfOpen()
                                        append("<div class='formula'>${formatRichHtml(sec.text)}</div>")
                                    }
                                    is StudyNoteCardSection.Table -> {
                                        closeListIfOpen()
                                        append("<table><thead><tr>")
                                        sec.headers.forEach { h -> append("<th>${formatRichHtml(h)}</th>") }
                                        append("</tr></thead><tbody>")
                                        sec.rows.forEach { row ->
                                            append("<tr>")
                                            row.forEach { cell -> append("<td>${formatRichHtml(cell)}</td>") }
                                            append("</tr>")
                                        }
                                        append("</tbody></table>")
                                    }
                                    is StudyNoteCardSection.Callout -> {
                                        closeListIfOpen()
                                        append("<div class='callout'><strong>${esc(sec.label)}:</strong> ${formatRichHtml(sec.body)}</div>")
                                    }
                                }
                            }
                            closeListIfOpen()
                        } else {
                            block.paragraphs.forEach { p ->
                                if (StudyNoteBlockParser.isDisplayMathStart(p.trim())) {
                                    append("<div class='formula'>${formatRichHtml(p)}</div>")
                                } else {
                                    append("<p style='margin:7px 0 5px 0;'>${formatRichHtml(p)}</p>")
                                }
                            }
                            if (block.correctAnswer.isNotBlank()) {
                                append("<p style='margin:6px 0 4px 0;color:#0F766E;'><strong>Correct Answer:</strong> ${formatRichHtml(block.correctAnswer)}</p>")
                            }
                            if (block.formula.isNotBlank()) {
                                append("<div class='formula'>${formatRichHtml(block.formula)}</div>")
                            }
                            if (block.keyTakeaway.isNotBlank()) {
                                append("<p style='margin:6px 0 4px 0;'><strong>Key Takeaway:</strong> ${formatRichHtml(block.keyTakeaway)}</p>")
                            }
                            if (block.nestedBullets.isNotEmpty()) {
                                append("<ul class='nested'>")
                                block.nestedBullets.forEach { (_, txt) ->
                                    append("<li>${formatRichHtml(txt)}</li>")
                                }
                                append("</ul>")
                            }
                        }
                        append("</div>\n")
                    }
                    is StudyNoteBlock.Callout -> {
                        append("<div class='callout'><strong>${esc(block.label)}:</strong> ${formatRichHtml(block.body)}</div>\n")
                    }
                    is StudyNoteBlock.Table -> {
                        append("<table><thead><tr>")
                        block.headers.forEach { h -> append("<th>${formatRichHtml(h)}</th>") }
                        append("</tr></thead><tbody>")
                        block.rows.forEach { row ->
                            append("<tr>")
                            row.forEach { cell -> append("<td>${formatRichHtml(cell)}</td>") }
                            append("</tr>")
                        }
                        append("</tbody></table>\n")
                    }
                    is StudyNoteBlock.Paragraph -> {
                        if (StudyNoteBlockParser.isDisplayMathStart(block.text.trim())) {
                            append("<div class='formula'>${formatRichHtml(block.text)}</div>\n")
                        } else {
                            append("<p>${formatRichHtml(block.text)}</p>\n")
                        }
                    }
                }
            }
            append("</body></html>")
        }
    }
}
