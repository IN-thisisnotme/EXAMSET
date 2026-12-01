package com.example.util

import com.example.model.ExamConfig
import com.example.model.OmrBubblingMode
import com.example.model.OmrGeometry
import com.example.model.QuestionPaper
import com.example.util.PrintHtmlFormatting.escapeHtml
import java.util.Locale

internal object PrintOmrHtmlBuilder {
    fun generateStandaloneOmrHtml(paper: QuestionPaper, config: ExamConfig): String {
        return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <title>OMR Response Sheet - Set ${escapeHtml(paper.metadata.setNumber.ifBlank { "01" })}</title>
            <link rel="preconnect" href="https://fonts.googleapis.com">
            <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;700;800&family=Roboto+Mono:wght@500;700&display=swap">
            <style>
                @page {
                    size: A4 portrait;
                    margin: 8mm 4mm 8mm 4mm;
                }
                * { box-sizing: border-box; }
                body {
                    font-family: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                    color: #000000;
                    background: #ffffff;
                    margin: 0;
                    padding: 0;
                }
                ${getOmrCss(isStandalone = true)}
            </style>
        </head>
        <body>
            ${generateOmrSectionHtml(paper, config, isStandalone = true)}
        </body>
        </html>
        """.trimIndent()
    }

    fun getOmrCss(isStandalone: Boolean): String {
        return """
        /* Drop-out Magenta/Pink Authentic Optical Mark Recognition (OMR) Theme Rules */
        .omr-page {
            ${if (isStandalone) "" else "page-break-before: always; break-before: page;"}
            page-break-inside: avoid;
            break-inside: avoid;
            page-break-after: avoid;
            break-after: avoid;
            box-sizing: border-box;
            width: 100%;
            height: 275mm;
            max-height: 275mm;
            overflow: hidden;
            margin: 0;
            padding-top: ${if (isStandalone) "4mm" else "6mm"};
            padding-bottom: 6mm;
            color: #000000;
        }
        .omr-wrapper {
            position: relative;
            border: 1.5px solid #be185d;
            padding: 1.5mm 2.0mm;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            gap: 1.2mm;
            background: #ffffff;
        }
        /* 4 Corner Registration Fiducial Anchors */
        .omr-anchor {
            position: absolute;
            width: ${OmrGeometry.ANCHOR_SIZE_MM}mm;
            height: ${OmrGeometry.ANCHOR_SIZE_MM}mm;
            background-color: #be185d;
            z-index: 20;
        }
        .anchor-tl { top: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; left: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; }
        .anchor-tr { top: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; right: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; }
        .anchor-bl { bottom: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; left: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; }
        .anchor-br { bottom: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; right: ${OmrGeometry.ANCHOR_MARGIN_MM}mm; }

        /* Top Header Area without middle stamp box to ensure clean header and ample staple margin */
        .omr-top-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin: 0 4mm 0.8mm 4mm;
            gap: 6mm;
        }
        .omr-header-warning {
            flex: 1.4;
            border: 1.2px solid #be185d;
            border-radius: 4px;
            padding: 1.2mm 2.0mm;
            font-size: 5.4pt;
            font-weight: 700;
            color: #be185d;
            line-height: 1.2;
            background: #ffffff;
        }
        .omr-header-title-box {
            flex: 1.1;
            text-align: right;
            display: flex;
            flex-direction: column;
            justify-content: center;
        }
        .omr-title {
            font-weight: 900;
            font-size: 10.5pt;
            letter-spacing: 0.5px;
            text-transform: uppercase;
            color: #be185d;
            line-height: 1.1;
        }
        .omr-exam-subtitle {
            font-size: 6.0pt;
            font-weight: 800;
            color: #be185d;
            letter-spacing: 0.3px;
        }

        /* 2-Panel Main Container */
        .omr-body-container {
            display: flex;
            gap: 2.2mm;
            margin: 0 0.5mm;
        }

