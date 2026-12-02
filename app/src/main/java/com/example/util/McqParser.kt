package com.example.util

import com.example.model.McqQuestion
import com.example.model.PaperMetadata
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import java.util.regex.Pattern

/**
 * Parser for MCQ practice sets directly implementing and expanding
 * the Python MCQ PDF Generator specification.
 */
object McqParser {

    private val ANSWER_HEADING_REGEX = Pattern.compile(
        """^\s*(?:#+\s*)?(?:(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:[0-9IVXivx]+|one|two|three|four|five|first|second|third|fourth|fifth|एक|दो|तीन|चार|पांच|पहला|दूसरा|तीसरा|चौथा|पाँचवाँ|प्रथम|द्वितीय|तृतीय)?\s*[:\-–—•\s]\s*)?(?:(?:quick|official|final|mcq|\d+[- ]question)\s+)?(?:answer\s*keys?|answers?|keys?|उत्तर\s*कुंजी|उत्तर\s*तालिका|उत्तरमाला|उत्तर(?=[\s:\-–—\d\(\[]|$)|정답\s*및\s*해설|정답표|정답|답|正解一覧|正解|解答一覧|解答|正答|参考答案|正确答案|答案|Ответы|Таблица\s*ответов|Ответ|Ключ)\s*[:\-–—]?\s*.*$""",
        Pattern.CASE_INSENSITIVE
    )

    private val EXPLANATION_HEADING_REGEX = Pattern.compile(
        """^\s*(?:#+\s*)?(?:(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:[0-9IVXivx]+|one|two|three|four|five|first|second|third|fourth|fifth|एक|दो|तीन|चार|पांच|पहला|दूसरा|तीसरा|चौथा|पाँचवाँ|प्रथम|द्वितीय|तृतीय)?\s*[:\-–—•\s]\s*)?(?:(?:detailed|option[- ]by[- ]option|step[- ]by[- ]step|comprehensive|complete|question[- ]wise|mcq|non[- ]repetitive)\s+)*(?:explanations?|solutions?|व्याख्या\s*सहित\s*उत्तर|विस्तृत\s*व्याख्या|व्याख्यात्मक\s*हल|व्याख्यात्मक\s*उत्तर|व्याख्या|हल|해설|풀이|解説|解答・解説|解法|详细解析|答案解析|试题解析|解析|Пояснение|Решение|Объяснение|Разбор|analysis|rationale)(?:\b|[:\-–—\s]|$).*$""",
        Pattern.CASE_INSENSITIVE
    )

    private val QUESTION_START_REGEX = Pattern.compile(
        """^\s*(?:#+\s*)?(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:第\s*(\d{1,4}|[\p{Nd}]{1,4})\s*[問题문]|제\s*(\d{1,4}|[\p{Nd}]{1,4})\s*문|(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|सवाल|प्रश्नसंख्या|প্রশ্ন|கேள்வி|ప్రశ్న|문제|문|問|問題|题|Вопрос|Задание|№|Задача|Problem|Prob|Item)\.?\s*(?:No\.?|#)?\s*[\(\[]?(\d{1,4}|[\p{Nd}]{1,4})[\)\]]?|[\(\[]?(\d{1,4}|[\p{Nd}]{1,4})[\)\]\.\:\-–—―])\s*[\:\-\.–—―]?\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(.*?)(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*$""",
        Pattern.CASE_INSENSITIVE
    )

    private val OPTION_REGEX = Pattern.compile(
        """(?m)(?:^\s*(?:[-*•]\s*)?|\s+)(?:\*\*|\\[*]\\[*]|\*|\\\*)?(?:Option\s+|Opt\s+)?(?:\(([a-eA-E1-5कखगघङअबसदई१-५i-vI-Vⅰ-ⅴⅠ-Ⅴকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나다라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434])\)|\[([a-eA-E1-5कखगघङअबसदई१-५i-vI-Vⅰ-ⅴⅠ-Ⅴকখগঘঙઅબકડઈஅஆஇஈஉఅஆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나다라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434])\]|([a-eA-Eकखगघङअबसदईকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나다라마アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434])(?:\*\*|\\[*]\\[*]|\*|\\\*)?\s*[\)\.\:\-–—](?=\s+\S|$)|([a-eA-Eकखगघङअबसदईকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나다라마アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434])\b(?=\s*[:\-–—]))(?:\*\*|\\[*]\\[*]|\*|\\\*)?\s*|(?m)^\s*(?:[-*•]\s*)?(?:\*\*|\\[*]\\[*]|\*|\\\*)?(?:Option\s+|Opt\s+)?([1-5१-५])(?:\*\*|\\[*]\\[*]|\*|\\\*)?\s*[\)\.](?=\s+\S|$)|(?m)(?:^\s*(?:[-*•]\s*)?|\s+)(?:\*\*|\\[*]\\[*]|\*|\\\*)?([①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔ㈎-㈒])(?:\*\*|\\[*]\\[*]|\*|\\\*)?\s*""",
        Pattern.CASE_INSENSITIVE
    )

    fun parseLocalizedInt(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val digitsOnly = StringBuilder()
        for (ch in raw) {
            if (Character.isDigit(ch)) {
                val num = Character.getNumericValue(ch)
                if (num in 0..9) {
                    digitsOnly.append(num)
                }
            }
        }
        return digitsOnly.toString().toIntOrNull()
    }

    fun canonicalOption(raw: String): String? {
        val u = raw.trim().uppercase()
        return when (u) {
            "A", "1", "क", "अ", "①", "❶", "⓵", "⒈", "Ⓐ", "ⓐ", "I", "I.", "ⅰ", "Ⅰ", "१", "১", "૧", "ক", "அ", "అ", "ఎ", "അ", "أ", "ا", "甲", "가", "㈎", "ア", "あ", "А", "\u0410", "\u0430" -> "A"
            "B", "2", "ख", "ब", "②", "❷", "⓶", "⒉", "Ⓑ", "ⓑ", "II", "II.", "ⅱ", "Ⅱ", "२", "২", "૨", "খ", "ஆ", "ఆ", "బి", "ബ", "ب", "乙", "나", "㈏", "イ", "い", "Б", "\u0411", "\u0431" -> "B"
            "C", "3", "ग", "स", "③", "❸", "⓷", "⒊", "Ⓒ", "ⓒ", "III", "III.", "ⅲ", "Ⅲ", "३", "৩", "૩", "গ", "இ", "ఇ", "సి", "സ", "ج", "丙", "다", "㈐", "ウ", "う", "В", "\u0412", "\u0432" -> "C"
            "D", "4", "घ", "द", "④", "❹", "⓸", "⒋", "Ⓓ", "ⓓ", "IV", "IV.", "ⅳ", "Ⅳ", "४", "৪", "૪", "ঘ", "ஈ", "ఈ", "డి", "ദ", "د", "丁", "라", "㈑", "エ", "え", "Г", "\u0413", "\u0433" -> "D"
            "E", "5", "ङ", "ई", "⑤", "❺", "⓹", "⒌", "Ⓔ", "ⓔ", "V", "V.", "ⅴ", "Ⅴ", "५", "৫", "૫", "ঙ", "உ", "ఉ", "ഇ", "هـ", "戊", "마", "㈒", "オ", "お", "Д", "\u0414", "\u0434" -> "E"
            else -> null
        }
    }

    /**
     * Splits questions that are glued onto the same line or immediately follow an option/explanation.
     */
    fun separateMergedQuestions(raw: String): String {
        return raw.lines().joinToString("\n") { line ->
            // Skip lines with matching pairs like 1-B, 2-C, 3-D
            if (SKIP_MATCHING_PAIR_LINE_REGEX.containsMatchIn(line)) {
                line
            } else {
                INLINE_QUESTION_PATTERN_REGEX.replace(line, "$1\n$2")
            }
        }
    }

    private val PAIR_ANSWER_REGEX = Pattern.compile(
        """(?<!\w)(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|सवाल|प्रश्नसंख्या|প্রশ্ন|கேள்வி|ప్రశ్న|문제|문|問|第\s*\d+\s*問|第\s*\d+\s*题|题|Вопрос|Задание|№|Задача|Item|Problem)\.?\s*(?:No\.?|#)?\s*)?(\d{1,4}|[\p{Nd}]{1,4})\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*[\:\-\.\/\\]\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*([\(\[]?[ABCDE1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجде甲乙丙丁戊가나다라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434](?:\s*(?:[,;&/+]|\band\b)\s*[A-Ea-e](?!\s*[\:\-\.\/\\]))*[\)\]]?)\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?(?!\w)""",
        Pattern.CASE_INSENSITIVE
    )

    private val ANSWER_LABEL_REGEX = Pattern.compile(
        """(?:\b(?:correct\s+(?:answers?|options?)|answers?|ans)\b|(?:सही\s*उत्तर|उत्तर|정답|답|正解|解答|正确答案|答案|Правильный\s*ответ|Ответ))\s*[:\-–—]?\s*(?:is|are\s+)?(?:options?\s*)?([\(\[]?[ABCDE1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔকখगঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجде甲乙丙丁戊가나다라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434](?:\s*(?:[,;&/+]|\band\b)\s*[\(\[]?[A-Ea-e1-5][\)\]]?)*[\)\]]?)""",
        Pattern.CASE_INSENSITIVE
    )

    private val EXPLANATION_LABEL_REGEX = Pattern.compile(
        """(?:\b(?:detailed\s+explanation|explanation|exp)\b|(?:व्याख्या|विस्तृत\s*व्याख्या|व्याख्यात्मक\s*हल|हल|해설|풀이|解説|解答・解説|解析|详细解析|Пояснение|Решение|Объяснение))\s*[:\-]?\s*""",
        Pattern.CASE_INSENSITIVE
    )

    // --- Pre-compiled Parser Regex Constants for High Performance ---
    private val SKIP_MATCHING_PAIR_LINE_REGEX = Regex("""\b\d\s*[-–—]\s*[A-Za-z]""")
    private val INLINE_QUESTION_PATTERN_REGEX = Regex(
        """([.!?\u2713\u2714\'\"]|(?:(?:\([dD4घ]\)|\[[dD4घ]\]|[dD4घ][\.\):])\s*[^\n]{1,60}?))\s{1,}((?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|Problem|Item)\.?\s*(?:No\.?|#)?\s*\d{1,4}\b|\b\d{1,4}\s*[\.\):])\s+[A-Za-z\u0900-\u097F\(\[\"\'])""",
        RegexOption.IGNORE_CASE
    )

