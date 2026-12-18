package com.example.util

import com.example.model.ExamConfig
import com.example.model.QuestionPaper
import com.example.util.PrintHtmlFormatting.escapeHtml
import com.example.util.PrintHtmlFormatting.escapeJsonForInlineScript
import com.example.util.PrintHtmlFormatting.escapeRichHtml
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

internal object PrintInteractiveExamHtmlBuilder {
    fun generateInteractiveExamHtml(paper: QuestionPaper, config: ExamConfig): String {
        val parsedMinutes = Regex("""\b(\d+)\b""").find(config.timeAllowed)?.groupValues?.get(1)?.toIntOrNull()
        val durationMinutes = config.durationMinutes.takeIf { it > 0 } ?: (parsedMinutes ?: (paper.questions.size * 2).coerceAtLeast(30))
        val positiveMarks = config.positiveMarks.takeIf { it > 0.0 } ?: 4.0
        val negativeMarks = config.negativeMarks.takeIf { it >= 0.0 } ?: 1.0
        val posFormatted = String.format(Locale.US, "%.2f", positiveMarks)
        val negFormatted = String.format(Locale.US, "%.2f", negativeMarks)

        val metaObj = JSONObject().apply {
            put("institution", config.institutionName.ifBlank { "EXAMINATION BOARD" })
            put("title", config.examTitle.ifBlank { paper.metadata.title.ifBlank { "OBJECTIVE EVALUATION TEST" } })
            put("subject", paper.metadata.subject.ifBlank { config.subject.ifBlank { "General Assessment" } })
            put("topic", paper.metadata.topic.ifBlank { config.topic })
            put("seriesCode", config.seriesCode.ifBlank { "SET - A" })
            put("rollNumber", config.rollNumber.ifBlank { paper.metadata.rollNumber.ifBlank { "0000000001" } })
            put("bookletNumber", config.bookletNumber.ifBlank { paper.metadata.bookletNumber.ifBlank { "0000001" } })
            put("durationMinutes", durationMinutes)
            put("totalQuestions", paper.questions.size)
            put("positiveMarks", positiveMarks)
            put("negativeMarks", negativeMarks)
            put("unattendedMarks", config.unattendedMarks.takeIf { it >= 0.0 } ?: 0.0)
            put("msqScoringPolicy", config.msqScoringPolicy.code)
        }

        val questionsArray = JSONArray()
        for ((idx, q) in paper.questions.withIndex()) {
            val qObj = JSONObject()
            qObj.put("index", idx)
            qObj.put("num", q.num)
            qObj.put("stemRaw", q.question)
            qObj.put("stemHtml", escapeRichHtml(q.question))
            qObj.put("isMsq", AnswerKeyMatcher.isMultiSelect(q))

            val optsArray = JSONArray()
            for ((key, text) in q.options.asList) {
                if (text.isNotBlank() || key in listOf("A", "B", "C", "D")) {
                    val optObj = JSONObject()
                    optObj.put("key", key)
                    optObj.put("text", text)
                    optObj.put("rendered", escapeRichHtml(text))
                    optsArray.put(optObj)
                }
            }
            qObj.put("options", optsArray)
            qObj.put("correctAnswer", AnswerKeyMatcher.normalizeKey(q.correctAnswer))
            qObj.put("explanationHtml", if (!q.explanation.isNullOrBlank()) escapeRichHtml(q.explanation) else "")
            qObj.put("formula", q.formula ?: "")
            qObj.put("diagramLabel", q.diagramLabel ?: "")
            questionsArray.put(qObj)
        }

        val examDataJson = JSONObject().apply {
            put("meta", metaObj)
            put("questions", questionsArray)
        }.toString()

        val safeTitle = escapeHtml(config.examTitle.ifBlank { "Examination Paper" })
        val safeSubject = escapeHtml(paper.metadata.subject.ifBlank { config.subject.ifBlank { "Exam" } })
        val safeInst = escapeHtml(config.institutionName.ifBlank { "Examination Board" })
        val safeRoll = escapeHtml(config.rollNumber.ifBlank { paper.metadata.rollNumber.ifBlank { "0000000001" } })
        val safeBooklet = escapeHtml(config.bookletNumber.ifBlank { paper.metadata.bookletNumber.ifBlank { "0000001" } })

        return """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover">
    <title>$safeTitle - $safeSubject</title>
    <style>
${interactiveCbtCss()}
    </style>
</head>
<body>

    <!-- Stage 1: Candidate Verification & Instructions Lobby (Pre-Exam) -->
    <div id="lobby-screen">
        <div class="lobby-card">
            <div class="lobby-header">
                <div class="lobby-inst">$safeInst</div>
                <h1 class="lobby-title">$safeTitle</h1>
                <div class="lobby-subject">$safeSubject &bull; Series: $safeBooklet</div>
            </div>

            <!-- Candidate Inputs -->
            <div class="lobby-inputs">
                <div class="input-group">
                    <label for="cand-name-input">Candidate Full Name *</label>
                    <input type="text" id="cand-name-input" class="lobby-input" value="" placeholder="Enter your full name" />
                </div>
                <div class="input-group">
                    <label for="cand-roll-input">Roll Number / Student ID *</label>
                    <input type="text" id="cand-roll-input" class="lobby-input" value="$safeRoll" placeholder="Enter assigned roll number" />
                </div>
            </div>

            <!-- Test Specifications -->
            <div class="lobby-meta-grid">
                <div class="meta-stat-item">
                    <div class="val">${paper.questions.size}</div>
                    <div class="lbl">Questions</div>
                </div>
                <div class="meta-stat-item">
                    <div class="val">$durationMinutes m</div>
                    <div class="lbl">Duration</div>
                </div>
                <div class="meta-stat-item">
                    <div class="val">+$posFormatted</div>
                    <div class="lbl">Per Correct</div>
                </div>
                <div class="meta-stat-item">
                    <div class="val">-$negFormatted</div>
                    <div class="lbl">Penalty</div>
                </div>
            </div>

            <!-- Rules Summary -->
            <div class="lobby-rules-box">
                <ul>
                    <li>The clock will be set at the server. The countdown timer at the top displays remaining time.</li>
                    <li>Questions can be answered by clicking the appropriate option (A, B, C, or D).</li>
                    <li>Desktop shortcuts: Keys 1..4 or A..D to select, Enter or Arrow Keys to navigate.</li>
                    <li>Use <b>Mark for Review & Next</b> to flag questions for subsequent reconsideration.</li>
                    <li>Your work is auto-saved locally. Navigating away or closing the tab will trigger an alert.</li>
                </ul>
            </div>

            <label class="lobby-agree-row">
                <input type="checkbox" id="rules-agree-check" onchange="toggleStartButton()" />
                <span>I have read and understood all examination instructions.</span>
            </label>

            <button class="btn-start-exam" id="btn-start-exam" disabled onclick="startExamSession()">
                Begin Examination &rarr;
            </button>
        </div>
    </div>

    <!-- Stage 2: Live Examination Portal -->

    <!-- Slimline 42px Adaptive Header -->
    <header class="cbt-header" id="cbt-header">
        <div class="header-left">
            <span class="header-sub-badge">$safeSubject</span>
            <span class="header-q-progress" id="hdr-q-indicator">Q 1 / ${paper.questions.size}</span>
        </div>
        <div class="header-right">
            <!-- Font Sizing Group -->
            <div class="font-scale-group" title="Adjust text size">
                <button class="btn-font-scale" onclick="adjustFontSize(-1)">A-</button>
                <button class="btn-font-scale" onclick="adjustFontSize(0)">A</button>
                <button class="btn-font-scale" onclick="adjustFontSize(1)">A+</button>
            </div>

            <!-- Question Paper Overview Button -->
            <button class="btn-hdr-action" onclick="openQuestionPaperModal()">
                Paper
            </button>

            <!-- Digital Timer Pill -->
            <div class="timer-box" id="timer-box">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3">
                    <circle cx="12" cy="12" r="10"></circle>
                    <polyline points="12 6 12 12 16 14"></polyline>
                </svg>
                <span id="timer-display">00:00:00</span>
            </div>

            <!-- Mobile Palette Toggle -->
            <button class="btn-hdr-action btn-toggle-palette" id="btn-toggle-palette" onclick="toggleMobilePalette()">
                [#]
            </button>
        </div>
    </header>

    <!-- Main CBT Screen -->
    <div id="cbt-screen" class="cbt-container">
        <!-- Question Pane -->
        <main class="cbt-main-panel">
            <div class="q-scroll-area">
                <div class="q-meta-bar">
                    <div style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap;">
                        <div class="q-num-tag" id="q-title-display">Question 1</div>
                        <span class="msq-badge" id="q-msq-badge">MSQ &bull; Select all that apply</span>
                    </div>
                    <div class="q-marking-tag">
                        <span class="mark-pos">+$posFormatted</span>
                        <span class="mark-neg">-$negFormatted</span>
                    </div>
                </div>

                <!-- Stem -->
                <div class="q-card">
                    <div class="q-text" id="q-stem-display">Loading question...</div>
                    <div class="q-formula-box" id="q-formula-box" style="display: none;"></div>
                </div>

                <!-- Options -->
                <div class="options-list" id="options-container">
                    <!-- Populated options A, B, C, D -->
                </div>
            </div>

            <!-- Sticky Bottom Toolbar -->
            <div class="q-actions-bar">
                <div style="display: flex; gap: 6px;">
                    <button class="btn-cbt btn-prev" id="btn-prev" onclick="goToPrevQuestion()">
                        &larr; Prev
                    </button>
                    <button class="btn-cbt btn-clear" id="btn-clear" onclick="clearCurrentResponse()">
                        Clear
                    </button>
                </div>
                <div style="display: flex; gap: 6px;">
                    <button class="btn-cbt btn-review" id="btn-review" onclick="markForReviewAndNext()">
                        Review & Next
                    </button>
                    <button class="btn-cbt btn-save-next" id="btn-save-next" onclick="saveAndNext()">
                        Save & Next &rarr;
                    </button>
                </div>
            </div>
        </main>

        <!-- Side Palette Drawer -->
        <aside class="cbt-side-panel" id="cbt-side-panel">
            <div class="candidate-card">
                <div class="cand-avatar-box" id="cand-avatar-box" title="Candidate Identity Photo">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#64748b" stroke-width="2">
                        <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path>
                        <circle cx="12" cy="7" r="4"></circle>
                    </svg>
                    <span style="font-size: 7.5px; font-weight: 800; color: #64748b; margin-top: 1px;">PHOTO</span>
                </div>
                <div class="cand-info">
                    <h4 id="panel-cand-name">Student</h4>
                    <p>Roll: <span id="panel-cand-roll" style="font-weight: 700; color: var(--text-main);">$safeRoll</span></p>
                    <p style="font-size: 10px; color: var(--teal); font-weight: 700;">Node: LAB-03 &bull; C-01</p>
                </div>
            </div>

            <!-- Authentic 5-State NTA / TCS Examination Legend -->
            <div class="palette-legend">
                <div class="legend-item">
                    <div class="legend-pill pill-answered" id="leg-ans-cnt">0</div>
                    <span>Answered</span>
                </div>
                <div class="legend-item">
                    <div class="legend-pill pill-not-answered" id="leg-unans-cnt">0</div>
                    <span>Not Answered</span>
                </div>
                <div class="legend-item">
                    <div class="legend-pill pill-not-visited" id="leg-visit-cnt">0</div>
                    <span>Not Visited</span>
                </div>
                <div class="legend-item">
                    <div class="legend-pill pill-review" id="leg-rev-cnt">0</div>
                    <span>Marked Review</span>
                </div>
                <div class="legend-item" style="grid-column: span 2;">
                    <div class="legend-pill pill-ans-review" id="leg-ans-rev-cnt">0</div>
                    <span>Answered &amp; Marked for Review</span>
                </div>
            </div>

            <!-- Palette Grid -->
            <div class="palette-box">
                <div class="palette-title">Question Palette</div>
                <div class="palette-grid" id="palette-grid">
                    <!-- Buttons 1 to N -->
                </div>
            </div>

            <!-- Palette Footer -->
            <div class="palette-footer">
                <button class="btn-cbt btn-submit-exam" onclick="openSubmitModal()">
                    Submit Test
                </button>
            </div>
        </aside>
    </div>

    <!-- Question Paper Overview Modal -->
    <div class="modal-overlay" id="qp-modal">
        <div class="modal-card">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
                <h3 class="modal-title">Complete Question Paper</h3>
                <button class="btn-cbt btn-prev" onclick="closeQuestionPaperModal()">✕ Close</button>
            </div>
            <div id="qp-modal-content">
                <!-- Dynamically populated question list -->
            </div>
        </div>
    </div>

    <!-- Submit Confirmation Modal -->
    <div class="modal-overlay" id="submit-modal">
        <div class="modal-card">
            <h3 class="modal-title">Submit Examination</h3>
            <p style="font-size: 13px; color: var(--text-muted);">
                Are you sure you want to finish and submit your examination? Review your attempt summary below:
            </p>
            <table class="modal-summary-table">
                <tr><th>Total Questions</th><td id="mod-tot">0</td></tr>
                <tr><th>Answered</th><td id="mod-ans" style="color: var(--success); font-weight: 700;">0</td></tr>
                <tr><th>Not Answered</th><td id="mod-unans" style="color: var(--danger); font-weight: 700;">0</td></tr>
                <tr><th>Marked for Review</th><td id="mod-rev" style="color: var(--purple); font-weight: 700;">0</td></tr>
                <tr><th>Answered &amp; Marked for Review</th><td id="mod-ans-rev" style="color: var(--purple); font-weight: 700;">0</td></tr>
                <tr><th>Not Visited</th><td id="mod-notvis">0</td></tr>
            </table>
            <div id="unanswered-warning" style="display:none; color: var(--danger); font-size: 12px; font-weight: 700; margin-bottom: 10px;">
                ⚠️ You have unanswered questions remaining.
            </div>
            <div class="modal-actions">
                <button class="btn-cbt btn-prev" onclick="closeSubmitModal()">Resume Test</button>
                <button class="btn-cbt btn-submit-exam" style="background: var(--success);" onclick="confirmSubmitExam()">Confirm & Submit</button>
            </div>
        </div>
    </div>

    <!-- Stage 3: Results, Scorecard & Detailed Solutions -->
    <div id="results-screen">
        <div class="score-hero-card">
            <div class="score-hero-left">
                <h2>Examination Performance Report</h2>
                <p>$safeTitle &bull; $safeSubject</p>
                <p style="margin-top: 4px; font-size: 12px; color: #94a3b8;">
                    Candidate: <b id="res-cand-name" style="color:#ffffff;">Candidate</b> (Roll: <span id="res-cand-roll">$safeRoll</span>) &bull; Submitted: <span id="res-date"></span>
                </p>
            </div>
            <div class="score-badge-box">
                <span class="score-number" id="res-score">0</span>
                <span class="score-total" id="res-max-score">/ 0</span>
            </div>
        </div>

        <!-- Metrics Grid -->
        <div class="stats-grid">
            <div class="stat-card">
                <span class="st-val" id="res-total-q">0</span>
                <span class="st-label">Total Questions</span>
            </div>
            <div class="stat-card correct">
                <span class="st-val" id="res-correct-cnt">0</span>
                <span class="st-label" id="res-correct-lbl">Correct</span>
            </div>
            <div class="stat-card partial" id="res-partial-card" style="display: none;">
                <span class="st-val" id="res-partial-cnt">0</span>
                <span class="st-label">Partial Credit</span>
            </div>
            <div class="stat-card incorrect">
                <span class="st-val" id="res-wrong-cnt">0</span>
                <span class="st-label" id="res-wrong-lbl">Incorrect</span>
            </div>
            <div class="stat-card">
                <span class="st-val" id="res-unattempt-cnt">0</span>
                <span class="st-label">Unattempted</span>
            </div>
            <div class="stat-card accuracy">
                <span class="st-val" id="res-accuracy">0%</span>
                <span class="st-label">Accuracy Rate</span>
            </div>
            <div class="stat-card">
                <span class="st-val" id="res-tab-switches">0</span>
                <span class="st-label">Tab Switches</span>
            </div>
        </div>

        <!-- Actions & Filters -->
        <div class="results-actions-bar">
            <div class="filter-tabs">
                <button class="filter-btn active" onclick="filterSolutions('ALL', this)">All (<span id="flt-all">0</span>)</button>
                <button class="filter-btn" onclick="filterSolutions('CORRECT', this)">Correct (<span id="flt-cor">0</span>)</button>
                <button class="filter-btn" id="flt-par-btn" style="display: none;" onclick="filterSolutions('PARTIAL', this)">Partial (<span id="flt-par">0</span>)</button>
                <button class="filter-btn" onclick="filterSolutions('INCORRECT', this)">Incorrect (<span id="flt-inc">0</span>)</button>
                <button class="filter-btn" onclick="filterSolutions('UNATTEMPTED', this)">Unattempted (<span id="flt-una">0</span>)</button>
            </div>
            <div class="results-action-buttons">
                <button class="btn-cbt btn-share-res" onclick="shareScorecard()">
                    Share Result
                </button>
                <button class="btn-cbt btn-export-json" onclick="exportResultDataJson()">
                    Export JSON
                </button>
                <button class="btn-cbt btn-prev" onclick="window.print()">
                    Print Report
                </button>
                <button class="btn-cbt btn-prev" onclick="retakeExam()">
                    Retake
                </button>
            </div>
        </div>

        <!-- Solutions List -->
        <div class="solutions-list" id="solutions-container">
            <!-- Populated solution cards with full explanations -->
        </div>
    </div>

    <!-- Toast Notification -->
    <div id="cbt-toast">Notice</div>

    <!-- JavaScript Application Engine -->
    <script>
${interactiveCbtScript(escapeJsonForInlineScript(examDataJson), safeRoll)}
    </script>
</body>
</html>
        """.trimIndent()
    }
}