        /* Left Identification Panel */
        .omr-left-panel {
            width: ${OmrGeometry.LEFT_PANEL_WIDTH_MM}mm;
            min-width: ${OmrGeometry.LEFT_PANEL_WIDTH_MM}mm;
            max-width: ${OmrGeometry.LEFT_PANEL_WIDTH_MM}mm;
            display: flex;
            flex-direction: column;
            gap: 1.2mm;
            box-sizing: border-box;
            position: relative;
        }
        .omr-panel-warning {
            border: 1.2px solid #be185d;
            background: #fdf2f8;
            color: #be185d;
            font-size: 5.2pt;
            font-weight: 900;
            text-align: center;
            padding: 1.0mm 0.6mm;
            letter-spacing: 0.3px;
            line-height: 1.2;
            text-transform: uppercase;
            box-sizing: border-box;
        }
        .panel-box {
            border: 1.2px solid #be185d;
            background: #ffffff;
            box-sizing: border-box;
        }
        .grid-header-title {
            background: #ffffff;
            color: #be185d;
            font-size: 6.8pt;
            font-weight: 900;
            text-align: center;
            padding: 1px 0;
            letter-spacing: 0.5px;
            border-bottom: 1px solid #be185d;
        }
        .digit-entry-row {
            display: flex;
            border-bottom: 1px solid #be185d;
            background: #fff;
        }
        .digit-box {
            flex: 1;
            height: 3.8mm;
            border-right: 1px solid #be185d;
            box-sizing: border-box;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 6.2pt;
            font-weight: 900;
            font-family: "Courier New", Courier, monospace;
            color: #000000;
        }
        .digit-box:last-child {
            border-right: none;
        }
        .roll-grid {
            display: grid;
            grid-template-columns: repeat(10, 1fr);
            row-gap: 0.35mm;
            column-gap: 0.6mm;
            padding: 0.6mm 0.3mm;
            justify-items: center;
            align-items: center;
        }
        .booklet-grid {
            display: grid;
            grid-template-columns: repeat(7, 1fr);
            row-gap: 0.35mm;
            column-gap: 0.8mm;
            padding: 0.6mm 0.3mm;
            justify-items: center;
            align-items: center;
        }
        .micro-bubble {
            width: 3.3mm;
            height: 3.3mm;
            min-width: 3.3mm;
            min-height: 3.3mm;
            max-width: 3.3mm;
            max-height: 3.3mm;
            border: 0.35mm solid #be185d;
            border-radius: 50%;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            font-size: 5.2pt;
            font-weight: 800;
            color: #be185d;
            background: #ffffff;
            box-sizing: border-box;
            line-height: 1;
            text-align: center;
        }
        .micro-bubble-darkened {
            background: #000000 !important;
            color: #ffffff !important;
            border-color: #000000 !important;
        }

        /* Booklet Code Box */
        .booklet-code-box {
            border: 1.2px solid #be185d;
            padding: 1.0mm;
            box-sizing: border-box;
        }
        .booklet-code-header {
            font-size: 6.2pt;
            font-weight: 900;
            color: #be185d;
            text-align: center;
            margin-bottom: 0.8mm;
        }
        .booklet-code-inner {
            display: flex;
            align-items: center;
            justify-content: space-around;
        }
        .booklet-code-large {
            font-size: 16pt;
            font-weight: 900;
            color: #be185d;
            line-height: 1;
        }
        .code-bubbles {
            display: flex;
            gap: 1.5mm;
            flex-wrap: wrap;
            justify-content: center;
        }

        /* Answer Sheet No Area (with L-bracket corner marks) */
        .sheet-no-container {
            position: relative;
            height: 14mm;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            margin: 0.3mm 0;
        }
        .bracket {
            position: absolute;
            width: 3.5mm;
            height: 3.5mm;
            border-color: #be185d;
            border-style: solid;
        }
        .b-tl { top: 0; left: 0; border-width: 1.5px 0 0 1.5px; }
        .b-tr { top: 0; right: 0; border-width: 1.5px 1.5px 0 0; }
        .b-bl { bottom: 0; left: 0; border-width: 0 0 1.5px 1.5px; }
        .b-br { bottom: 0; right: 0; border-width: 0 1.5px 1.5px 0; }
        .sheet-no-label {
            font-size: 5.8pt;
            font-weight: 800;
            color: #be185d;
            margin-bottom: 0.8mm;
        }