    private val BOOKLET_MATCH_REGEX = Regex("""\b(?:booklet\s*(?:no\.?|number)?|test\s*booklet\s*(?:no\.?|number)?)\s*[:\-]?\s*([0-9]{5,10})""", RegexOption.IGNORE_CASE)
    private val TITLE_EXPLICIT_REGEX = Regex("""\b(?:title|paper\s*title|exam\s*name)\s*:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val SUBJ_MATCH_REGEX = Regex("""\bsubject\s*:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val TOPIC_MATCH_REGEX = Regex("""\b(?:topic|विषय|unit|chapter)\s*:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val SET_MATCH_REGEX = Regex("""\b(?:set(?:\s*no\.?|\s*code)?|series)\s*[:\-]?\s*([A-Za-z0-9\-]+)""", RegexOption.IGNORE_CASE)
    private val ROLL_MATCH_REGEX = Regex("""\b(?:roll\s*(?:no\.?|number)?)\s*[:\-]?\s*([0-9]{6,12})""", RegexOption.IGNORE_CASE)
    private val TITLE_SECTION_HEADER_1_REGEX = Regex(
        """(questions?|answer|explanation|objective|mcq|instructions?|guidelines?|part\s*[A-Z0-9])""",
        RegexOption.IGNORE_CASE
    )
    private val TITLE_SECTION_HEADER_2_REGEX = Regex(
        """(?i)^\s*(questions?|answer|explanation|objective|instructions?|guidelines?|part\s*[A-Z0-9])\b"""
    )
    private val TITLE_KEYWORD_REGEX = Regex("""(?i)\b(paper|test|exam|quiz|series|set|mcqs?|engineering|physics|chemistry|biology|mathematics|history|geography)\b""")
    private val EXAM_MATCH_REGEX = Regex(
        """\b(UKSSSC|UKPSC|UPSC|SSC|BANK|RAILWAY|RRB|CTET|TET|NEET|JEE|CBSE|ICSE|SAT|ACT|GRE|GMAT|MCAT|LSAT|USMLE|NCLEX|IELTS|TOEFL|GCSE|A-LEVEL|IB|AP|JLPT|HSK|TOPIK)\b.*""",
        RegexOption.IGNORE_CASE
    )
    private val SUBJ_FROM_TITLE_REGEX = Regex("""(?i)\b(Civil Engineering|Mechanical Engineering|Electrical Engineering|Computer Science|Physics|Chemistry|Biology|Mathematics|History|Geography|Economics|Polity)\b""")
    private val TITLE_SET_MATCH_REGEX = Regex("""\b(?:Set|Series)\s*[\-:]?\s*([A-Za-z0-9\-]+)\b""", RegexOption.IGNORE_CASE)

    private val COMBINED_HEADING_REGEX = Regex(
        """(?:answer|उत्तर(?=[\s:\-–—\d\(\[]|$)|solution|हल).*(?:detailed\s*explanation|explanation|व्याख्या)|(?:detailed\s*explanation|explanation|व्याख्या).*(?:answer|उत्तर(?=[\s:\-–—\d\(\[]|$))""",
        RegexOption.IGNORE_CASE
    )
    private val PHASE_2_ANSWER_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:2|२|২|૨|II|ii|둘|이|two|second|दो|दूसरा|द्वितीय|두\s*번째|два|второй|二)\b.*(?:answer|key|उत्तर(?=[\s:\-–—\d\(\[]|कुंजी|तालिका|$)|कुंजी|तालिका|ответ|정답|답)""")
    private val PHASE_3_EXP_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:3|३|৩|૩|III|iii|셋|삼|three|third|तीन|तीसरा|तृतीय|세\s*번째|три|третий|三)\b.*(?:explanation|solut|व्याख्या|हल|пояснен|объяснен|해설|풀이)""")
    private val PHASE_2_EXP_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:2|२|২|૨|II|ii|둘|이|two|second|दो|दूसरा|द्वितीय|두\s*번째|два|второй|二)\b.*(?:explanation|solut|व्याख्या|हल|пояснен|объяснен|해설|풀이)""")
    private val PHASE_3_ANSWER_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:Phase|Part|Section|Stage|Step|Level|चरण|भाग|खण्ड|खंड|этап|часть|шаг|단계|단)\s*(?:3|३|৩|૩|III|iii|셋|삼|three|third|तीन|तीसरा|तृतीय|세\s*번째|три|третий|三)\b.*(?:answer|key|उत्तर(?=[\s:\-–—\d\(\[]|कुंजी|तालिका|$)|कुंजी|तालिका|ответ|정답|답)""")
    private val SINGLE_EXP_LINE_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:(?:detailed\s+)?(?:explanation|exp|solution)|व्याख्या|विस्तृत\s*व्याख्या|व्याख्यात्मक\s*हल|해설|풀이|解説|解析|Пояснение|Решение|Объяснение)\s*[:\-–—]\s*\S+.*""")
    private val QUESTION_NUMBERED_LINE_REGEX = Regex("""^\s*(?:\*\*|__)?\s*(?:Q(?:uestion)?\s*)?\d{1,4}\s*[\.\:\)]""")
    private val SINGLE_ANS_LINE_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:(?:correct\s+)?(?:answers?|ans)|उत्तर(?=[\s:\-–—\d\(\[]|$)|정답|正解|答案)\s*[:\-–—]?\s*[\(\[]?[A-Ea-e1-5कखगघङअबसदई१-५](?:\s*(?:[,;&/+]|\band\b)\s*[\(\[]?[A-Ea-e1-5][\)\]]?)*[\)\]]?(?:\s+[^\n]*)?$""")
    private val OPTIONS_AHEAD_REGEX = Regex("""^\s*[\(\[]?[A-Ea-e1-5][\)\]\.\-]\s+\S+""")
    private val TRAILING_START_PATTERN = Pattern.compile(
        """^\s*(?:\*\*|__)?\s*(?:(?:Q(?:uestion)?|MCQ[s]?|Explanation|Exp|Sol|Solution)\.?\s*(?:No\.?|#)?\s*)?\b1\b\s*(?:[\.\:\)\-–—―/\|]\s*)?(?:(?:Correct\s+(?:Answers?|Options?)|Answers?|Ans|उत्तर|Explanation|Exp|Solution|Sol)\b|[\(\[]?[A-Ea-e1-5](?:\s*,\s*[A-Ea-e1-5])*[\)\]]?(?:\s|$|[\.\:\)\-–—―/\|]))""",
        Pattern.CASE_INSENSITIVE
    )
    private val TABLE_ANSWER_HEADER_REGEX = Regex("""(?i)^\s*\|\s*(?:Question|Q\.?|#)?\s*\|\s*(?:Answer|Ans|Correct|Key)\b""")
    private val TABLE_ANSWER_ROW_REGEX = Regex("""(?i)^\s*\|\s*(?:Question\s*|Q\s*)?1\s*\|\s*[\(\[]?[A-E1-5]""")
    private val EXPLICIT_Q1_EXP_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:Question\s*|Q\s*)?1\s*[-–—:]\s*(?:Correct|Answer|Exp|Solution)\b""")

    private val EXPLICIT_QUESTION_MARKER_1_REGEX = Regex("""(?i)^\s*(?:#+\s*)?(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|सवाल|प्रश्नसंख्या|প্রশ্ন|கேள்வி|ప్రశ్న|문제|문|問|第\s*\d+\s*[問题문]|제\s*\d+\s*문|题|Вопрос|Задание|№|Задача|Problem|Item)(?:\b|[\d\p{Nd}\.\:\)])""")
    private val EXPLICIT_QUESTION_MARKER_2_REGEX = Regex("""^\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)\s*(?:(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|सवाल|प्रश्नसंख्या|প্রশ্ন|கேள்வி|ప్రశ్న|문제|문|問|第\s*\d+\s*[問题문]|제\s*\d+\s*문|题|Вопрос|Задание|№|Задача|Problem|Item)\.?\s*(?:No\.?|#)?\s*)?[\d\p{Nd}]{1,4}\s*[\.:\)]\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)""")
    private val STEM_NUMBER_STRIP_REGEX = Regex("""^\s*(?:#+\s*)?(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|Problem|Prob|Item)?\.?\s*(?:No\.?|#)?\s*[\(\[]?\d+[\)\]\.\:\-]?\s*""", RegexOption.IGNORE_CASE)
    private val PARTITION_TEXT_BEFORE_REGEX = Regex("""(?im)^\s*#+\s*(?:Phase|Part|Section|Stage|Chapter|Unit|Module|Questions?\s*[\d–\-]|Topic|Subject|Set|Series)\b|^\s*#(?:phase|part|section|stage)[a-zA-Z0-9_\-]*\b""")
    private val STATEMENT_LIST_ITEM_REGEX = Regex("""(?m)^\s*[1-3१-३]\s*[\.\:\)]""")
    private val STATEMENT_WORDS_REGEX = Regex("""(?i)\b(?:combination|statements?|कथन|following|codes?|कूट|pairs?|items?|above|given)\b""")
    private val WHICH_CORRECT_WORDS_REGEX = Regex("""(?i)\b(?:which|correct|true|false|सही|गलत)\b""")
    private val CLEAN_FIRST_PUNCT_REGEX = Regex("""^\s*[-–—:\.]\s*""")
    private val THREE_OR_MORE_SPACES_REGEX = Regex("""\s{3,}""")
    private val TABLE_COLUMN_WORDS_REGEX = Regex("""(?i)\b(?:column|list|सूची|स्तम्भ|association|hormone)\b""")
    private val TRAILING_QNUM_REGEX = Regex("""(?:\n|\s+)\d+[\.\:\)\-]?\s*$""")
    private val DIAGRAM_ATTACHMENT_REGEX = Regex("""(?i)(?:^\s*(?:diagram|image|figure|chart)\s*:\s*(.+)$|!\[(.*?)\]\((.*?)\)|\[(?:diagram|image|figure|chart)\s*:\s*(.+?)\])""", RegexOption.MULTILINE)
    private val FORMULA_ATTACHMENT_REGEX = Regex("""(?i)(?:^\s*(?:formula|equation|reaction)\s*:\s*(.+)$|\[(?:formula|equation)\s*:\s*(.+?)\]|\$\$(.+?)\$\$)""", RegexOption.MULTILINE)

    private val IS_OPTION_LINE_REGEX = Regex("""^\s*(?:\|\s*)?(?:[-*•]\s*)?(?:(?:\*\*)?(?:Option\s+|Opt\s+)?[a-eA-E1-5कखगघङअबसदई१-५i-vI-Vⅰ-ⅴⅠ-Ⅴ](?:\*\*)?[\.\:\)\-–—]|\([a-eA-E1-5कखगघङअबसदई१-५i-vI-Vⅰ-ⅴⅠ-Ⅴ]\)|\[[a-eA-E1-5कखगघङअबसदई१-५i-vI-Vⅰ-ⅴⅠ-Ⅴ]\]|[①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔ])""")
    private val IS_TABLE_PIPE_REGEX = Regex("""\s\|\s""")
    private val LINE_STARTS_HASH_REGEX = Regex("""^\s*#+""")
    private val LINE_IS_SECTION_REGEX = Regex("""(?i)^\s*(?:Part|Section|Claim|Task|Step|Phase|Stage|Level)\b""")
    private val ASSERTION_REASON_LABEL_REGEX = Regex("""(?i)\b(?:Assertion|Reason)\s*$""")
    private val STRUCTURAL_LABEL_REGEX = Regex("""(?i)(?:^|[\n\r;:\.!?])\s*(?:Assertion|Reason|Statement|Column|List|Group|Set|Table|Figure|Fig|Eq|Equation|Part|Section|Claim|Task|Step)\s*$""")
    private val ENDS_WITH_PUNCT_REGEX = Regex("""[“\"”’'!?.:;]\s*$""")
    private val PREPOSITION_ENDS_REGEX = Regex("""(?i)\b(?:of|in|to|for|with|by|at|from|is|are|was|were|and|or|not|the|an|a|than)\s*$""")
    private val DASH_PRE_REGEX = Regex("""\d\s*[-–—]\s*$""")
    private val DASH_POST_REGEX = Regex("""^\s*[-–—]\s*\d""")
    private val BARE_DIGIT_OPTION_REGEX = Regex("""^\s*(?:[-*•]\s*)?[1-5१-५][\.\)]""")
    private val HAS_LETTER_OPTIONS_REGEX = Regex("""(?m)^\s*(?:\([a-eA-E]\)|\[[a-eA-E]\]|[a-eA-E][\.\)])""")
    private val STATEMENT_QUESTION_PROMPT_REGEX = Regex("""(?i)\b(?:combination|statements?|कथन|following\s+(?:statements?|items?|codes?)|codes?|कूट|pairs?|items?|विचार|सुमेलित|निम्न)\b""")
    private val PROMPT_AFTER_REGEX = Regex("""(?i)\b(?:which\s+(?:of\s+the|statement|statements|option|combination)|select\s+the\s+correct|choose\s+the\s+correct|उपरोक्त\s+में\s+से\s+कौन)\b""")
    private val INLINE_DIVIDER_REGEX = Regex(
        """(?:\n|\s{2,})(?:correct\s+(?:answer|option)|answer\s*key|answer|ans|उत्तर|explanation|detailed\s+explanation|व्याख्या)\s*[:\-]""",
        RegexOption.IGNORE_CASE
    )
    private val PARTITION_DIVIDER_REGEX = Regex(
        """(?m)^\s*(?:#+\s*)?(?:Phase|Part|Section|Stage|Chapter|Unit|Module|Questions?\s*[\d–\-]|Topic|Subject|Set|Series|Mathematics|Physics|Chemistry|Biology|Engineering|General)\b.*$|^\s*#(?:phase|part|section|stage)[a-zA-Z0-9_\-]*\b.*$|^\s*###?\s*Final\s+revision\b.*$|^\s*(?:IMPORTANT\s+VERIFICATION\s+NOTE|Quality[- ]control\s+notes?|Preparation\s+advice)\b.*$""",
        RegexOption.IGNORE_CASE
    )
    private val OPT_INLINE_DIV_REGEX = Regex(
        """(?:\n|\s{2,})(?:\*\*|__)?(?:correct\s+(?:answer|option)|answer|ans|उत्तर|explanation|detailed\s+explanation|व्याख्या)\s*[:\-].*""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val CORRECTNESS_BADGE_REGEX = Regex("""(?i)\s*(?:\[\s*(?:correct|right(?:\s*answer)?)\s*\]|\(\s*(?:correct|right(?:\s*answer)?)\s*\)|\*\s*correct\s*\*|✓|✔)\s*$""")

    private val DECORATIVE_LINE_SEP_REGEX = Regex("""^\s*[-=_]{3,}\s*$""", RegexOption.MULTILINE)
    private val STRUCTURAL_PARTITION_HEADING_REGEX = Regex("""^(?:#+\s*)?(?:Phase|Part|Section|Stage|Chapter|Unit|Module|Questions?\s*[\d–\-]|Topic|Subject|Set|Series|Mathematics|Physics|Chemistry|Biology|Engineering|General)\b""", RegexOption.IGNORE_CASE)
    private val PHASE_TAG_HEADING_REGEX = Regex("""^#(?:phase|part|section|stage)[a-zA-Z0-9_\-]*\b""", RegexOption.IGNORE_CASE)
    private val NOTE_HEADING_REGEX = Regex("""^(?:#+\s*)?(?:Final\s+revision|IMPORTANT\s+VERIFICATION\s+NOTE|Preparation\s+advice|Quality[- ]control)\b""", RegexOption.IGNORE_CASE)
    private val TABLE_CELL_PIPE_REGEX = Regex("""^\s*\|\s*|\s*\|\s*$""")
    private val RECOVER_EMBEDDED_OPT_REGEX = Regex("""^\s*(?:[-*•]\s*)?(?:\*\*)?(?:Option\s+|Opt\s+)?[\(\[]?([A-Ea-e1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔ])[\)\]\.\:\-–—](?:\*\*)?\s*(.*)$""")
    private val RECOVER_PARTITION_REGEX = Regex("""(?i)^\s*(?:Part|Section|Claim|Task|Step|Phase)\b""")

    private val TABLE_CLEAN_NOTES_REGEX = Regex("""(?im)^\s*(?:###?\s*Final\s+revision|###?\s*IMPORTANT\s+VERIFICATION\s+NOTE|Quality[- ]control\s+notes?|Review\s+notes?|QC\s+notes?|Internal\s+check\b|Remarks?\b|Important\s+Notes?\b(?:\s*[:\-–—]))""")
    private val SUBPART_KEY_REGEX = Regex("""(?i)^\d+\s*[-–—]\s*[A-Za-z0-9ivIV]+$""")
    private val NOT_Q_ANS_REGEX = Regex("""(?i)^\s*Q(?:uestion)?\s+(?:Ans|Answer)""")
    private val TAB_SEPARATED_ANS_REGEX = Regex("""(?i)^\s*(?:(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|Problem|Item)\.?\s*(?:No\.?|#)?\s*)?(\d{1,4}|[\p{Nd}]{1,4})\s*[\t ]+([\(\[]?[ABCDE1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجде甲乙丙丁戊](?:\s*(?:[,;&/+]|\band\b)\s*[A-Ea-e])*[\)\]]?)\s*(?:[\t ]+(.*))?$""")
    private val MATH_EXP_REGEX = Regex("""^[\d\.\\\(\)\+\*\/].*""")
    private val EXPLICIT_KEYWORD_REGEX = Regex("""(?i)(?:Explanation|Exp|Solution|Sol|व्याख्या|हल|Question|Q|MCQ[s]?|Problem|Prob|Item|सवाल|उत्तर)""")
    private val IS_ANSWER_HEADER_REGEX = Regex("""^(?:\*+|_+)?\s*(?:Correct\s+(?:Answers?|Options?)|Answers?|Ans|उत्तर|Option|Opt)\b""", RegexOption.IGNORE_CASE)
    private val IS_STATEMENT_EVAL_REGEX = Regex("""^(?:\*+|_+)?\s*(?:Correct|Incorrect|True|False|Right|Wrong|सही|गलत)\s*[\.\*_\-–—:]""", RegexOption.IGNORE_CASE)
    private val EXPLICIT_CORRECT_MATCH_REGEX = Regex(
        """(?i)(?:^|\s|\n)(?:[-*•]\s*)?(?:Correct[\.:\-]?\s*([\(\[]?[ABCDE1-5](?:\s*(?:[,;&/+]|\band\b)\s*[ABCDE1-5])*[\)\]]?)|Option\s+([ABCDE1-5])\b\s+(?:is\s+)?correct\b|Option\s+([ABCDE1-5])\s*[-—:]?\s*(?:is\s+)?correct\b|([\(\[][ABCDE1-5](?:\s*(?:[,;&/+]|\band\b)\s*[ABCDE1-5])*[\)\]])\s*[-—:]?\s*(?:is|are\s+)?correct\b|\\boxed\{\s*(?:\\mathrm\{)?([ABCDE1-5](?:\s*,\s*[ABCDE1-5])*)\s*\}?|(?:[-*•]\s*)?[\(\[]?([A-Ea-e1-5])[\)\]]?\s*(?:[-—:]\s*)?(?:सही|सत्य|सटीक|옳음|정답|Правильно|Верно)\b)"""
    )
    private val HAS_OPTION_BREAKDOWN_REGEX = Regex("""(?m)(?:^\s*|\s{2,}|\n)(?:Correct[\.:\-]?\s*)?(?:[\(\[][bcdeBCDE1-5][\)\]]|[bcdeBCDE1-5][\.\:\)\-–—]\s+)""")
    private val STRIP_STANDALONE_ANS_LINE_REGEX = Regex(
        """^(?:[-–—―/\|\*•_]+\s*)?(?:\*\*|__)?\s*(?:correct\s+(?:answers?|options?)|answers?|ans|उत्तर|정답|답|正解|解答|正确答案|答案|Правильный\s*ответ|Ответ)\s*[:\-–—]?\s*(?:is|are\s+)?(?:options?\s*)?[\(\[]?[ABCDE1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔ](?:\s*(?:[,;&/+]|\band\b)\s*[\(\[]?[A-Ea-e1-5][\)\]]?)*[\)\]]?(?:\*\*)?\s*(?:\r?\n|$)""",
        RegexOption.IGNORE_CASE
    )
    private val OUTRO_CUTOFF_REGEX = Regex(
        """(?im)^\s*(?:#+\s*)?(?:How\s+to\s+use|Preparation\s+advice|Preparation\s+strategy|Study\s+tips?|Next\s+steps?|Instructions?\s+for|Important\s+notes?|Final\s+revision|All\s+questions\s+and\s+explanations\s+above|Summary\s+of|Scoring\s+guide|Evaluation\s+scheme)\b.*$"""
    )
    private val LEADING_ANS_MATCH_REGEX = Regex(
        """^(?:\*\*|__)?\s*(?:([\(\[][ABCDE1-5](?:\s*(?:[,;&/+]|\band\b)\s*[ABCDE1-5])*[\)\]])|([ABCDE](?:\s*(?:[,;&/+]|\band\b)\s*[ABCDE])+)\s*(?=[\.\:\-–—\)\r\n]|$)|([ABCDE1-5])\s*[\.\:\-–—\)](?!\w)|([ABCDE1-5])(?=\s*(?:\r?\n|$)))\s*(?:\*\*|__)?\s*""",
        RegexOption.IGNORE_CASE
    )
    private val HAS_SUBSEQUENT_PAIRS_REGEX = Regex("""\b\d{1,4}\s*[\:\-\.\/\\]\s*[\(\[]?[A-Ea-e1-5]""")
    private val BARE_ANS_MATCH_REGEX = Regex("""\b([ABCDE])\b""")
    private val EXP_SECTION_HEADER_REGEX = Regex("""^(?:#+\s*)?(?:SECTION|PART|PHASE)\s+[A-Z0-9]+.*$""", RegexOption.IGNORE_CASE)
    private val EXP_DUP_QUESTION_REGEX = Regex(
        """^\s*(?:question|प्रश्न)\s*[:\-]?\s*(?:\*\*|__)?.{0,250}?(?:\*\*|__)?\s*(?=(?:\b(?:correct|answer|ans)\b|व्याख्या|उत्तर))""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val LATEX_ANS_REGEX = Regex("""(?<!\w)(\d{1,4})\s*[\.\:\-\)]\s*\\?\s*(?:\\mathrm\{|\\mathbf\{)?\s*([A-Ea-e1-5](?:\s*,\s*[A-Ea-e1-5])*)\s*\}?""")
    private val SINGLE_LINE_ANS_MATCH_REGEX = Regex("""^(?:(?:\*+|__)?\s*(?:Correct\s+(?:Answers?|Options?)|Answers?|Ans|उत्तर)\s*[:\-]?\s*)?([\(\[]?[ABCDE1-5](?:\s*(?:[,;&/+]|\band\b)\s*[ABCDE1-5])*[\)\]]?)(?:\s*[\.:\-–—]\s*.*|\s*)$""", RegexOption.IGNORE_CASE)
    private val EXP_KEYWORD_CHECK_REGEX = Regex("""^(?:\*+\s*)?(?:answer\s*key|answers?|उत्तर)\s*[:\-]""", RegexOption.IGNORE_CASE)

    private val QUESTION_TYPE_HEADER_REGEX = Regex("""(?i)^(?:MSQ|Multi[- ]?Select|Multiple[- ]?Select(?:ion)?|Direct Conceptual|Statement[- ]Based|Assertion[-– ]Reason|Match the Following|Pair[- ]Based|Chronological Sequence|Process[/ ]Sequence|Multiple Statements|Numerical[/ ]Application|Case[- ]Based[/ ]Analytical)(?:\s+Questions?)?$""")
    private val QUESTION_TYPE_STRIP_REGEX = Regex("""(?i)\s*Questions?$""")
    private val MATCH_PAIR_1_REGEX = Regex("""\b1\s*[-–—:]\s*[A-E]\b""")
    private val MATCH_PAIR_2_REGEX = Regex("""\b[A-E]\s*[-–—:]\s*1\b""")
    private val NUMERICAL_EXP_1_REGEX = Regex("""\b\d+\s*×\s*10\b""")
    private val NUMERICAL_EXP_2_REGEX = Regex("""\bq²\b|\bp²\b|\b2pq\b""")
    private val NUMERICAL_EXP_3_REGEX = Regex("""\b\d+\.\d+\b""")

    private val MULTI_NEWLINE_REGEX = Regex("""\n{3,}""")
    private val CANONICAL_ANS_DELIM_REGEX = Regex("[,;\\s]+")
    private val CANONICAL_ANS_BRACKET_REGEX = Regex("""[\(\[]\s*([a-eA-E1-5कखगघङअबसदई१-५①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나да라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434]|i{1,4}|v|I{1,4}|V)\s*[\)\]]""")
    private val CANONICAL_ANS_CIRCLED_REGEX = Regex("""([①-⑤❶-❺⓵-⓹⒈-⒌Ⓐ-Ⓔⓐ-ⓔকখগঘঙઅબકડઈஅஆஇஈஉఅఆఇఈఉഎബിസിഡിഇأابجده甲乙丙丁戊가나да라마㈎㈏㈐㈑㈒アイウエオあいうえおА-Да-д\u0410-\u0414\u0430-\u0434कखगघङअबसदई१-५])""")
    private val CANONICAL_ANS_LETTER_REGEX = Regex("""\b([A-E])\b""", RegexOption.IGNORE_CASE)
    private val CANONICAL_ANS_DIGIT_REGEX = Regex("""\b([1-5])\b""")

    private val CLEAN_HASH_HEADING_REGEX = Regex("""^\s*#+\s*""")
    private val CLEAN_QUESTION_NUMBER_REGEX = Regex(
        """^\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*(?:(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|Problem|Prob|Item)\.?\s*(?:No\.?|#)?\s*)?(?:[\(\[]?\d+\s*[\)\]\.\:\-–—]|(?:Q(?:uestion)?|MCQ[s]?|प्रश्न|प्र|Problem|Prob|Item)\.?\s*(?:No\.?|#)?\s*\d+)\s*[\:\-\.–—]?\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)?\s*""",
        RegexOption.IGNORE_CASE
    )
    private val CLEAN_MARKDOWN_ARTIFACTS_REGEX = Regex("""^\s*(?:\*\*|__|\\[*]\\[*]|\\_\\_|\\\*|\\_|\*|_)+\s*""")
    private val CLEAN_LEADING_PUNCT_REGEX = Regex("""^\s*[-–—:]\s*""")
    private val CLEAN_SECTION_HEADER_REGEX = Regex("""^\s*(?:SECTION|PART|UNIT|CHAPTER)\s*[-:]?\s*[A-Z0-9]+(?:\s*[-:]\s*[^:\n]+)?\s*[:\-\.]?\s*""", RegexOption.IGNORE_CASE)
    private val CLEAN_CATEGORY_LABEL_REGEX = Regex("""^\s*(?:Multiple Choice Questions?|Objective Type Questions?|MCQs?)\s*[:\-\.]?\s*""", RegexOption.IGNORE_CASE)
    private val CLEAN_PROMPT_ECHO_REGEX = Regex("""^\s*Here is question\s*\d*\s*[:\-]?\s*""", RegexOption.IGNORE_CASE)
    private val CLEAN_BRACKET_MARKS_REGEX = Regex("""\[\s*(?:Marks?|Points?|Difficulty|Taxonomy|Topic)\s*:[^\]]+\]""", RegexOption.IGNORE_CASE)
    private val CLEAN_PAREN_MARKS_REGEX = Regex("""\(\s*(?:Marks?|Points?|Difficulty)\s*:[^\)]+\)""", RegexOption.IGNORE_CASE)
    private val CLEAN_NUM_MARKS_BRACKET_REGEX = Regex("""\[\s*\d+\s*Marks?\s*\]""", RegexOption.IGNORE_CASE)
    private val CLEAN_NUM_MARKS_PAREN_REGEX = Regex("""\(\s*\d+\s*Marks?\s*\)""", RegexOption.IGNORE_CASE)
    private val CLEAN_ASSERTION_REASON_SEP_REGEX = Regex("""(?i)(?<=[^\n])\s*(?:\*\*)?\s*(Reason\s*(?:\([R]\)|:))\s*(?:\*\*)?""")

    private val STRIP_MD_HEADING_REGEX = Regex("""^\s*#+\s+(?=(?:Phase|Part|Section|Stage|Chapter|Unit|Module|Questions?|Topic|Subject|Set|Series)\b)""", RegexOption.IGNORE_CASE)
    private val STRIP_ESCAPED_BOLD_REGEX = Regex("""\\[*]\\[*](.*?)\\[*]\\[*]""")
    private val STRIP_BOLD_REGEX = Regex("""\*\*(.*?)\*\*""")
    private val STRIP_ESCAPED_ITALIC_REGEX = Regex("""(?<!\\)\\[*]([^*\n]+?)\\[*]""")
    private val STRIP_ESCAPED_UNDERLINE_REGEX = Regex("""\\_\\_(.*?)\\_\\_""")
    private val STRIP_UNDERLINE_REGEX = Regex("""(?<!_)__([^\s_](?:[\s\S]*?[^\s_])?)__(?!_)""")
    private val STRIP_CODE_BACKTICKS_REGEX = Regex("""`([^`]*)`""")
    private val MULTI_SPACE_REGEX = Regex("""[ ]{2,}""")

    fun parse(rawText: String): QuestionPaper {
        val sanitizedRaw = sanitizePastedText(rawText)
        val cleanInput = sanitizedRaw.trim()
        if (cleanInput.isEmpty()) {
            return QuestionPaper(
                metadata = PaperMetadata(),
                questions = emptyList(),
                rawText = ""
            )
        }

        // 1. Explicit / Auto JSON format detection
        val preCleaned = ExamJsonHelper.cleanJsonString(cleanInput)
        val isLikelyJson = cleanInput.startsWith("```json") ||
                preCleaned.startsWith("{") ||
                preCleaned.startsWith("[")
        if (isLikelyJson) {
            try {
                val jsonPaper = ExamJsonHelper.fromJson(preCleaned)
                if (jsonPaper.questions.isNotEmpty()) {
                    return jsonPaper.copy(rawText = rawText)
                }
            } catch (_: Exception) {
                // If JSON parsing fails, fall through to table or natural text parser
            }
        }

        // 2. Markdown Table / CSV format detection
        val tableParsed = parseTableOrCsv(cleanInput)
        if (tableParsed != null && tableParsed.questions.isNotEmpty()) {
            return tableParsed.copy(rawText = rawText)
        }

        val metadata = extractMetadata(cleanInput)
        val (questionSection, answerSection, explanationSection) = findSections(cleanInput)

        val rawQuestions = parseQuestions(separateMergedQuestions(questionSection))
        
        // Parse answers, explanations, and question types
        val (ansFromAnswerSec, expFromAnswerSec, typesFromAnswerSec) = parseAnswersAndExplanations(answerSection)
        val (ansFromExpSec, expFromExpSec, typesFromExpSec) = parseAnswersAndExplanations(explanationSection)

        val allAnswers = mutableMapOf<Int, String>()
        allAnswers.putAll(ansFromExpSec)
        allAnswers.putAll(ansFromAnswerSec) // Explicit Answer Key section takes precedence over inferred explanations!

        val allExplanations = mutableMapOf<Int, String>()
        allExplanations.putAll(expFromAnswerSec)
        allExplanations.putAll(expFromExpSec)

        val allTypes = mutableMapOf<Int, String>()
        allTypes.putAll(typesFromAnswerSec)
        allTypes.putAll(typesFromExpSec)

        if (allExplanations.isEmpty() && questionSection.isNotBlank()) {
            val (ansFromQSec, expFromQSec, typesFromQSec) = parseAnswersAndExplanations(questionSection)
            if (expFromQSec.isNotEmpty()) {
                allExplanations.putAll(expFromQSec)
                if (allAnswers.isEmpty()) {
                    allAnswers.putAll(ansFromQSec)
                }
                if (allTypes.isEmpty()) {
                    allTypes.putAll(typesFromQSec)
                }
            }
        }

        val mergedQuestions = rawQuestions.map { q ->
            val rawCorrect = allAnswers[q.num] ?: q.correctAnswer
            val correct = rawCorrect?.let { AnswerKeyMatcher.normalizeKey(it).ifBlank { it } }
            val exp = allExplanations[q.num] ?: q.explanation
            val explicitType = q.questionType ?: allTypes[q.num]
            val isMsq = AnswerKeyMatcher.parseSelectedLetters(correct).size >= 2 ||
                AnswerKeyMatcher.isExplicitMsqType(explicitType) ||
                AnswerKeyMatcher.hasExplicitMsqStemCue(q.question)
            val qType = when {
                isMsq && explicitType.isNullOrBlank() -> "MSQ"
                else -> explicitType ?: inferQuestionType(q.question, q.options)
            }
            q.copy(
                correctAnswer = correct,
                explanation = exp,
                questionType = qType
            )
        }

        val quickCount = mergedQuestions.count { it.correctAnswer != null }
        val expCount = mergedQuestions.count { !it.explanation.isNullOrBlank() }

        return QuestionPaper(
            metadata = metadata,
            questions = mergedQuestions,
            quickAnswersCount = quickCount,
            explanationsCount = expCount,
            rawText = rawText
        )
    }

    /**
     * Sanitizes raw pasted text by stripping Markdown code fences, system prompt markers,
     * and extraneous conversational introductory filler.
     */
    fun sanitizePastedText(raw: String): String {
        var text = raw.replace("\r", "\n")
        // Remove markdown code fences ```markdown / ```text / ```
        text = text.replace(Regex("""^```[a-zA-Z0-9_-]*\s*""", RegexOption.MULTILINE), "")
        text = text.replace(Regex("""^```\s*$""", RegexOption.MULTILINE), "")

        // Normalize escaped markdown asterisks/underscores (\*\*Q1.\*\* -> **Q1.**, \*(A)\* -> *(A)*)
        text = text.replace(Regex("""\\\*\\\*"""), "**")
        text = text.replace(Regex("""\\_\\_"""), "__")
        text = text.replace(Regex("""(?m)^(\s*)\\\*"""), "$1*")
        text = text.replace(Regex("""\\\*(?=\s*[\(\[]?[A-Ea-e1-5क-ङ][\)\]\.\:\-])"""), "*")
        text = text.replace(Regex("""(?<=[\(\[]?[A-Ea-e1-5क-ङ][\)\]\.\:\-])\s*\\\*"""), "*")

        // Escaped brackets and parentheses (\(A\), \[\boxed{...}\]) are preserved for LaTeX math integrity

        // Normalize escaped dots after numbers: 1\. B -> 1. B, 100\. -> 100.
        text = text.replace(Regex("""(?<=\d)\\\."""), ".")

        // Normalize stray series commas followed by standalone backslashes: e.g. "AZ,\\ BY", "7,\\ 15", "DW,\\ ?" -> "AZ, BY", "7, 15", "DW, ?"
        text = text.replace(Regex("""(?<!\\),\s*\\+(?![a-zA-Z])\s*"""), ", ")

        // Normalize slashed or backslashed numbering: 1/. -> 1. or 1/ -> 1. or 1\ -> 1.
        text = text.replace(Regex("""(?<=\b\d{1,4})\s*[\/\\]\s*[\.]?(?=\s+\S)"""), ".")
        
        val lines = text.lines()
        val cleanedLines = mutableListOf<String>()
        var foundRealContent = false

        for (line in lines) {
            val trimmed = line.trim()
            if (!foundRealContent) {
                if (isPromptOrInstruction(trimmed)) {
                    continue // Skip prompt instructions or conversation intro before questions/title
                }
                if (trimmed.isNotEmpty()) {
                    foundRealContent = true
                }
            }
            cleanedLines.add(line)
        }

        return cleanedLines.joinToString("\n")
    }

    /**
     * Identifies prompt generation templates, system instructions, and LLM filler.
     */
    fun isPromptOrInstruction(line: String): Boolean {
        val l = line.trim()
        if (l.isEmpty()) return false
        // Common AI prompt instructions and conversational intros
        if (Regex("""(?i)^\s*(?:Act as|You are a|Generate|Create\s+\[|Create\s+\d+|Please provide|Here (?:is|are)|Below (?:is|are)|Sure|Certainly|Hope this helps|I have created|In this test|This test contains).*""").matches(l)) return true
        if (Regex("""(?i)^\s*(?:System\s*Prompt|User\s*Prompt|Your\s*Prompt|Prompt|Feedback|Notes?|Review|Instructions?|Guidelines?|Rules?|Format(?:\s*Requirements)?)\s*:.*""").matches(l)) return true
        if (Regex("""(?i)^\s*(?:Quality & Format Guidelines|Questions numbered|Options arranged|Provide all questions|Compact 2-column|Based on new syllabus).*""").matches(l)) return true
        if (Regex("""(?i)^\s*(?:Language|Examination\s*Name|MCQ\s*Count|Syllabus\s*Specification|Topic\s*Name)\s*:.*""").matches(l)) return true
        if (Regex("""(?i)^\s*\[.*?(?:mcq|topic|language|examination|syllabus|insert).*?\]\s*$""").matches(l)) return true
        return false
    }

    fun extractMetadata(rawText: String): PaperMetadata {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var title = ""
        var subject = ""
        var topic = ""
        var setNumber = ""
        var exam = ""
        var rollNumber = ""
        var bookletNumber = ""

        val scanLimit = minOf(35, lines.size)
        for (i in 0 until scanLimit) {
            val line = lines[i]
            if (isPromptOrInstruction(line)) continue

            val clean = stripMarkdown(line)

            val titleExplicit = TITLE_EXPLICIT_REGEX.find(clean)
            if (titleExplicit != null && title.isEmpty()) {
                val cand = titleExplicit.groupValues[1].trim()
                if (!isPromptOrInstruction(cand)) {
                    title = cand
                }
                continue
            }

            val subjMatch = SUBJ_MATCH_REGEX.find(clean)
            if (subjMatch != null && subject.isEmpty()) {
                val cand = subjMatch.groupValues[1].trim()
                if (!isPromptOrInstruction(cand)) {
                    subject = cand
                }
                continue
            }

            val topicMatch = TOPIC_MATCH_REGEX.find(clean)
            if (topicMatch != null && topic.isEmpty()) {
                val cand = topicMatch.groupValues[1].trim()
                if (!isPromptOrInstruction(cand)) {
                    topic = cand
                }
                continue
            }

            val setMatch = SET_MATCH_REGEX.find(clean)
            if (setMatch != null && setNumber.isEmpty()) {
                val foundSet = setMatch.groupValues[1].trim()
                setNumber = if (foundSet.all { it.isDigit() }) {
                    val n = foundSet.toIntOrNull() ?: 1
                    String.format(java.util.Locale.US, "%02d", n)
                } else if (!foundSet.startsWith("Set", ignoreCase = true)) {
                    "Set $foundSet"
                } else {
                    foundSet
                }
                continue
            }

            val rollMatch = ROLL_MATCH_REGEX.find(clean)
            if (rollMatch != null && rollNumber.isEmpty()) {
                rollNumber = rollMatch.groupValues[1].trim()
                continue
            }

            val bookletMatch = BOOKLET_MATCH_REGEX.find(clean)
            if (bookletMatch != null && bookletNumber.isEmpty()) {
                bookletNumber = bookletMatch.groupValues[1].trim()
                continue
            }

            if (title.isEmpty() && line.startsWith("#")) {
                val candidate = line.replace(CLEAN_HASH_HEADING_REGEX, "").trim()
                val isSectionHeader = TITLE_SECTION_HEADER_1_REGEX.containsMatchIn(candidate)
                if (!isSectionHeader && !isPromptOrInstruction(candidate) && candidate.length in 3..80) {
                    title = candidate
                }
            } else if (title.isEmpty() && !clean.startsWith("(") && !QUESTION_START_REGEX.matcher(clean).matches()) {
                val isSectionHeader = TITLE_SECTION_HEADER_2_REGEX.containsMatchIn(clean)
                if (!isSectionHeader && !isPromptOrInstruction(clean) && clean.length in 4..90 && !clean.contains("|")) {
                    if (TITLE_KEYWORD_REGEX.containsMatchIn(clean)) {
                        title = clean
                    }
                }
            }

            if (exam.isEmpty()) {
                val examMatch = EXAM_MATCH_REGEX.find(clean)
                if (examMatch != null && !isPromptOrInstruction(examMatch.value)) {
                    exam = examMatch.value.trim()
                }
            }
        }

        if (title.isEmpty()) {
            title = if (topic.isNotEmpty()) "$topic Practice Set" else "MCQ Practice Set"
        }

        if (subject.isEmpty()) {
            val subjFromTitle = SUBJ_FROM_TITLE_REGEX.find(title)
            subject = subjFromTitle?.value ?: if (topic.isNotEmpty()) topic else "General Studies"
        }

        if (setNumber.isEmpty()) {
            // Check if title mentions Set A/B/C/etc. or numeric set
            val titleSetMatch = TITLE_SET_MATCH_REGEX.find(title)
            if (titleSetMatch != null) {
                val rawVal = titleSetMatch.groupValues[1].trim()
                setNumber = if (rawVal.all { it.isDigit() }) {
                    val n = rawVal.toIntOrNull() ?: 1
                    String.format(java.util.Locale.US, "%02d", n)
                } else if (!rawVal.startsWith("Set", ignoreCase = true)) {
                    "Set $rawVal"
                } else {
                    rawVal
                }
            } else {
                setNumber = "01"
            }
        }

        val meta = PaperMetadata(
            title = title,
            subject = subject,
            topic = topic,
            setNumber = setNumber,
            exam = exam
        )
        return if (rollNumber.isNotBlank() || bookletNumber.isNotBlank()) {
            meta.copy(
                rollNumber = if (rollNumber.isNotBlank()) rollNumber else meta.rollNumber,
                bookletNumber = if (bookletNumber.isNotBlank()) bookletNumber else meta.bookletNumber
            )
        } else {
            meta
        }
    }

    fun findSections(rawText: String): Triple<String, String, String> {
        val lines = rawText.lines()
        var answerStart: Int? = null
        var explanationStart: Int? = null

        val hasAnyQuestions = lines.any { line ->
            val clean = stripMarkdown(line).trim()
            QUESTION_START_REGEX.matcher(clean).matches()
        }
        val firstQuestionLine = if (hasAnyQuestions) {
            lines.indexOfFirst { line ->
                val clean = stripMarkdown(line).trim()
                QUESTION_START_REGEX.matcher(clean).matches()
            }.coerceAtLeast(0)
        } else {
            0
        }

        for (i in lines.indices) {
            val cleanLine = stripMarkdown(lines[i]).trim()
            if (cleanLine.isBlank()) continue

            // If questions exist in document, do not trigger answer or explanation section before questions start
            if (hasAnyQuestions && i <= firstQuestionLine) continue

            if (COMBINED_HEADING_REGEX.containsMatchIn(cleanLine)) {
                if (answerStart == null) answerStart = i
                if (explanationStart == null) explanationStart = i
                continue
            }

            val isPhase2Answer = PHASE_2_ANSWER_REGEX.containsMatchIn(cleanLine)
            val isPhase3Exp = PHASE_3_EXP_REGEX.containsMatchIn(cleanLine)

            val isPhase2Exp = PHASE_2_EXP_REGEX.containsMatchIn(cleanLine)
            val isPhase3Answer = PHASE_3_ANSWER_REGEX.containsMatchIn(cleanLine)

            if (isPhase2Answer && answerStart == null) {
                answerStart = i
            } else if (isPhase3Exp && explanationStart == null) {
                explanationStart = i
            } else if (isPhase2Exp && explanationStart == null) {
                explanationStart = i
            } else if (isPhase3Answer && answerStart == null) {
                answerStart = i
            } else if (explanationStart == null && EXPLANATION_HEADING_REGEX.matcher(cleanLine).matches()) {
                val isSingleExpLine = SINGLE_EXP_LINE_REGEX.matches(cleanLine)
                val isQuestionNumbered = QUESTION_NUMBERED_LINE_REGEX.containsMatchIn(cleanLine)
                if (!isSingleExpLine && !isQuestionNumbered && !cleanLine.endsWith("?")) {
                    explanationStart = i
                }
            } else if (answerStart == null && ANSWER_HEADING_REGEX.matcher(cleanLine).matches()) {
                val isSingleAnsLine = SINGLE_ANS_LINE_REGEX.matches(cleanLine)
                val isQuestionNumbered = QUESTION_NUMBERED_LINE_REGEX.containsMatchIn(cleanLine)
                if (!isSingleAnsLine && !isQuestionNumbered && !cleanLine.endsWith("?")) {
                    answerStart = i
                }
            }
        }

        // Fallback: If no explicit heading found, check for a trailing answers/explanations sequence or table
        if (answerStart == null || explanationStart == null) {
            val searchStart = if (hasAnyQuestions) maxOf(4, firstQuestionLine + 1) else 4
            for (i in searchStart until lines.size) {
                val lineTrimmed = lines[i].trim()
                if (lineTrimmed.isBlank()) continue

                // Check for table answer start if answerStart is not yet set
                if (answerStart == null && lineTrimmed.startsWith("|")) {
                    if (TABLE_ANSWER_HEADER_REGEX.containsMatchIn(lineTrimmed) || TABLE_ANSWER_ROW_REGEX.containsMatchIn(lineTrimmed)) {
                        answerStart = i
                        continue
                    }
                }

                // Check for explanation start if answerStart already found
                if (explanationStart == null && answerStart != null && i > answerStart) {
                    if (EXPLICIT_Q1_EXP_REGEX.containsMatchIn(lineTrimmed) || EXPLANATION_HEADING_REGEX.matcher(lineTrimmed).matches()) {
                        explanationStart = i
                        break
                    }
                }

                val hasOptionsAhead = (i until minOf(lines.size, i + 8)).any { idx ->
                    OPTIONS_AHEAD_REGEX.containsMatchIn(lines[idx].trim())
                }

                if (answerStart == null && explanationStart == null && !lineTrimmed.contains("?") && !hasOptionsAhead && TRAILING_START_PATTERN.matcher(lineTrimmed).find()) {
                    answerStart = i - 1 // Include potential subheader or split from here
                    explanationStart = i - 1
                    break
                }
            }
        }

        val starts = listOfNotNull(answerStart, explanationStart)
        val firstSection = if (starts.isNotEmpty()) starts.minOrNull() ?: lines.size else lines.size

        val questionText = lines.take(firstSection).joinToString("\n")

        val isExpHeading = explanationStart?.let { idx ->
            val l = stripMarkdown(lines[idx]).trim()
            EXPLANATION_HEADING_REGEX.matcher(l).matches() ||
            PHASE_3_EXP_REGEX.containsMatchIn(l) ||
            PHASE_2_EXP_REGEX.containsMatchIn(l) ||
            COMBINED_HEADING_REGEX.containsMatchIn(l)
        } ?: false
        val expSliceStart = when {
            explanationStart == null -> 0
            isExpHeading -> explanationStart + 1
            else -> explanationStart
        }

        val (answerText, explanationText) = if (answerStart != null && explanationStart != null) {
            if (answerStart == explanationStart) {
                // Combined Answers & Explanations section
                val combined = lines.subList(answerStart + 1, lines.size).joinToString("\n")
                combined to combined
            } else if (answerStart < explanationStart) {
                // Phase 2: Answers, Phase 3: Explanations
                val ans = lines.subList(answerStart + 1, explanationStart).joinToString("\n")
                val exp = lines.subList(expSliceStart, lines.size).joinToString("\n")
                ans to exp
            } else {
                // Phase 2: Explanations, Phase 3: Answers
                val exp = lines.subList(expSliceStart, answerStart).joinToString("\n")
                val ans = lines.subList(answerStart + 1, lines.size).joinToString("\n")
                ans to exp
            }
        } else if (answerStart != null) {
            lines.subList(answerStart + 1, lines.size).joinToString("\n") to ""
        } else if (explanationStart != null) {
            "" to lines.subList(expSliceStart, lines.size).joinToString("\n")
        } else {
            "" to ""
        }

        return Triple(questionText, answerText, explanationText)
    }

    private fun isExplicitQuestionMarker(line: String): Boolean {
        val trimmed = line.trim()
        return trimmed.startsWith("#") ||
                EXPLICIT_QUESTION_MARKER_1_REGEX.containsMatchIn(trimmed) ||
                EXPLICIT_QUESTION_MARKER_2_REGEX.containsMatchIn(trimmed)
    }

    private fun parseQuestions(questionText: String): List<McqQuestion> {
        val lines = questionText.lines()
        val allStarts = mutableListOf<Triple<Int, Int, String>>() // lineIndex, number, firstLineText

        for (i in lines.indices) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            // If the line is purely an option sequence (e.g. starts with (1) or (a) with no question header before it), skip it
            val optPair = extractOptionsFromBlock(line)
            if (optPair != null) {
                val textBeforeOpt = line.substring(0, optPair.second).trim()
                val stemWords = textBeforeOpt.replace(
                    STEM_NUMBER_STRIP_REGEX,
                    ""
                ).trim()
                if (textBeforeOpt.isEmpty() || stemWords.isEmpty() || !QUESTION_START_REGEX.matcher(textBeforeOpt).matches()) {
                    continue
                }
            }
            val matcher = QUESTION_START_REGEX.matcher(lines[i])
            if (matcher.matches()) {
                val num = (1 until matcher.groupCount()).firstNotNullOfOrNull { idx ->
                    matcher.group(idx)?.takeIf { it.isNotBlank() }?.let { parseLocalizedInt(it) }
                }
                val text = matcher.group(matcher.groupCount())?.trim() ?: ""
                if (num != null && !isPromptOrInstruction(text)) {
                    allStarts.add(Triple(i, num, text))
                }
            }
        }

        // Identify real question boundaries without merging adjacent questions.
        val explicitStarts = allStarts.filter { isExplicitQuestionMarker(lines[it.first]) }

        val effectiveStarts = if (explicitStarts.isNotEmpty()) {
            val firstExplicitIdx = allStarts.indexOfFirst { isExplicitQuestionMarker(lines[it.first]) }
            val startsList = mutableListOf<Triple<Int, Int, String>>()
            if (firstExplicitIdx > 0 && allStarts[0].second == 1) {
                startsList.add(allStarts[0])
            }
            startsList.addAll(explicitStarts)

            // Also include candidate questions that follow a structural partition header and have options
            for (cand in allStarts) {
                if (startsList.any { it.first == cand.first }) continue
                val textBefore = lines.subList(0, cand.first).takeLast(10).joinToString("\n")
                val followsPartition = PARTITION_TEXT_BEFORE_REGEX.containsMatchIn(textBefore)
                if (followsPartition) {
                    val nextStart = allStarts.firstOrNull { it.first > cand.first }?.first ?: lines.size
                    val block = lines.subList(cand.first, nextStart).joinToString("\n")
                    if (extractOptionsFromBlock(block) != null || recoverEmbeddedOptions(block) != null) {
                        startsList.add(cand)
                    }
                }
            }
            startsList.sortedBy { it.first }
        } else {
            allStarts
        }

        val starts = if (effectiveStarts.size <= 1) {
            effectiveStarts
        } else {
            val filtered = mutableListOf<Triple<Int, Int, String>>()

            for (i in effectiveStarts.indices) {
                val candidate = effectiveStarts[i]
                if (filtered.isEmpty()) {
                    filtered.add(candidate)
                    continue
                }

                val previous = filtered.last()
                val previousStart = previous.first
                val candidateStart = candidate.first
                val candidateLine = lines[candidateStart].trim()

                // Check 1: Explicit question marker (e.g. Q1, **Q1**, Question 1, MCQ 1, प्रश्न 1, or header #)
                val isExplicitHeader = isExplicitQuestionMarker(candidateLine)

                // Outlier lookahead check: if candidate number jumps ahead (e.g. 2 to 4), check if a closer sequential candidate exists immediately ahead (e.g. 3)
                if (candidate.second > previous.second + 1 && !isExplicitHeader) {
                    val hasCloserAhead = (i + 1 until minOf(effectiveStarts.size, i + 5)).any { aheadIdx ->
                        val aheadNum = effectiveStarts[aheadIdx].second
                        aheadNum > previous.second && aheadNum < candidate.second
                    }
                    if (hasCloserAhead) {
                        continue
                    }
                }

                // Verify candidate has non-empty stem text before its options
                val nextCandidateStart = if (i + 1 < effectiveStarts.size) effectiveStarts[i + 1].first else lines.size
                val candidateBlock = lines.subList(candidateStart, nextCandidateStart).joinToString("\n")
                val candidateOptPair = extractOptionsFromBlock(candidateBlock) ?: recoverEmbeddedOptions(candidateBlock)
                val stemBeforeOpt = if (candidateOptPair != null) candidateBlock.substring(0, candidateOptPair.second) else candidateBlock
                if (cleanQuestionNumbered(stemBeforeOpt).trim().isEmpty()) {
                    // Entire block before options is empty or just a number with no stem words
                    continue
                }

                // Check 2: Examine previous question block text for options
                val previousBlock = lines.subList(previousStart, candidateStart).joinToString("\n")
                val prevHasOptions = extractOptionsFromBlock(previousBlock) != null

                // If both previous and candidate are explicit headers for the same question number (e.g. "MCQ 1" followed by "Question 1"), collapse them
                if (isExplicitHeader && candidate.second == previous.second && !prevHasOptions) {
                    filtered[filtered.size - 1] = candidate
                    continue
                }

                // If candidate is a continuation item in a numbered statement list (1., 2., 3.) before options are provided
                val isItemInList = (candidate.second in 2..9 && STATEMENT_LIST_ITEM_REGEX.containsMatchIn(previousBlock) && !prevHasOptions)
                if (isItemInList && !isExplicitHeader) {
                    continue
                }

                // If not an explicit header, a new question number must be strictly greater than the previous question number
                // UNLESS a structural partition / phase header intervened between previous and candidate
                val hasPartitionHeader = PARTITION_TEXT_BEFORE_REGEX.containsMatchIn(previousBlock)

                if (!isExplicitHeader && !hasPartitionHeader && candidate.second <= previous.second) {
                    continue
                }

                if (isExplicitHeader || prevHasOptions) {
                    filtered.add(candidate)
                    continue
                }

                // Check 3: Check candidate's own block text for options
                val candidateHasOptions = candidateOptPair != null

                val isInsideStatementQuestion = (STATEMENT_WORDS_REGEX.containsMatchIn(previousBlock) ||
                        STATEMENT_LIST_ITEM_REGEX.containsMatchIn(previousBlock)) &&
                        !WHICH_CORRECT_WORDS_REGEX.containsMatchIn(candidateLine)

                if (candidateHasOptions && !isInsideStatementQuestion) {
                    filtered.add(candidate)
                }
            }

            if (filtered.isNotEmpty()) filtered else effectiveStarts
        }

        val questions = mutableListOf<McqQuestion>()

        for (idx in starts.indices) {
            val (lineNo, number, firstText) = starts[idx]
            val endLine = if (idx + 1 < starts.size) starts[idx + 1].first else lines.size
            val blockLines = lines.subList(lineNo, endLine)

            var detectedType: String? = null
            val remainingLines = blockLines.drop(1)
            val cleanFirst = firstText.replace(CLEAN_FIRST_PUNCT_REGEX, "").trim()
            val isHeaderType = isQuestionTypeHeader(firstText) || isQuestionTypeHeader(cleanFirst)
            val hasTableOrTab = cleanFirst.contains("\t") || cleanFirst.contains("|") || cleanFirst.contains(THREE_OR_MORE_SPACES_REGEX) ||
                    TABLE_COLUMN_WORDS_REGEX.containsMatchIn(cleanFirst)
            val blockWithoutFirst = remainingLines.joinToString("\n")
            val optsWithoutFirst = extractOptionsFromBlock(blockWithoutFirst) ?: recoverEmbeddedOptions(blockWithoutFirst)
            val stemWithoutFirst = if (optsWithoutFirst != null) blockWithoutFirst.substring(0, optsWithoutFirst.second).trim() else blockWithoutFirst.trim()
            val hasSubsequentStem = stemWithoutFirst.isNotBlank() && cleanQuestionNumbered(stemWithoutFirst).isNotBlank()
            val isTopicHeader = !isHeaderType && !hasTableOrTab && cleanFirst.isNotBlank() && cleanFirst.length in 3..60 && !cleanFirst.endsWith("?") && !cleanFirst.contains("?") && hasSubsequentStem

            if (isHeaderType) {
                detectedType = normalizeQuestionType(if (isQuestionTypeHeader(cleanFirst)) cleanFirst else firstText)
            } else if (isTopicHeader) {
                detectedType = cleanFirst
            }

            val block = if (isHeaderType || isTopicHeader) {
                remainingLines.joinToString("\n")
            } else {
                listOf(firstText).plus(remainingLines).joinToString("\n")
            }

            val optionsPair = extractOptionsFromBlock(block) ?: recoverEmbeddedOptions(block)
            val options = optionsPair?.first ?: QuestionOptions()
            val optAStart = optionsPair?.second ?: block.length

            var rawQText = block.substring(0, optAStart)
            rawQText = rawQText.replace(TRAILING_QNUM_REGEX, "\n").trim()
            val qText = cleanQuestionNumbered(rawQText)

            // Also check for inline answer/explanation in block (support both Answer -> Explanation and Explanation -> Answer)
            var inlineAns: String? = null
            var inlineExp: String? = null
            val inlineAnsMatch = ANSWER_LABEL_REGEX.matcher(block)
            val inlineExpMatch = EXPLANATION_LABEL_REGEX.matcher(block)

            val hasAns = inlineAnsMatch.find()
            val hasExp = inlineExpMatch.find()

            if (hasAns && hasExp) {
                val ansStart = inlineAnsMatch.start()
                val ansEnd = inlineAnsMatch.end()
                val expStart = inlineExpMatch.start()
                val expEnd = inlineExpMatch.end()

                val rawGroup = inlineAnsMatch.group(1)
                inlineAns = canonicalAnswer(rawGroup) ?: rawGroup?.uppercase()

                if (ansStart < expStart) {
                    // Order 1: Answer Key then Explanation
                    inlineExp = normalizeSpace(block.substring(expEnd))
                } else {
                    // Order 2: Explanation then Answer Key
                    inlineExp = normalizeSpace(block.substring(expEnd, ansStart))
                }
            } else if (hasAns) {
                val rawGroup = inlineAnsMatch.group(1)
                inlineAns = canonicalAnswer(rawGroup) ?: rawGroup?.uppercase()
            } else if (hasExp) {
                val expEnd = inlineExpMatch.end()
                inlineExp = normalizeSpace(block.substring(expEnd))
            }

            // Extract Diagram / Chart and Formula attachments from question block
            var parsedDiagramUrl: String? = null
            var parsedDiagramLabel: String? = null
            var parsedFormula: String? = null

            val diagramMatch = DIAGRAM_ATTACHMENT_REGEX.find(rawQText)
            if (diagramMatch != null) {
                if (diagramMatch.groupValues[1].isNotBlank()) {
                    val rawVal = diagramMatch.groupValues[1].trim()
                    if (rawVal.contains("|")) {
                        val parts = rawVal.split("|", limit = 2)
                        parsedDiagramLabel = parts[0].trim()
                        parsedDiagramUrl = parts[1].trim()
                    } else {
                        parsedDiagramUrl = rawVal
                    }
                } else if (diagramMatch.groupValues[3].isNotBlank()) {
                    parsedDiagramLabel = diagramMatch.groupValues[2].trim().ifBlank { null }
                    parsedDiagramUrl = diagramMatch.groupValues[3].trim()
                } else if (diagramMatch.groupValues[4].isNotBlank()) {
                    val rawVal = diagramMatch.groupValues[4].trim()
                    if (rawVal.contains("|")) {
                        val parts = rawVal.split("|", limit = 2)
                        parsedDiagramLabel = parts[0].trim()
                        parsedDiagramUrl = parts[1].trim()
                    } else {
                        parsedDiagramUrl = rawVal
                    }
                }
            }

            val formulaMatch = FORMULA_ATTACHMENT_REGEX.find(rawQText)
            if (formulaMatch != null) {
                val candidate = formulaMatch.groupValues[1].ifBlank {
                    formulaMatch.groupValues[2].ifBlank { formulaMatch.groupValues[3] }
                }
                parsedFormula = candidate.trim().ifBlank { null }
            }

            var finalQText = if (qText.isNotBlank()) qText else cleanQuestionNumbered(firstText)
            if (diagramMatch != null) {
                finalQText = finalQText.replace(diagramMatch.value, "").trim()
            }
            if (formulaMatch != null) {
                finalQText = finalQText.replace(formulaMatch.value, "").trim()
            }
            val leadingMsqTagMatch = Regex("""(?i)^\s*[\(\[]\s*(?:MSQ|MULTI[- ]?SELECT)\s*[\)\]]\s*""").find(finalQText)
            if (leadingMsqTagMatch != null) {
                if (detectedType.isNullOrBlank()) detectedType = "MSQ"
                finalQText = finalQText.removeRange(leadingMsqTagMatch.range).trimStart()
            } else if (detectedType.isNullOrBlank() && AnswerKeyMatcher.hasExplicitMsqStemCue(finalQText)) {
                detectedType = "MSQ"
            }

            questions.add(
                McqQuestion(
                    num = number,
                    question = finalQText,
                    options = options,
                    correctAnswer = inlineAns,
                    explanation = inlineExp,
                    questionType = detectedType,
                    diagramUrl = parsedDiagramUrl,
                    diagramLabel = parsedDiagramLabel,
                    formula = parsedFormula
                )
            )
        }

        val hasDuplicates = questions.map { it.num }.toSet().size < questions.size
        return if (hasDuplicates) {
            questions.mapIndexed { index, q -> q.copy(num = index + 1) }
        } else {
            questions.distinctBy { it.num }.sortedBy { it.num }
        }
    }

    private fun extractOptionsFromBlock(block: String): Pair<QuestionOptions, Int>? {
        val cleanBlock = block.replace("\r", "\n")
        val matcher = OPTION_REGEX.matcher(cleanBlock)
        val rawMatches = mutableListOf<Triple<String, Int, Int>>()

        while (matcher.find()) {
            val rawLetter = (matcher.group(1) ?: matcher.group(2) ?: matcher.group(3) ?: matcher.group(4) ?: matcher.group(5) ?: matcher.group(6)) ?: continue
            val letter = canonicalOption(rawLetter) ?: continue
            val start = matcher.start()
            val end = matcher.end()

            // Discard if inside a markdown table row (line contains | as column separator)
            val lineStart = if (start <= 0) 0 else {
                val prevNl = cleanBlock.lastIndexOf('\n', start - 1)
                if (prevNl == -1) 0 else prevNl + 1
            }
            val lineEnd = {
                val nextNl = cleanBlock.indexOf('\n', start)
                if (nextNl == -1) cleanBlock.length else nextNl
            }()
            val currentLine = if (lineStart in 0..lineEnd && lineEnd <= cleanBlock.length) {
                cleanBlock.substring(lineStart, lineEnd)
            } else {
                ""
            }
            val isOptionLine = IS_OPTION_LINE_REGEX.containsMatchIn(currentLine)
            val isMarkdownTableRow = !isOptionLine && (currentLine.trim().startsWith("|") || IS_TABLE_PIPE_REGEX.containsMatchIn(currentLine))
            if (isMarkdownTableRow) {
                continue
            }

            // Discard if inside a markdown heading (e.g. #### A — Source inference or # Part A)
            val trimmedLine = currentLine.trim()
            if (trimmedLine.startsWith("#") || LINE_STARTS_HASH_REGEX.containsMatchIn(currentLine)) {
                continue
            }
            if (LINE_IS_SECTION_REGEX.containsMatchIn(trimmedLine)) {
                continue
            }

            // Discard if preceded by Assertion, Reason, Statement, Column, List, Group, Part, etc.
            val isParenthesized = matcher.group(1) != null || matcher.group(2) != null
            val prefixStart = maxOf(0, start - 25)
            val prefix = if (prefixStart in 0..start && start <= cleanBlock.length) {
                cleanBlock.substring(prefixStart, start)
            } else {
                ""
            }
            if (isParenthesized) {
                // For parenthesized options like (A) or [A], only discard if explicitly labeled as Assertion (A) or Reason (R)
                if (ASSERTION_REASON_LABEL_REGEX.containsMatchIn(prefix)) {
                    continue
                }
            } else {
                // For bare unparenthesized markers (e.g. A., B:, 1.), discard if preceded by structural labels
                if (STRUCTURAL_LABEL_REGEX.containsMatchIn(prefix)) {
                    continue
                }
            }

            // Discard unparenthesized A. or 1. if preceded by common prepositions (strictly for letter A or 1, NEVER for B, C, D, E)
            if ((letter == "A" || letter == "1") && (matcher.group(3) != null || matcher.group(4) != null || matcher.group(5) != null)) {
                val endsWithQuoteOrPunct = ENDS_WITH_PUNCT_REGEX.containsMatchIn(prefix)
                if (!endsWithQuoteOrPunct && PREPOSITION_ENDS_REGEX.containsMatchIn(prefix)) {
                    continue
                }
            }

            // Discard unparenthesized letter if part of a code/pair like 1-B or A-1
            if (matcher.group(3) != null || matcher.group(4) != null || matcher.group(5) != null) {
                val immediatePre = cleanBlock.substring(maxOf(0, start - 3), start)
                val immediatePost = cleanBlock.substring(end, minOf(cleanBlock.length, end + 3))
                if (DASH_PRE_REGEX.containsMatchIn(immediatePre) ||
                    DASH_POST_REGEX.containsMatchIn(immediatePost)) {
                    continue
                }
            }

            rawMatches.add(Triple(letter, start, end))
        }

        if (rawMatches.size < 3) return null

        val validSequences = mutableListOf<List<Triple<String, Int, Int>>>()
        val aMatches = rawMatches.filter { it.first == "A" }
        val bMatches = rawMatches.filter { it.first == "B" }
        val cMatches = rawMatches.filter { it.first == "C" }
        val dMatches = rawMatches.filter { it.first == "D" }
        val eMatches = rawMatches.filter { it.first == "E" }

        for (a in aMatches) {
            val b = bMatches.firstOrNull { it.second > a.third } ?: continue
            val c = cMatches.firstOrNull { it.second > b.third } ?: continue
            val d = dMatches.firstOrNull { it.second > c.third }
            val e = if (d != null) eMatches.firstOrNull { it.second > d.third } else null
            if (d != null && e != null) {
                validSequences.add(listOf(a, b, c, d, e))
            } else if (d != null) {
                validSequences.add(listOf(a, b, c, d))
            } else {
                validSequences.add(listOf(a, b, c))
            }
        }

        if (validSequences.isEmpty()) return null

        // If there are sequences that are NOT bare digits (e.g. (a), (b), (c), (d) or (A), (B), (C), (D)),
        // prioritize them completely over bare digits (e.g. 1., 2., 3., 4.) which are usually numbered statements in the stem.
        val nonBareDigitSequences = validSequences.filter { seq ->
            seq.any { match ->
                val matchedText = cleanBlock.substring(match.second, match.third)
                !BARE_DIGIT_OPTION_REGEX.containsMatchIn(matchedText)
            }
        }
        val poolSequences = if (nonBareDigitSequences.isNotEmpty()) nonBareDigitSequences else validSequences

        // Filter out sequences of bare digits where the context before or after indicates
        // they are numbered statements or items inside the question stem.
        val filteredSequences = poolSequences.filter { seq ->
            val isDigitSeq = seq.all { match ->
                val matchedText = cleanBlock.substring(match.second, match.third)
                BARE_DIGIT_OPTION_REGEX.containsMatchIn(matchedText)
            }
            if (!isDigitSeq) return@filter true

            val firstMatch = seq.first()
            val textBeforeSeq = cleanBlock.substring(0, firstMatch.second).trim()
            val lastMatch = seq.last()
            val remainingAfterSeq = cleanBlock.substring(lastMatch.third).trim()

            // 1. If text after the sequence contains actual letter options, this digit sequence is statements, not options
            val hasOptionsAfter = HAS_LETTER_OPTIONS_REGEX.containsMatchIn(remainingAfterSeq)
            if (hasOptionsAfter) return@filter false

            // 2. If text before asks for a combination/statement assessment, digits are statements
            val isStatementQuestionPrompt = STATEMENT_QUESTION_PROMPT_REGEX.containsMatchIn(textBeforeSeq)
            if (isStatementQuestionPrompt) return@filter false

            // 3. If text after asks which statement/option/combination is correct
            val isPromptAfter = PROMPT_AFTER_REGEX.containsMatchIn(remainingAfterSeq)
            if (isPromptAfter) return@filter false

            true
        }
        val candidateSequences = filteredSequences
        if (candidateSequences.isEmpty()) return null

        val prioritized = candidateSequences.sortedWith(
            compareBy<List<Triple<String, Int, Int>>> { seq ->
                seq.size >= 4
            }.thenBy { seq ->
                seq.size
            }.thenBy { seq ->
                val isBareDigit = seq.all { match ->
                    val t = cleanBlock.substring(match.second, match.third)
                    BARE_DIGIT_OPTION_REGEX.containsMatchIn(t)
                }
                !isBareDigit
            }.thenBy { seq ->
                seq.first().second
            }
        )
        val selected = prioritized.last()
        val found = mutableMapOf<String, String>()

        for (i in selected.indices) {
            val (letter, _, matchEnd) = selected[i]
            val start = matchEnd
            var end = if (i + 1 < selected.size) selected[i + 1].second else cleanBlock.length

            // For last option, truncate before any inline Answer / Explanation section or structural partition header
            if (i == selected.size - 1 && start in 0..end && end <= cleanBlock.length) {
                val sub = cleanBlock.substring(start, end)
                val inlineDivider = INLINE_DIVIDER_REGEX.find(sub)
                if (inlineDivider != null) {
                    end = start + inlineDivider.range.first
                }

                val currentSub = cleanBlock.substring(start, end)
                val partitionDivider = PARTITION_DIVIDER_REGEX.find(currentSub)
                if (partitionDivider != null) {
                    end = start + partitionDivider.range.first
                }
            }

            if (start <= end && start <= cleanBlock.length) {
                var value = cleanBlock.substring(start, end)
                // Clean any inline answer or explanation tags inside option text
                val optInlineDiv = OPT_INLINE_DIV_REGEX.find(value)
                if (optInlineDiv != null) {
                    value = value.substring(0, optInlineDiv.range.first)
                }
                // Strip trailing correctness badges like [Correct], (Correct), ✓, [Right Answer]
                value = value.replace(
                    CORRECTNESS_BADGE_REGEX,
                    ""
                )
                // Strip decorative line separators (e.g. ---, ===, ___)
                value = value.replace(DECORATIVE_LINE_SEP_REGEX, "")
                // Strip structural partition heading lines while strictly preserving coding directives like #include, #define, #comment
                val optionLines = value.lines().filterNot { line ->
                    val t = line.trim()
                    STRUCTURAL_PARTITION_HEADING_REGEX.containsMatchIn(t) ||
                    PHASE_TAG_HEADING_REGEX.containsMatchIn(t) ||
                    NOTE_HEADING_REGEX.containsMatchIn(t)
                }
                // Strip markdown table pipes if option was in a table cell (e.g. "| 399.00 m |")
                value = optionLines
                    .map { it.replace(TABLE_CELL_PIPE_REGEX, "").trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .trim()
                value = stripMarkdown(value).trim()
                if (value.isNotEmpty()) {
                    found[letter] = value
                }
            }
        }

        val optA = found["A"].orEmpty()
        val optB = found["B"].orEmpty()
        val optC = found["C"].orEmpty()
        val optD = found["D"].orEmpty()
        val optE = found["E"].orEmpty()

        return if (optA.isNotBlank() && optB.isNotBlank()) {
            Pair(
                QuestionOptions(
                    a = optA,
                    b = optB,
                    c = optC,
                    d = optD,
                    e = optE
                ),
                selected[0].second
            )
        } else {
            null
        }
    }

    /**
     * Fallback recovery parser that scans the question block line-by-line
     * to detect options that were missed by primary block regex.
     */
    fun recoverEmbeddedOptions(block: String): Pair<QuestionOptions, Int>? {
        val lines = block.lines()
        val optIndices = mutableMapOf<String, Int>()
        val optRegex = RECOVER_EMBEDDED_OPT_REGEX

        for (i in lines.indices) {
            val line = lines[i].trim()
            if (line.startsWith("#") || RECOVER_PARTITION_REGEX.containsMatchIn(line)) {
                continue
            }
            val m = optRegex.find(line)
            if (m != null) {
                val letter = canonicalOption(m.groupValues[1])
                if (letter != null && !optIndices.containsKey(letter)) {
                    optIndices[letter] = i
                }
            }
        }

        if (listOf("A", "B", "C").all { optIndices.containsKey(it) }) {
            val aLine = optIndices["A"] ?: return null
            val bLine = optIndices["B"] ?: return null
            val cLine = optIndices["C"] ?: return null
            val dLine = optIndices["D"]

            val eLine = optIndices["E"]

            if (aLine < bLine && bLine < cLine && (dLine == null || cLine < dLine) && (eLine == null || (dLine != null && dLine < eLine))) {
                var charOffset = 0
                for (i in 0 until aLine) {
                    charOffset += lines[i].length + 1
                }

                fun extractText(fromLine: Int, toLine: Int): String {
                    val first = lines[fromLine].trim().replaceFirst(optRegex, "$2").trim()
                    val rest = lines.subList(fromLine + 1, toLine).map { it.trim() }.filter { it.isNotEmpty() }
                    return (listOf(first) + rest).joinToString(" ").trim()
                }

                val optA = stripMarkdown(extractText(aLine, bLine))
                val optB = stripMarkdown(extractText(bLine, cLine))
                val optC = stripMarkdown(extractText(cLine, dLine ?: lines.size))
                val optD = if (dLine != null) stripMarkdown(extractText(dLine, eLine ?: lines.size)) else ""
                val optE = if (eLine != null) stripMarkdown(extractText(eLine, lines.size)) else ""

                if (optA.isNotBlank() && optB.isNotBlank()) {
                    return Pair(
                        QuestionOptions(a = optA, b = optB, c = optC, d = optD, e = optE),
                        charOffset.coerceAtMost(block.length)
                    )
                }
            }
        }
        return null
    }

    /**
     * Unified parser extracting both answers and explanations from any text section.
     * Supports:
     * - "1 (B) detail_1"
     * - "2(C) detail_2"
     * - "1. (B) detail"
     * - "1. Ans: B \n व्याख्या: ..."
     * - "1. (A) Detailed Explanation: ..."
     * - Markdown tables: | 1 | B | detail | or | Q | Ans | Q | Ans |
     * - Quick pairs: 1: A, 2: B
     */
    fun parseAnswersAndExplanations(text: String): Triple<Map<Int, String>, Map<Int, String>, Map<Int, String>> {
        val answers = mutableMapOf<Int, String>()
        val explanations = mutableMapOf<Int, String>()
        val questionTypes = mutableMapOf<Int, String>()
        if (text.isBlank()) return Triple(answers, explanations, questionTypes)

        // 1. Markdown table and tabular lines parsing
        val cleanText = TABLE_CLEAN_NOTES_REGEX.find(text)?.let {
            text.substring(0, it.range.first)
        } ?: text

        for (line in cleanText.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.contains("|")) {
                val cells = trimmed.split("|")
                    .map { stripMarkdown(normalizeSpace(it)) }
                    .filter { it.isNotEmpty() }

                // Check if this row is a multi-column answer grid (e.g. 1 | (c) | 11 | (c) or 1 | A | 6 | B | 11 | C)
                val isMultiColAnswerGrid = cells.size >= 4 && cells.size % 2 == 0 && (0 until cells.size step 2).all { idx ->
                    val qNum = parseLocalizedInt(cells[idx])
                    val ans = canonicalAnswer(cells[idx + 1])
                    qNum != null && ans != null
                }

                if (isMultiColAnswerGrid) {
                    var j = 0
                    while (j + 1 < cells.size) {
                        val qNum = parseLocalizedInt(cells[j])
                        val ans = canonicalAnswer(cells[j + 1]) ?: cells[j + 1].trim().takeIf { it.isNotBlank() }
                        if (qNum != null && ans != null) {
                            answers[qNum] = ans
                        }
                        j += 2
                    }
                } else if (cells.size >= 3) {
                    val qNum = parseLocalizedInt(cells[0])
                    val rawAns = canonicalAnswer(cells[1]) ?: cells[1].trim().takeIf { it.isNotBlank() }
                    if (qNum != null && rawAns != null) {
                        val subKey = stripMarkdown(cells[0]).trim()
                        val isSubPart = SUBPART_KEY_REGEX.matches(subKey)
                        if (isSubPart) {
                            val existing = answers[qNum]
                            answers[qNum] = if (existing != null) "$existing\n$subKey: $rawAns" else "$subKey: $rawAns"
                        } else {
                            answers[qNum] = rawAns
                        }
                        val thirdCol = cells.drop(2).joinToString(" ").trim()
                        if (isQuestionTypeHeader(thirdCol)) {
                            questionTypes[qNum] = normalizeQuestionType(thirdCol)
                        } else if (thirdCol.isNotEmpty()) {
                            explanations[qNum] = thirdCol
                        }
                    }
                } else if (cells.size >= 2) {
                    var j = 0
                    while (j + 1 < cells.size) {
                        val qNum = parseLocalizedInt(cells[j])
                        val rawAns = canonicalAnswer(cells[j + 1]) ?: cells[j + 1].trim().takeIf { it.isNotBlank() }
                        if (qNum != null && rawAns != null) {
                            val subKey = stripMarkdown(cells[j]).trim()
                            val isSubPart = SUBPART_KEY_REGEX.matches(subKey)
                            if (isSubPart) {
                                val existing = answers[qNum]
                                answers[qNum] = if (existing != null) "$existing\n$subKey: $rawAns" else "$subKey: $rawAns"
                            } else {
                                answers[qNum] = rawAns
                            }
                        }
                        j += 2
                    }
                }
            } else if (!trimmed.startsWith("#") && !NOT_Q_ANS_REGEX.containsMatchIn(trimmed)) {
                // Tab or multi-space separated line with possible Type column
                val match = TAB_SEPARATED_ANS_REGEX.find(trimmed)
                if (match != null) {
                    val qNum = parseLocalizedInt(match.groupValues[1])
                    val ans = canonicalAnswer(match.groupValues[2])
                    val extra = match.groupValues[3].trim()
                    if (qNum != null && ans != null) {
                        answers[qNum] = ans
                        if (isQuestionTypeHeader(extra)) {
                            questionTypes[qNum] = normalizeQuestionType(extra)
                        } else if (extra.isNotEmpty()) {
                            explanations[qNum] = extra
                        }
                    }
                }
            }
        }

        // 2. Line/Block parsing for formats like:
        // "Explanation 1", "MCQ 1", "1 (B) detail_1", "2(C) detail_2", "1. (B) detail", "1. व्याख्या: ...", "### 1. ...", "Question 1 — Correct answer: (B)"
        val explicitItemKeyword = """(?:(?:Explanation|Exp|Solution|Sol|व्याख्या|हल|Question|Q|MCQ[s]?|Problem|Prob|Item|सवाल|उत्तर|വിശദീകരണം|விளக்கம்|వివరణ)\s*(?:for\s+)?(?:Q(?:uestion)?|MCQ[s]?|#|No\.?)?\s*)?"""
        val itemStartRegex = Pattern.compile(
            """(?m)^\s*(?:#+\s*)?(?:\*\*|__)?\s*$explicitItemKeyword(\d{1,4}|[\p{Nd}]{1,4})\s*(?:[\.\:\)\-–—―/\|]\s*|(?=[\(\[]?[ABCDE][\)\]]?\b)|\s+(?=[\(\[]?[ABCDE][\)\]]?\b)|(?=\s*[-–—―/\|]?\s*(?:Ans|उत्तर|सटीक|Correct|Option|Key|Sol|Exp))|(?=[\r\n]|$))""",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = itemStartRegex.matcher(cleanText)
        val itemStarts = mutableListOf<Triple<Int, Int, Int>>() // qNum, matchStart, matchEnd

        while (matcher.find()) {
            val qNum = parseLocalizedInt(matcher.group(1)) ?: continue
            if (qNum !in 1..10000) continue

            // Guard A: Ignore numbers inside display LaTeX block \[ ... \]
            val textBefore = cleanText.substring(0, matcher.start())
            val lastOpenBracket = textBefore.lastIndexOf("\\[")
            val lastCloseBracket = textBefore.lastIndexOf("\\]")
            if (lastOpenBracket != -1 && (lastCloseBracket == -1 || lastOpenBracket > lastCloseBracket)) {
                continue
            }

            // Guard B: Ignore math subtraction expressions like 1-(0.70) or 1-x or 1 - \frac, or range expressions like 1–25 or 1 to 25
            val matchedFull = matcher.group(0) ?: ""
            val textAfterMatch = cleanText.substring(matcher.end()).trimStart()
            if ((matchedFull.contains("-") || matchedFull.contains("–") || matchedFull.contains("—")) &&
                (textAfterMatch.firstOrNull()?.isDigit() == true || textAfterMatch.startsWith("(") || textAfterMatch.startsWith("\\") || textAfterMatch.matches(MATH_EXP_REGEX))) {
                continue
            }
            if (textAfterMatch.startsWith("to ", ignoreCase = true) && textAfterMatch.substring(3).trimStart().firstOrNull()?.isDigit() == true) {
                continue
            }

            // Guard C: Disallow out-of-order numbers unless explicitly labeled (e.g. "Question 1" or "Explanation 1" or "Q1")
            val hasExplicitKeyword = EXPLICIT_KEYWORD_REGEX.containsMatchIn(matchedFull)
            if (!hasExplicitKeyword && itemStarts.isNotEmpty() && qNum <= itemStarts.last().first) {
                continue
            }

            // Guard D: Ignore statement evaluations inside explanations like "**1. Correct.**" or "1. Incorrect." or "1. True"
            // But NEVER discard answer headings like "1. Correct Answer: (A)", "1. Correct Option: B", "1. Answer: (A)", "1. उत्तर: A"
            val lineAfter = cleanText.substring(matcher.end()).trimStart()
            val isAnswerHeader = IS_ANSWER_HEADER_REGEX.containsMatchIn(lineAfter)
            if (!hasExplicitKeyword && !isAnswerHeader && IS_STATEMENT_EVAL_REGEX.containsMatchIn(lineAfter)) {
                continue
            }

            itemStarts.add(Triple(qNum, matcher.start(), matcher.end()))
        }

        for (i in itemStarts.indices) {
            val (qNum, _, startIdx) = itemStarts[i]
            val endIdx = if (i + 1 < itemStarts.size) itemStarts[i + 1].second else cleanText.length

            val entry = cleanText.substring(startIdx, endIdx).trim()
            if (entry.isEmpty()) continue

            // 1. Labeled answer first: "Answer: B", "Correct Answer: (C)", "उत्तर: B"
            val labeledAnsMatch = ANSWER_LABEL_REGEX.matcher(entry)
            val hasLabeledAns = labeledAnsMatch.find()

            // 2. Explicit statement: "Correct: (C)", "Option (C) is correct", "(C) - Correct", "- A सही:", "- А правильно:", "\boxed{B}"
            val explicitCorrectMatch = EXPLICIT_CORRECT_MATCH_REGEX.find(entry)

            // Check if entry has option breakdown (e.g. contains (b) or (c) or B. or C.)
            val hasOptionBreakdown = HAS_OPTION_BREAKDOWN_REGEX.containsMatchIn(entry)

            var ansLetter: String? = null
            var expText = ""

            if (hasLabeledAns) {
                ansLetter = canonicalAnswer(labeledAnsMatch.group(1))
                val expLabelMatch = EXPLANATION_LABEL_REGEX.matcher(entry)
                expText = if (expLabelMatch.find()) {
                    entry.substring(expLabelMatch.end()).trim()
                } else {
                    // Check if entry has a standalone Answer: X line at the beginning
                    val stripped = entry.replaceFirst(STRIP_STANDALONE_ANS_LINE_REGEX, "").trim()
                    if (stripped != entry && stripped.isNotBlank()) {
                        stripped
                    } else {
                        entry.substring(labeledAnsMatch.end()).trimStart(' ', ':', '-', '–', '—', '.', '\n')
                    }
                }
            } else {
                val leadingAnsMatch = LEADING_ANS_MATCH_REGEX.find(entry)

                if (leadingAnsMatch != null) {
                    val rawAns = leadingAnsMatch.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
                    ansLetter = canonicalAnswer(rawAns)
                    val afterStart = (leadingAnsMatch.range.last + 1).coerceAtMost(entry.length)
                    val afterAns = entry.substring(afterStart).trim()
                    val expLabelMatch = EXPLANATION_LABEL_REGEX.matcher(afterAns)
                    expText = if (expLabelMatch.find() && expLabelMatch.end() <= afterAns.length) {
                        afterAns.substring(expLabelMatch.end()).trim()
                    } else {
                        val hasSubsequentPairs = HAS_SUBSEQUENT_PAIRS_REGEX.containsMatchIn(afterAns)
                        if (hasSubsequentPairs) "" else afterAns
                    }
                } else if (explicitCorrectMatch != null) {
                    val raw = explicitCorrectMatch.groupValues.drop(1).firstOrNull { it.isNotEmpty() } ?: ""
                    ansLetter = canonicalAnswer(raw)
                    expText = entry
                } else {
                    val bareAnsMatch = BARE_ANS_MATCH_REGEX.find(entry)
                    if (bareAnsMatch != null && !hasOptionBreakdown) {
                        ansLetter = bareAnsMatch.groupValues[1].uppercase()
                    }
                    expText = entry
                }
            }

            if (ansLetter != null && !answers.containsKey(qNum)) {
                answers[qNum] = ansLetter
            }

            // Strip partition section headers from explanation (e.g. SECTION B: ..., ### Section A)
            expText = expText.lines().filterNot { l ->
                val t = l.trim()
                EXP_SECTION_HEADER_REGEX.matches(t)
            }.joinToString("\n").trim()

            // Remove duplicated question text if repeated in explanation
            expText = expText.replace(EXP_DUP_QUESTION_REGEX, "").trim()

            // Truncate trailing paper outro (e.g. ### How to use this paper effectively...)
            val outroMatch = OUTRO_CUTOFF_REGEX.find(expText)
            if (outroMatch != null) {
                expText = expText.substring(0, outroMatch.range.first).trim()
            }

            expText = expText.trimStart(':', '-', '–', '—', ' ', '\n', '\t')

            if (expText.isNotBlank()) {
                explanations[qNum] = formatMultiLineExplanation(expText)
            }
        }

        // 3. Fallback for pair answer format (e.g. 1: A, 2: B, 3: C, 4: D)
        val pairMatcher = PAIR_ANSWER_REGEX.matcher(cleanText)
        while (pairMatcher.find()) {
            val num = parseLocalizedInt(pairMatcher.group(1))
            val ans = canonicalAnswer(pairMatcher.group(2))
            if (num != null && ans != null && num in 1..10000 && !answers.containsKey(num)) {
                answers[num] = ans
            }
        }

        // 3b. Fallback for LaTeX boxed answer pairs (e.g. \boxed{ 1.\ \mathrm{B} \qquad 2.\ \mathrm{C} ... })
        for (m in LATEX_ANS_REGEX.findAll(cleanText)) {
            val num = parseLocalizedInt(m.groupValues[1])
            val ans = canonicalAnswer(m.groupValues[2])
            if (num != null && ans != null && num in 1..10000 && !answers.containsKey(num)) {
                answers[num] = ans
            }
        }

        // 3c. Fallback for unnumbered answer lines (e.g. single "C. was", or unnumbered list of answers)
        if (answers.isEmpty() && cleanText.isNotBlank()) {
            val lines = cleanText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size == 1) {
                val m = SINGLE_LINE_ANS_MATCH_REGEX.find(lines[0])
                if (m != null) {
                    val ans = canonicalAnswer(m.groupValues[1])
                    if (ans != null) {
                        answers[1] = ans
                    }
                }
            } else if (lines.isNotEmpty() && lines.all { SINGLE_LINE_ANS_MATCH_REGEX.matches(it) }) {
                lines.forEachIndexed { idx, l ->
                    val m = SINGLE_LINE_ANS_MATCH_REGEX.find(l)
                    if (m != null) {
                        val ans = canonicalAnswer(m.groupValues[1])
                        if (ans != null) {
                            answers[idx + 1] = ans
                        }
                    }
                }
            }
        }

        // 4. Fallback for single-question papers or explanation sections without numbered headings
        if (explanations.isEmpty() && text.isNotBlank()) {
            val clean = text.trim()
            if (clean.length > 20 && !clean.startsWith("|") && !EXP_KEYWORD_CHECK_REGEX.containsMatchIn(clean)) {
                explanations[1] = formatMultiLineExplanation(clean)
            }
        }

        return Triple(answers, explanations, questionTypes)
    }

    fun isQuestionTypeHeader(text: String): Boolean {
        val clean = stripMarkdown(text).trim()
        val lower = clean.lowercase()
        return lower in listOf(
            "assertion–reason", "assertion-reason", "assertion reason",
            "match the following", "statement-based question", "statement based question",
            "statement-based", "statement based", "direct conceptual question", "direct conceptual",
            "pair-based question", "pair-based", "pair based question", "pair based",
            "chronological sequence question", "chronological sequence", "sequence question",
            "process/sequence question", "process/sequence", "process sequence question",
            "multiple statements + combination", "multiple statements",
            "numerical/application question", "numerical/application", "numerical question",
            "case-based/analytical question", "case-based/analytical", "case-based question", "analytical question"
        ) || QUESTION_TYPE_HEADER_REGEX.matches(clean)
    }

    fun normalizeQuestionType(raw: String): String {
        val clean = stripMarkdown(raw).trim()
        val lower = clean.lowercase()
        return when {
            lower == "msq" || lower.contains("multi-select") || lower.contains("multi select") ||
                lower.contains("multiple-select") || lower.contains("multiple select") -> "MSQ"
            lower.contains("assertion") -> "Assertion–Reason"
            lower.contains("match") || lower.contains("matching") -> "Match the Following"
            lower.contains("pair") -> "Pair-Based"
            lower.contains("chronological") -> "Chronological Sequence"
            lower.contains("process") || (lower.contains("sequence") && !lower.contains("chronological")) -> "Process/Sequence"
            lower.contains("statement") -> {
                if (lower.contains("multiple")) "Multiple Statements" else "Statement-Based"
            }
            lower.contains("numerical") || lower.contains("calculation") || lower.contains("application") -> "Numerical/Application"
            lower.contains("case") || lower.contains("analytical") -> "Case-Based/Analytical"
            lower.contains("conceptual") || lower.contains("direct") -> "Direct Conceptual"
            else -> clean.replace(QUESTION_TYPE_STRIP_REGEX, "").trim()
        }
    }

    fun inferQuestionType(questionText: String, options: QuestionOptions): String {
        val qLower = questionText.lowercase()
        val optLower = options.asList.joinToString(" ") { it.second }.lowercase()

        return when {
            // 1. Assertion–Reason
            (qLower.contains("assertion") && (qLower.contains("reason") || optLower.contains("both a and r"))) ||
            optLower.contains("both a and r are true") ||
            optLower.contains("correct explanation of a") ||
            optLower.contains("a is true, but r is false") -> "Assertion–Reason"

            // 2. Match the Following
            qLower.contains("match list") || qLower.contains("match column") ||
            qLower.contains("list-i") || qLower.contains("list - i") ||
            qLower.contains("column-i") || qLower.contains("column i") ||
            MATCH_PAIR_1_REGEX.containsMatchIn(optLower) ||
            MATCH_PAIR_2_REGEX.containsMatchIn(optLower) -> "Match the Following"

            // 3. Pair-Based
            (qLower.contains("pairs:") || qLower.contains("following pairs") || qLower.contains("pairs given above")) &&
            (qLower.contains("correctly matched") || qLower.contains("matched")) -> "Pair-Based"

            // 4. Chronological Sequence / Process / Sequence
            (qLower.contains("sequence") || qLower.contains("chronological") || qLower.contains("arrange the following")) &&
            (optLower.contains("→") || optLower.contains("->") || qLower.contains("events") || qLower.contains("order")) -> "Chronological Sequence"

            optLower.contains("→") || optLower.contains("->") ||
            ((qLower.contains("sequence") || qLower.contains("flow") || qLower.contains("process")) &&
            (qLower.contains("information flow") || qLower.contains("steps") || qLower.contains("cycle") || qLower.contains("pathway"))) -> "Process/Sequence"

            // 5. Statement-Based / Multiple Statements
            (qLower.contains("consider the following statements") || qLower.contains("statements regarding") ||
             qLower.contains("which of the statements")) &&
            (optLower.contains("only") || optLower.contains("1 and") || optLower.contains("1, 2") || optLower.contains("all of the above")) -> {
                if (qLower.contains("combination") || qLower.contains("multiple") || optLower.contains("only")) "Statement-Based" else "Multiple Statements"
            }

            // 6. Numerical / Application
            (qLower.contains("frequency") && qLower.contains("hardy")) ||
            qLower.contains("calculate") || qLower.contains("numerical") ||
            NUMERICAL_EXP_1_REGEX.containsMatchIn(optLower) ||
            NUMERICAL_EXP_2_REGEX.containsMatchIn(qLower) ||
            (NUMERICAL_EXP_3_REGEX.findAll(optLower).count() >= 3) -> "Numerical/Application"

            // 7. Case-Based / Analytical
            qLower.contains("a researcher observes") || qLower.contains("a patient presents") ||
            qLower.contains("case study") || qLower.contains("an experiment") ||
            qLower.contains("which combination most appropriately explains") ||
            (qLower.contains("observes that") && qLower.contains("characteristics")) -> "Case-Based/Analytical"

            // Default
            else -> "Direct Conceptual"
        }
    }

    val STANDALONE_SEPARATOR_REGEX = Regex("""^\s*(?:[-*_=\u2014\u2013\u2500\u2501\u2504\u2505]\s*){3,}${'$'}""")

    fun formatMultiLineExplanation(text: String): String {
        if (text.isBlank()) return text
        val normalized = text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
        val lines = normalized.lines()
        val filteredLines = lines.filterNot { line ->
            val trimmed = line.trim()
            // Preserve markdown table rows (e.g. | --- | :---: |)
            if (trimmed.contains("|")) false
            else STANDALONE_SEPARATOR_REGEX.matches(trimmed)
        }
        return filteredLines.joinToString("\n")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }

    fun canonicalAnswer(value: String?): String? {
        if (value.isNullOrBlank()) return null
        val stripped = stripMarkdown(value).trim()
        val direct = canonicalOption(stripped)
        if (direct != null) return direct

        // Check for multi-select options like "(A, C)", "[A, B, D]", "A & C", "A and C", "A, C, D"
        val multiCandidate = stripped
            .replace(Regex("""^\s*[\(\[]\s*|\s*[\)\]]\s*$"""), "")
            .replace(Regex("""(?i)\bAND\b"""), ",")
        val tokens = multiCandidate.split(Regex("""[,;&/+|\s()\[\]]+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (tokens.size > 1 && tokens.all { canonicalOption(it) != null }) {
            return tokens.mapNotNull { canonicalOption(it) }.distinct().sorted().joinToString(",")
        }

        // Check for parenthesized or bracketed single options like (A), [b], (3), (क)
        val bracketMatch = CANONICAL_ANS_BRACKET_REGEX.find(stripped)
        if (bracketMatch != null) {
            val cand = canonicalOption(bracketMatch.groupValues[1])
            if (cand != null) return cand
        }

        // Check for circled characters or regional language characters
        val circledMatch = CANONICAL_ANS_CIRCLED_REGEX.find(stripped)
        if (circledMatch != null) {
            val cand = canonicalOption(circledMatch.groupValues[1])
            if (cand != null) return cand
        }

        val letterMatch = CANONICAL_ANS_LETTER_REGEX.find(stripped)
        if (letterMatch != null) {
            return letterMatch.groupValues[1].uppercase()
        }
        val digitMatch = CANONICAL_ANS_DIGIT_REGEX.find(stripped)
        if (digitMatch != null) {
            return canonicalOption(digitMatch.groupValues[1])
        }
        return null
    }

    fun cleanQuestionNumbered(text: String): String {
        var clean = text.replace(CLEAN_HASH_HEADING_REGEX, "")
        // Strip leading question numbering: 1., (1), [1], Q1., **Q1.**, \*\*Q1.\*\*, Question 1:, Q. 1 -, प्रश्न 1, etc.
        clean = clean.replace(CLEAN_QUESTION_NUMBER_REGEX, "")
        // Clean any leftover leading or trailing bold/escaped markdown artifacts from number stripping
        clean = clean.replace(CLEAN_MARKDOWN_ARTIFACTS_REGEX, "")
        clean = clean.replace(CLEAN_LEADING_PUNCT_REGEX, "")
        // Strip leading section / part headers embedded with questions (e.g. SECTION - A, PART 1 - PHYSICS)
        clean = clean.replace(CLEAN_SECTION_HEADER_REGEX, "")
        // Strip question category labels (e.g. Multiple Choice Questions, Objective Type Questions)
        clean = clean.replace(CLEAN_CATEGORY_LABEL_REGEX, "")
        // Strip prompt echoes (e.g. Here is question 1:, Question 1 is:)
        clean = clean.replace(CLEAN_PROMPT_ECHO_REGEX, "")
        // Strip inline metadata brackets: [1 Mark], (Marks: 2), [Difficulty: Medium], (Points: 1)
        clean = clean.replace(CLEAN_BRACKET_MARKS_REGEX, "")
        clean = clean.replace(CLEAN_PAREN_MARKS_REGEX, "")
        clean = clean.replace(CLEAN_NUM_MARKS_BRACKET_REGEX, "")
        clean = clean.replace(CLEAN_NUM_MARKS_PAREN_REGEX, "")

        // Ensure Assertion and Reason are cleanly separated by newline
        clean = clean.replace(CLEAN_ASSERTION_REASON_SEP_REGEX, "\n\n$1")

        return clean.trim()
    }

    fun stripMarkdown(text: String): String {
        // Only strip structural markdown headings while preserving code directives and comments (# comment, #include, #define, #tag)
        var res = text.replace(STRIP_MD_HEADING_REGEX, "")
        // Escaped bold: \*\*...\*\*
        res = res.replace(STRIP_ESCAPED_BOLD_REGEX, "$1")
        // Standard bold: **...**
        res = res.replace(STRIP_BOLD_REGEX, "$1")
        // Escaped italic: \*...\*
        res = res.replace(STRIP_ESCAPED_ITALIC_REGEX, "$1")
        // Escaped underline: \_\_...\_\_
        res = res.replace(STRIP_ESCAPED_UNDERLINE_REGEX, "$1")
        res = res.replace(STRIP_UNDERLINE_REGEX, "$1")
        res = res.replace(STRIP_CODE_BACKTICKS_REGEX, "$1")
        return normalizeSpace(res)
    }

    fun normalizeSpace(text: String): String {
        var res = text.replace("\u00a0", " ")
            .replace("\u2003", " ")
            .replace("\u2002", " ")
            .replace("\t", " ")
        res = res.replace(MULTI_SPACE_REGEX, " ")
        return res.trim()
    }

    fun sanitizeSubSuper(text: String): String {
        if (text.isEmpty()) return ""
        val subMap = mapOf(
            '₀' to "0", '₁' to "1", '₂' to "2", '₃' to "3", '₄' to "4",
            '₅' to "5", '₆' to "6", '₇' to "7", '₈' to "8", '₉' to "9"
        )
        val supMap = mapOf(
            '⁰' to "0", '¹' to "1", '²' to "2", '³' to "3", '⁴' to "4",
            '⁵' to "5", '⁶' to "6", '⁷' to "7", '⁸' to "8", '⁹' to "9"
        )
        var result = text
        subMap.forEach { (subChar, num) ->
            result = result.replace(subChar.toString(), num)
        }
        supMap.forEach { (supChar, num) ->
            result = result.replace(supChar.toString(), "^$num")
        }
        return result
    }

    private const val PARSE_CACHE_MAX_ENTRIES = 64
    private const val PARSE_CACHE_MAX_RAW_LENGTH = 250_000
    private val parseResultCache = object : LinkedHashMap<String, com.example.model.ParseResult>(
        PARSE_CACHE_MAX_ENTRIES + 1,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, com.example.model.ParseResult>?): Boolean {
            return size > PARSE_CACHE_MAX_ENTRIES
        }
    }

    internal fun clearParseCache() {
        synchronized(parseResultCache) {
            parseResultCache.clear()
        }
    }

    fun parseWithResult(rawText: String): com.example.model.ParseResult {
        if (rawText.length <= PARSE_CACHE_MAX_RAW_LENGTH) {
            synchronized(parseResultCache) {
                parseResultCache[rawText]?.let { return it }
            }
        }

        val paper = parse(rawText)
        val rawCount = paper.questions.size
        val hasAnswerKeys = paper.questions.isNotEmpty() && paper.questions.all { it.correctAnswer != null }
        val hasExplanations = paper.questions.isNotEmpty() && paper.questions.all { !it.explanation.isNullOrBlank() }
        val warnings = mutableListOf<String>()

        val missingKeys = paper.questions.filter { it.correctAnswer == null }.map { "Q${it.num}" }
        if (missingKeys.isNotEmpty()) {
            warnings.add("Missing answer keys for: ${missingKeys.joinToString(", ")}")
        }

        val missingExps = paper.questions.filter { it.explanation.isNullOrBlank() }.map { "Q${it.num}" }
        if (missingExps.isNotEmpty()) {
            warnings.add("Missing explanations for: ${missingExps.joinToString(", ")}")
        }

        val incompleteOptions = paper.questions.filter { !it.options.isValid }.map { "Q${it.num}" }
        if (incompleteOptions.isNotEmpty()) {
            warnings.add("Questions with fewer than 4 options: ${incompleteOptions.joinToString(", ")}")
        }

        val result = com.example.model.ParseResult(
            paper = paper,
            rawCount = rawCount,
            hasAnswerKeys = hasAnswerKeys,
            hasExplanations = hasExplanations,
            warnings = warnings
        )

        if (rawText.length <= PARSE_CACHE_MAX_RAW_LENGTH) {
            synchronized(parseResultCache) {
                parseResultCache[rawText] = result
            }
        }

        return result
    }

    fun reconstructToRaw(paper: QuestionPaper): String {
        val sb = StringBuilder()
        sb.append("# ").append(paper.metadata.title).append("\n")
        sb.append("Subject: ").append(paper.metadata.subject).append("\n")
        if (paper.metadata.topic.isNotBlank()) {
            sb.append("Topic: ").append(paper.metadata.topic).append("\n")
        }
        sb.append("Series: ").append(paper.metadata.setNumber).append("\n")
        if (paper.metadata.rollNumber.isNotBlank()) {
            sb.append("Roll No: ").append(paper.metadata.rollNumber).append("\n")
        }
        if (paper.metadata.bookletNumber.isNotBlank()) {
            sb.append("Booklet No: ").append(paper.metadata.bookletNumber).append("\n")
        }
        sb.append("\n")

        paper.questions.forEach { q ->
            val msqPrefix = if (AnswerKeyMatcher.isExplicitMsqType(q.questionType) &&
                !q.question.contains("[MSQ]", ignoreCase = true) &&
                !AnswerKeyMatcher.hasExplicitMsqStemCue(q.question)
            ) "[MSQ] " else ""
            sb.append("${q.num}. ").append(msqPrefix).append(q.question).append("\n")
            if (!q.formula.isNullOrBlank()) {
                sb.append("Formula: ").append(q.formula.trim()).append("\n")
            }
            if (!q.diagramUrl.isNullOrBlank()) {
                if (!q.diagramLabel.isNullOrBlank()) {
                    sb.append("Diagram: ").append(q.diagramLabel.trim()).append(" | ").append(q.diagramUrl.trim()).append("\n")
                } else {
                    sb.append("Diagram: ").append(q.diagramUrl.trim()).append("\n")
                }
            }
            sb.append("(A) ").append(q.options.a).append("\n")
            sb.append("(B) ").append(q.options.b).append("\n")
            sb.append("(C) ").append(q.options.c).append("\n")
            sb.append("(D) ").append(q.options.d).append("\n")
            if (q.options.e.isNotBlank()) {
                sb.append("(E) ").append(q.options.e).append("\n")
            }
            sb.append("\n")
        }

        val hasKeys = paper.questions.any { it.correctAnswer != null }
        if (hasKeys) {
            sb.append("Answer Key\n")
            paper.questions.forEach { q ->
                if (q.correctAnswer != null) {
                    val normKey = AnswerKeyMatcher.normalizeKey(q.correctAnswer).ifBlank { q.correctAnswer }
                    sb.append("${q.num}: $normKey\n")
                }
            }
            sb.append("\n")
        }

        val hasExps = paper.questions.any { !it.explanation.isNullOrBlank() }
        if (hasExps) {
            sb.append("Detailed Explanations\n")
            paper.questions.forEach { q ->
                if (!q.explanation.isNullOrBlank()) {
                    val dispKey = q.correctAnswer?.let { AnswerKeyMatcher.normalizeKey(it).ifBlank { it } } ?: "A"
                    sb.append("${q.num}. Correct Answer: ($dispKey)\n")
                    sb.append("Explanation: ").append(q.explanation).append("\n\n")
                }
            }
        }

        return sb.toString().trim()
    }

    /**
     * Explicitly parses JSON string into QuestionPaper.
     */
    fun parseFromJson(jsonText: String): QuestionPaper {
        return ExamJsonHelper.fromJson(jsonText)
    }

    /**
     * Parses Markdown Table or CSV/TSV formatted question sets.
     * Activates only when the input contains an explicit table header and divider,
     * or an unambiguous CSV/TSV header row.
     */
    fun parseTableOrCsv(text: String): QuestionPaper? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return null

        // 1. Markdown Table Check: Requires 5+ column pipe syntax with explicit header AND divider row
        val hasDivider = lines.any { line ->
            Regex("""^\|?[\s\-:|]{3,}\|[\s\-:|]+\|?$""").matches(line) && line.count { it == '|' } >= 4
        }
        val hasTableHeader = lines.take(5).any { line ->
            val l = line.lowercase()
            line.contains("|") && line.count { it == '|' } >= 4 &&
                    (l.contains("question") || l.contains("q.")) &&
                    (l.contains("option a") || l.contains("option 1") || l.contains("choice a") || (l.contains("option") && l.contains("ans")))
        }

        if (hasDivider && hasTableHeader) {
            val pipeLines = lines.filter { it.contains("|") }
            val questions = mutableListOf<McqQuestion>()
            var qIndex = 1

            for (line in pipeLines) {
                // Skip markdown table dividers like | --- | :---: |
                if (Regex("""^\|?[\s\-:|]+\|?$""").matches(line)) continue
                
                // Split cells by pipe
                val rawCells = line.split("|").map { it.trim() }.filterIndexed { idx, _ ->
                    !(idx == 0 && line.startsWith("|")) && !(idx == line.split("|").lastIndex && line.endsWith("|"))
                }

                if (rawCells.size < 5) continue

                // Check if this is a header row
                val firstCell = rawCells[0].lowercase()
                if (firstCell in listOf("#", "no", "qno", "s.no", "sl.no", "question", "q", "sn", "item", "question statement")) {
                    continue
                }

                var cIdx = 0
                val qNum = if (rawCells[0].all { it.isDigit() }) {
                    cIdx = 1
                    rawCells[0].toIntOrNull() ?: qIndex
                } else {
                    qIndex
                }

                if (cIdx + 4 > rawCells.size) continue

                val hasOptE = rawCells.size >= cIdx + 6 && (
                    canonicalAnswer(rawCells.getOrNull(cIdx + 6)) != null ||
                    (rawCells.getOrNull(cIdx + 5)?.let { canonicalAnswer(it) == null } == true && rawCells.size >= cIdx + 7)
                )

                val qStem = rawCells[cIdx]
                val optA = rawCells.getOrNull(cIdx + 1) ?: ""
                val optB = rawCells.getOrNull(cIdx + 2) ?: ""
                val optC = rawCells.getOrNull(cIdx + 3) ?: ""
                val optD = rawCells.getOrNull(cIdx + 4) ?: ""
                val optE = if (hasOptE) (rawCells.getOrNull(cIdx + 5) ?: "") else ""

                // Ignore header row if option cells look like headers
                if (optA.equals("Option A", ignoreCase = true) || optA.equals("A", ignoreCase = true)) {
                    continue
                }

                val rawAns = if (hasOptE) rawCells.getOrNull(cIdx + 6) else rawCells.getOrNull(cIdx + 5)
                val rawExp = if (hasOptE) rawCells.getOrNull(cIdx + 7) else rawCells.getOrNull(cIdx + 6)

                val ans = canonicalAnswer(rawAns)
                val exp = rawExp?.takeIf { it.isNotBlank() }

                questions.add(
                    McqQuestion(
                        num = qNum,
                        question = qStem,
                        options = QuestionOptions(a = optA, b = optB, c = optC, d = optD, e = optE),
                        correctAnswer = ans,
                        explanation = exp
                    )
                )
                qIndex++
            }

            if (questions.isNotEmpty()) {
                val metadata = extractMetadata(text)
                return QuestionPaper(
                    metadata = metadata,
                    questions = questions,
                    quickAnswersCount = questions.count { it.correctAnswer != null },
                    explanationsCount = questions.count { !it.explanation.isNullOrBlank() },
                    rawText = text
                )
            }
        }

        // 2. CSV / TSV fallback: Strictly requires an explicit CSV/TSV header row
        val firstLine = lines.firstOrNull()?.lowercase() ?: ""
        val isExplicitCsvHeader = (firstLine.startsWith("question,") || firstLine.startsWith("qno,") || firstLine.startsWith("s.no,") || firstLine.startsWith("#,") || firstLine.startsWith("no,")) &&
                (firstLine.contains("option a") || firstLine.contains("option 1") || firstLine.contains("ans") || firstLine.contains(",a,"))
        val isExplicitTsvHeader = (firstLine.startsWith("question\t") || firstLine.startsWith("qno\t") || firstLine.startsWith("s.no\t") || firstLine.startsWith("#\t")) &&
                (firstLine.contains("option a") || firstLine.contains("option 1") || firstLine.contains("ans") || firstLine.contains("\ta\t"))

        if (isExplicitCsvHeader || isExplicitTsvHeader) {
            val delimiter = if (isExplicitTsvHeader) "\t" else ","
            val questions = mutableListOf<McqQuestion>()
            var qIndex = 1

            for ((lineIdx, line) in lines.withIndex()) {
                if (lineIdx == 0) continue // Skip header
                val parts = if (delimiter == ",") {
                    parseCsvLine(line)
                } else {
                    line.split("\t").map { it.trim() }
                }

                if (parts.size < 5) continue
                val first = parts[0].lowercase()
                if (first in listOf("#", "no", "qno", "s.no", "question", "q")) continue

                var cIdx = 0
                val qNum = if (parts[0].all { it.isDigit() }) {
                    cIdx = 1
                    parts[0].toIntOrNull() ?: qIndex
                } else {
                    qIndex
                }

                if (cIdx + 4 > parts.size) continue

                val hasOptE = parts.size >= cIdx + 6 && (
                    canonicalAnswer(parts.getOrNull(cIdx + 6)) != null ||
                    (parts.getOrNull(cIdx + 5)?.let { canonicalAnswer(it) == null } == true && parts.size >= cIdx + 7)
                )

                val qStem = parts[cIdx]
                val optA = parts.getOrNull(cIdx + 1) ?: ""
                val optB = parts.getOrNull(cIdx + 2) ?: ""
                val optC = parts.getOrNull(cIdx + 3) ?: ""
                val optD = parts.getOrNull(cIdx + 4) ?: ""
                val optE = if (hasOptE) (parts.getOrNull(cIdx + 5) ?: "") else ""

                if (optA.equals("Option A", ignoreCase = true) || optA.equals("A", ignoreCase = true)) continue

                val rawAns = if (hasOptE) parts.getOrNull(cIdx + 6) else parts.getOrNull(cIdx + 5)
                val rawExp = if (hasOptE) parts.getOrNull(cIdx + 7) else parts.getOrNull(cIdx + 6)

                questions.add(
                    McqQuestion(
                        num = qNum,
                        question = qStem,
                        options = QuestionOptions(a = optA, b = optB, c = optC, d = optD, e = optE),
                        correctAnswer = canonicalAnswer(rawAns),
                        explanation = rawExp?.takeIf { it.isNotBlank() }
                    )
                )
                qIndex++
            }

            if (questions.size >= 2) {
                val metadata = extractMetadata(text)
                return QuestionPaper(
                    metadata = metadata,
                    questions = questions,
                    quickAnswersCount = questions.count { it.correctAnswer != null },
                    explanationsCount = questions.count { !it.explanation.isNullOrBlank() },
                    rawText = text
                )
            }
        }

        return null
    }

    private fun parseCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        var cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '\"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                    cur.append('\"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                tokens.add(cur.toString().trim())
                cur = StringBuilder()
            } else {
                cur.append(ch)
            }
            i++
        }
        tokens.add(cur.toString().trim())
        return tokens
    }
}