        /* Candidate Declaration Box */
        .declaration-box {
            border: 1.2px solid #be185d;
            padding: 1.2mm 1.5mm;
            font-size: 4.7pt;
            color: #831843;
            line-height: 1.18;
            background: #fff;
            box-sizing: border-box;
        }
        .declaration-title {
            font-weight: 900;
            color: #be185d;
            font-size: 5.6pt;
            margin-bottom: 0.6mm;
            text-transform: uppercase;
        }

        /* Candidate's Name Box (Full write-in rectangular box) */
        .cand-name-box {
            border: 1.2px solid #be185d;
            padding: 1.2mm 1.5mm;
            height: 14.5mm;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            background: #ffffff;
        }
        .cand-name-label {
            font-size: 5.4pt;
            font-weight: 900;
            color: #be185d;
            text-transform: uppercase;
            letter-spacing: 0.2px;
        }
        .cand-name-line {
            border-bottom: 1px solid #be185d;
            width: 100%;
            margin-top: auto;
        }

        /* Right Question Grid (Continuous 4 Columns × 50 Rows, No Section Partitions) */
        .omr-right-grid {
            flex: 1;
            display: flex;
            border: 1.2px solid #be185d;
            box-sizing: border-box;
            background: #ffffff;
        }
        .omr-column {
            flex: 1;
            display: flex;
            flex-direction: column;
            border-right: 1px solid #be185d;
            box-sizing: border-box;
        }
        .omr-column:last-child {
            border-right: none;
        }
        .omr-col-header {
            background: #ffffff;
            border-bottom: 1.2px solid #be185d;
            color: #be185d;
            display: flex;
            align-items: center;
            padding: 0 0.8mm;
            height: ${OmrGeometry.COL_HEADER_HEIGHT_MM}mm;
            box-sizing: border-box;
            font-size: 5.6pt;
            font-weight: 900;
        }
        .header-qnum-lbl {
            width: ${OmrGeometry.QNUM_WIDTH_MM}mm;
            text-align: right;
            padding-right: ${OmrGeometry.QNUM_TO_BUBBLE_GAP_MM}mm;
            box-sizing: border-box;
        }
        .header-resp-wrap {
            display: flex;
            gap: 2.0mm;
            align-items: center;
        }
        .header-opt-lbl {
            width: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            text-align: center;
            font-size: 5.6pt;
            font-weight: 900;
            color: #be185d;
        }

        /* Question Rows */
        .omr-row {
            display: flex;
            align-items: center;
            justify-content: flex-start;
            height: 3.85mm;
            min-height: 3.85mm;
            max-height: 3.85mm;
            padding: 0 0.8mm;
            box-sizing: border-box;
        }
        .omr-row-shaded {
            background-color: #fdf2f8;
        }
        .omr-qnum {
            width: ${OmrGeometry.QNUM_WIDTH_MM}mm;
            font-size: 6.0pt;
            font-weight: 900;
            text-align: right;
            color: #be185d;
            font-family: "Courier New", Courier, monospace;
            padding-right: ${OmrGeometry.QNUM_TO_BUBBLE_GAP_MM}mm;
            box-sizing: border-box;
        }
        .bubble-group {
            display: flex;
            gap: 2.0mm;
            align-items: center;
        }
        .bubble {
            width: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            height: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            min-width: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            min-height: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            max-width: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            max-height: ${OmrGeometry.BUBBLE_DIAMETER_MM}mm;
            border: ${OmrGeometry.BUBBLE_BORDER_THICKNESS_MM}mm solid #be185d;
            border-radius: 50%;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            font-weight: 800;
            font-size: 5.4pt;
            color: #be185d;
            background: #ffffff;
            line-height: 1;
            box-sizing: border-box;
            text-align: center;
            text-transform: uppercase;
        }

        /* Bottom Verification Area: 3 Distinct Boxes (Thumb + Candidate Sign + Single Invigilator Sign-Across) */
        .omr-bottom-area {
            border: 1.2px solid #be185d;
            margin: 0.8mm 0.5mm 0 0.5mm;
            background: #fff;
            padding: 1.0mm 1.2mm;
            box-sizing: border-box;
            display: flex;
            gap: 2.5mm;
            height: 20mm;
        }
        .omr-thumb-container {
            flex: 1;
            border: 1.2px solid #be185d;
            padding: 1.0mm;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            background: #ffffff;
        }
        .omr-cand-sig-container {
            flex: 1.2;
            border: 1.2px solid #be185d;
            padding: 1.0mm;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            background: #ffffff;
        }
        .omr-invig-container {
            flex: 1.5;
            border: 1.2px solid #be185d;
            padding: 1.0mm 1.2mm;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            background: #ffffff;
        }
        .field-label {
            font-size: 5.3pt;
            font-weight: 900;
            color: #be185d;
            text-transform: uppercase;
            letter-spacing: 0.2px;
        }
        .invig-sig-row {
            display: flex;
            align-items: center;
            border-bottom: 1px solid #be185d;
            padding-bottom: 0.8mm;
            font-size: 5.1pt;
            font-weight: 800;
            color: #be185d;
            gap: 2mm;
        }
        .invig-line {
            flex: 1;
            border-bottom: 1px solid #be185d;
        }
        """.trimIndent()
    }

    fun generateOmrSectionHtml(paper: QuestionPaper, config: ExamConfig, isStandalone: Boolean = false): String {
        val questionCount = paper.questions.size.coerceAtLeast(1)
        val rawSet = paper.metadata.setNumber.ifBlank { config.seriesCode.ifBlank { "01" } }.trim().uppercase()
        val setClean = ExamNumberGenerator.extractBookletCode(rawSet)
        val setStr = ExamNumberGenerator.normalizeSetNumber(setClean)
        val showSetDigits = (config.omrBubblingMode == OmrBubblingMode.PRE_PRINTED_DIGITS ||
                config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES) && setStr.length == 2
        val darkenSetBubbles = config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES && setStr.length == 2

        val rollStr = if (config.rollNumber.isNotBlank()) {
            ExamNumberGenerator.normalizeRollNumber(config.rollNumber, 10)
        } else if (paper.metadata.rollNumber.isNotBlank()) {
            ExamNumberGenerator.normalizeRollNumber(paper.metadata.rollNumber, 10)
        } else ""

        val bookletStr = if (config.bookletNumber.isNotBlank()) {
            ExamNumberGenerator.normalizeBookletNumber(config.bookletNumber, 7)
        } else if (paper.metadata.bookletNumber.isNotBlank()) {
            ExamNumberGenerator.normalizeBookletNumber(paper.metadata.bookletNumber, 7)
        } else ""

        val showRollDigits = (config.omrBubblingMode == OmrBubblingMode.PRE_PRINTED_DIGITS ||
                config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES) && rollStr.length == 10
        val darkenRollBubbles = config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES && rollStr.length == 10

        val showBookletDigits = (config.omrBubblingMode == OmrBubblingMode.PRE_PRINTED_DIGITS ||
                config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES) && bookletStr.length == 7
        val darkenBookletBubbles = config.omrBubblingMode == OmrBubblingMode.PRE_DARKENED_BUBBLES && bookletStr.length == 7

        val sb = StringBuilder()

        sb.append("""
        <div class="omr-page">
        <div class="omr-wrapper">
            <!-- 4 Corner Registration Fiducial Anchors in drop-out magenta (#be185d) -->
            <div class="omr-anchor anchor-tl"></div>
            <div class="omr-anchor anchor-tr"></div>
            <div class="omr-anchor anchor-bl"></div>
            <div class="omr-anchor anchor-br"></div>

            <!-- Top Header without middle stamp box -->
            <div class="omr-top-header">
                <div class="omr-header-warning">
                    The candidate should ensure that Roll No. and Test Booklet No. have been filled and marked correctly and Test Booklet Code printed in this sheet and Test Booklet is the same.
                </div>
                <div class="omr-header-title-box">
                    <div class="omr-title">${escapeHtml(config.examTitle.ifBlank { paper.metadata.exam.ifBlank { "ASSESSMENT" } }).uppercase()} OMR ANSWER SHEET</div>
                    <div class="omr-exam-subtitle">PRACTICE / MOCK TEST OMR RESPONSE SHEET — FOR EXAMINATION PREPARATION ONLY</div>
                </div>
            </div>

            <!-- 2-Panel Main Body -->
            <div class="omr-body-container">
                <!-- Left Identification Panel -->
                <div class="omr-left-panel">
                    <div class="omr-panel-warning">Candidate MUST NOT carry ORIGINAL or OFFICE Copy</div>

                    <!-- Roll No Grid (10 Digits) with Synchronized Grid -->
                    <div class="panel-box">
                        <div class="grid-header-title">ROLL NO.</div>
                        <div class="digit-entry-row">
                            ${(0 until 10).joinToString("") { colIdx ->
                                val ch = if (showRollDigits) rollStr[colIdx].toString() else ""
                                "<div class=\"digit-box\">$ch</div>"
                            }}
                        </div>
                        <div class="roll-grid">
                            ${(0..9).joinToString("") { d ->
                                (0 until 10).joinToString("") { colIdx ->
                                    val isDarkened = darkenRollBubbles && (rollStr[colIdx] - '0') == d
                                    val cls = if (isDarkened) "micro-bubble micro-bubble-darkened" else "micro-bubble"
                                    "<span class=\"$cls\">$d</span>"
                                }
                            }}
                        </div>
                    </div>

                    <!-- Test Booklet No Grid (7 Digits) with Synchronized Grid -->
                    <div class="panel-box">
                        <div class="grid-header-title">TEST BOOKLET No.</div>
                        <div class="digit-entry-row">
                            ${(0 until 7).joinToString("") { colIdx ->
                                val ch = if (showBookletDigits) bookletStr[colIdx].toString() else ""
                                "<div class=\"digit-box\">$ch</div>"
                            }}
                        </div>
                        <div class="booklet-grid">
                            ${(0..9).joinToString("") { d ->
                                (0 until 7).joinToString("") { colIdx ->
                                    val isDarkened = darkenBookletBubbles && (bookletStr[colIdx] - '0') == d
                                    val cls = if (isDarkened) "micro-bubble micro-bubble-darkened" else "micro-bubble"
                                    "<span class=\"$cls\">$d</span>"
                                }
                            }}
                        </div>
                    </div>

                    <!-- Set Number Grid (2 Columns x 10 Rows with 2 Digit Boxes) -->
                    <div class="panel-box">
                        <div class="grid-header-title">SET NO.</div>
                        <div class="digit-entry-row" style="justify-content: center; gap: 4px;">
                            ${(0 until 2).joinToString("") { colIdx ->
                                val ch = if (showSetDigits && setStr.length == 2) setStr[colIdx].toString() else ""
                                "<div class=\"digit-box\" style=\"width: 6mm;\">$ch</div>"
                            }}
                        </div>
                        <div class="bubble-grid-cols">
                            ${(0..9).joinToString("") { d ->
                                "<div class=\"bubble-grid-row\" style=\"justify-content: center; gap: 4px;\">" +
                                (0 until 2).joinToString("") { colIdx ->
                                    val isDarkened = darkenSetBubbles && setStr.length == 2 && (setStr[colIdx] - '0') == d
                                    val cls = if (isDarkened) "micro-bubble micro-bubble-darkened" else "micro-bubble"
                                    "<span class=\"$cls\" style=\"width:3.3mm; height:3.3mm;\">$d</span>"
                                } + "</div>"
                            }}
                        </div>
                    </div>

                    <!-- Answer Sheet No. Box with L-Brackets -->
                    <div class="sheet-no-container">
                        <div class="bracket b-tl"></div>
                        <div class="bracket b-tr"></div>
                        <div class="bracket b-bl"></div>
                        <div class="bracket b-br"></div>
                        <div class="sheet-no-label">Answer Sheet No.</div>
                        <div style="font-size: 6.2pt; font-family: monospace; font-weight: 800; color: #be185d; letter-spacing: 1px;">
                            ${String.format(Locale.US, "%08d", (paper.id.hashCode().let { if (it < 0) -it else it } % 90000000) + 10000000)}
                        </div>
                    </div>

                    <!-- Candidate's Name Box (Full write-in rectangular box) -->
                    <div class="cand-name-box">
                        <div class="cand-name-label">CANDIDATE'S NAME (in running handwriting)</div>
                        <div class="cand-name-line"></div>
                    </div>

                    <!-- Candidate Declaration -->
                    <div class="declaration-box">
                        <div class="declaration-title">DECLARATION BY THE CANDIDATE</div>
                        "I declare that particulars and signature on this OMR Answer Sheet are mine and same as in Attendance Sheet. I further declare that particulars filled-in and signature as well as circles darkened on this ORIGINAL Copy are same as in OFFICE Copy."
                    </div>
                </div>

                <!-- Right Question Grid (Continuous 4 Columns of 50 Questions Each, 100% Full Opacity) -->
                    ${run {
                        val has5Options = paper.questions.any { it.options.e.isNotBlank() }
                        (0 until OmrGeometry.NUM_GRID_COLUMNS).joinToString("") { col ->
                            val startQ = col * OmrGeometry.ROWS_PER_COLUMN + 1
                            val endQ = (col + 1) * OmrGeometry.ROWS_PER_COLUMN
                            buildString {
                                append("""<div class="omr-column">""")
                                append("""
                                    <div class="omr-col-header">
                                        <span class="header-qnum-lbl">Q. No.</span>
                                        <div class="header-resp-wrap">
                                            <span class="header-opt-lbl">1</span>
                                            <span class="header-opt-lbl">2</span>
                                            <span class="header-opt-lbl">3</span>
                                            <span class="header-opt-lbl">4</span>
                                            ${if (has5Options) "<span class=\"header-opt-lbl\">5</span>" else ""}
                                        </div>
                                    </div>
                                """.trimIndent())
                                for (q in startQ..endQ) {
                                    val blockIndex = (q - 1) / 5
                                    val isShaded = (blockIndex % 2) == 1
                                    val shadedClass = if (isShaded) "omr-row-shaded" else ""
                                    val qPadded = String.format(Locale.US, "%03d", q)
                                    append("""
                                        <div class="omr-row $shadedClass">
                                            <span class="omr-qnum">$qPadded</span>
                                            <div class="bubble-group">
                                                <span class="bubble">1</span>
                                                <span class="bubble">2</span>
                                                <span class="bubble">3</span>
                                                <span class="bubble">4</span>
                                                ${if (has5Options) "<span class=\"bubble\">5</span>" else ""}
                                            </div>
                                        </div>
                                    """.trimIndent())
                                }
                                append("</div>")
                            }
                        }
                    }}
                </div>
            </div>

            <!-- Bottom Verification & Identification Area (3 Distinct Boxes: Thumb, Candidate Sign & Single Invigilator Sign-Across) -->
            <div class="omr-bottom-area">
                <div class="omr-thumb-container">
                    <div class="field-label">CANDIDATE'S LEFT HAND THUMB IMPRESSION</div>
                    <div style="flex:1;"></div>
                </div>
                <div class="omr-cand-sig-container">
                    <div class="field-label">CANDIDATE'S SIGNATURE WITH TIME</div>
                    <div style="font-size: 4.4pt; color: #831843; margin-top: 1px;">(in running handwriting)</div>
                    <div style="flex:1;"></div>
                    <div class="field-line"></div>
                </div>
                <div class="omr-invig-container">
                    <div class="field-label">INVIGILATOR'S SIGNATURE WITH TIME</div>
                    <div style="font-size: 4.4pt; color: #831843; margin-top: 1px;">(Sign across the blank line with time)</div>
                    <div style="flex:1;"></div>
                    <div class="invig-sig-row">
                        <div class="invig-line"></div>
                        <span style="font-size: 4.8pt; white-space: nowrap; font-weight: 800;">(Sign & Date/Time)</span>
                    </div>
                </div>
            </div>
        </div>
        </div>
        """.trimIndent())

        return sb.toString()
    }
}
