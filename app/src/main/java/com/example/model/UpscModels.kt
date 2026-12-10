package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class ExamMode(val code: String, val label: String) {
    STANDARD("STANDARD", "Standard ExamSet"),
    UPSC_CSE("UPSC_CSE", "UPSC CSE Mode");

    companion object {
        fun fromCode(raw: String?): ExamMode {
            val norm = raw?.trim()?.uppercase() ?: return STANDARD
            return entries.firstOrNull { it.code == norm || it.name == norm } ?: STANDARD
        }
    }
}

enum class UpscPaperTarget(val code: String, val label: String, val subtitle: String) {
    GS_PAPER_I("GS_PAPER_I", "General Studies", "Paper I"),
    CSAT_PAPER_II("CSAT_PAPER_II", "CSAT", "Paper II");

    companion object {
        fun fromCode(raw: String?): UpscPaperTarget {
            val norm = raw?.trim()?.uppercase() ?: return GS_PAPER_I
            return entries.firstOrNull { it.code == norm || it.name == norm } ?: GS_PAPER_I
        }
    }
}

enum class UpscCustomGoalId(
    val code: String,
    val label: String,
    val subtitle: String,
    val defaultCount: Int,
    val defaultDurationMinutes: Int
) {
    FULL_MOCK("FULL_MOCK", "Full Mock", "Standard full-length exam simulation", 100, 120),
    MINI_MOCK("MINI_MOCK", "Mini Mock", "Half-length timed mixed test", 50, 60),
    QUICK_PRACTICE("QUICK_PRACTICE", "Quick Practice", "Short focused sprint", 15, 20),
    SUBJECT_DRILL("SUBJECT_DRILL", "Subject Drill", "Filter by single Prelims subject", 25, 30),
    TOPIC_DRILL("TOPIC_DRILL", "Topic Drill", "Narrow down to a specific topic", 15, 20),
    REVISE_MISTAKES("REVISE_MISTAKES", "Revise Mistakes", "Unresolved errors & wrong attempts", 25, 30),
    ONLY_NEW("ONLY_NEW", "Only New", "Questions not attempted yet", 25, 30),
    BOOKMARKS("BOOKMARKS", "Bookmarked Qs", "Your saved UPSC bookmarks", 25, 30)
}

enum class UpscSyllabusModuleId(
    val code: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>
) {
    NCERT_6_12(
        "NCERT_6_12",
        "NCERT (Classes 6–12)",
        "Foundational History, Geography, Polity, Economy & Science imports",
        listOf("ncert", "class 6", "class 7", "class 8", "class 9", "class 10", "class 11", "class 12", "foundation")
    ),
    CONSTITUTION_INDIA(
        "CONSTITUTION_INDIA",
        "Constitution of India",
        "Articles, Schedules, Amendments, DPSP & Fundamental Rights",
        listOf("constitution", "article", "schedule", "amendment", "preamble", "polity", "parliament", "fundamental right", "dpsp")
    ),
    MAPS_RIVERS(
        "MAPS_RIVERS",
        "Maps & River Journeys",
        "Drainage systems, passes, wetlands, Biosphere & Ramsar sites",
        listOf("map", "river", "tributary", "drainage", "mountain", "pass", "ganga", "indus", "brahmaputra", "godavari", "ramsar", "national park", "biosphere")
    ),
    CSAT_NOTES(
        "CSAT_NOTES",
        "CSAT Notes",
        "Paper II comprehension frameworks, quant formulas & reasoning",
        listOf("csat", "paper ii", "comprehension", "aptitude", "reasoning", "permutation", "syllogism", "number system")
    ),
    MAINS_NOTES(
        "MAINS_NOTES",
        "Mains Notes",
        "GS I–IV structured frameworks, committees & case notes",
        listOf("mains", "gs1", "gs2", "gs3", "gs4", "ethics", "governance", "essay", "committee")
    ),
    QUOTES_BANK(
        "QUOTES_BANK",
        "Quotes Bank",
        "Thinkers, constitutional debates & essay introductions",
        listOf("quote", "quotations", "thinker", "gandhi", "ambedkar", "tagore", "philosophy", "essay")
    )
}

data class UpscSubjectDefinition(
    val id: String,
    val name: String,
    val paper: UpscPaperTarget,
    val topics: List<String>,
    val keywords: List<String> = emptyList()
)

val UPSC_PRELIMS_SUBJECTS: List<UpscSubjectDefinition> = listOf(
    UpscSubjectDefinition(
        id = "polity",
        name = "Indian Polity & Governance",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Historical Background & Making",
            "Preamble & Salient Features",
            "Fundamental Rights, DPSP & Duties",
            "Parliament & State Legislatures",
            "Union & State Executive",
            "Judiciary & Constitutional Bodies",
            "Federalism & Local Government"
        ),
        keywords = listOf("polity", "constitution", "parliament", "supreme court", "fundamental right", "dpsp", "president", "governor", "panchayat", "municipality", "schedule", "article")
    ),
    UpscSubjectDefinition(
        id = "economy",
        name = "Economy & Social Development",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "National Income & Fiscal Policy",
            "Monetary Policy & Banking (RBI)",
            "Inflation, Markets & External Sector",
            "Agriculture, Subsidies & Food Security",
            "Infrastructure & Budget Trends"
        ),
        keywords = listOf("economy", "fiscal", "rbi", "monetary", "repo", "inflation", "gdp", "budget", "gst", "msp", "bop", "forex", "sebi")
    ),
    UpscSubjectDefinition(
        id = "modern_history",
        name = "Modern History & National Movement",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Advent of Europeans & 1857",
            "Socio-Religious Reform Movements",
            "Moderate & Extremist Phases",
            "Gandhian Mass Movements",
            "Constitutional Acts & Independence"
        ),
        keywords = listOf("modern history", "1857", "congress", "gandhi", "swadeshi", "non-cooperation", "civil disobedience", "quit india", "viceroy", "governor-general", "national movement", "charter act")
    ),
    UpscSubjectDefinition(
        id = "ancient_medieval_art",
        name = "Ancient, Medieval & Art & Culture",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Indus Valley, Vedic & Mahajanapadas",
            "Mauryan & Gupta Empires",
            "Buddhism, Jainism & Philosophy",
            "Bhakti & Sufi Movements",
            "Temple Architecture, Paintings & UNESCO"
        ),
        keywords = listOf("ancient", "medieval", "art", "culture", "indus", "harappa", "vedic", "maurya", "ashoka", "gupta", "buddhism", "jainism", "bhakti", "sufi", "temple", "nagara", "dravidian", "mughal", "chola")
    ),
    UpscSubjectDefinition(
        id = "geography",
        name = "Geography (India & World)",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Geomorphology & Climatology",
            "Oceanography & El Nino/Monsoon",
            "Indian Physiography & Drainage Systems",
            "Soils, Vegetation & Agriculture",
            "Minerals, Energy & World Mapping"
        ),
        keywords = listOf("geography", "monsoon", "el nino", "river", "tributary", "himalaya", "plateau", "soil", "latitudinal", "cyclone", "ocean", "current", "mineral")
    ),
    UpscSubjectDefinition(
        id = "environment",
        name = "Environment, Ecology & Climate",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Ecosystems & Biodiversity Conservation",
            "Protected Areas, Ramsar & Tiger Reserves",
            "Environmental Legislation (WPA, EPA, FCA)",
            "Climate Conventions (UNFCCC, CBD, CITES)",
            "Pollution & Renewable Transition"
        ),
        keywords = listOf("environment", "ecology", "biodiversity", "ramsar", "tiger reserve", "national park", "biosphere", "wildlife protection", "unfccc", "cop", "cites", "iucn", "wetland", "carbon")
    ),
    UpscSubjectDefinition(
        id = "science_tech",
        name = "Science & Technology",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "Space Missions & Defence Tech",
            "Biotechnology, CRISPR & Vaccines",
            "AI, Quantum & Semiconductors",
            "Energy & Nuclear Technology"
        ),
        keywords = listOf("science", "space", "isro", "satellite", "crispr", "mrna", "vaccine", "quantum", "semiconductor", "nuclear", "biotech", "gene")
    ),
    UpscSubjectDefinition(
        id = "current_ir",
        name = "International Relations & Current Affairs",
        paper = UpscPaperTarget.GS_PAPER_I,
        topics = listOf(
            "UN, Multilateral Groupings & Treaties",
            "India & Neighbourhood",
            "Government Schemes & Indices"
        ),
        keywords = listOf("international", "un ", "united nations", "g20", "brics", "quad", "asean", "bimstec", "treaty", "scheme", "yojana", "current affairs", "index")
    ),
    UpscSubjectDefinition(
        id = "csat_comprehension",
        name = "CSAT Reading Comprehension",
        paper = UpscPaperTarget.CSAT_PAPER_II,
        topics = listOf("Main Idea & Inference", "Assumption & Corollary", "Tone & Critical Reasoning"),
        keywords = listOf("passage", "comprehension", "inference", "assumption", "corollary", "csat")
    ),
    UpscSubjectDefinition(
        id = "csat_quant",
        name = "CSAT Quantitative Aptitude",
        paper = UpscPaperTarget.CSAT_PAPER_II,
        topics = listOf("Number System & Divisibility", "Permutations & Probability", "Percentages, Ratio & Work"),
        keywords = listOf("quant", "number system", "divisible", "remainder", "permutation", "combination", "probability", "percentage", "ratio", "average")
    ),
    UpscSubjectDefinition(
        id = "csat_reasoning",
        name = "CSAT Logical Reasoning & Data",
        paper = UpscPaperTarget.CSAT_PAPER_II,
        topics = listOf("Data Sufficiency", "Syllogism & Statements", "Arrangements & Series"),
        keywords = listOf("reasoning", "syllogism", "statement-i", "data sufficiency", "seating", "series", "coding", "direction")
    )
)

data class UpscCountdownInfo(
    val targetYear: Int,
    val targetDateLabel: String,
    val daysRemaining: Long,
    val isPast: Boolean
)

data class UpscStructuredSolution(
    val concept: String,
    val optionByOption: String,
    val remember: String
)

data class UpscPyqItem(
    val paperId: Long,
    val paperTitle: String,
    val question: McqQuestion,
    val questionKey: String,
    val year: Int?,
    val paperTarget: UpscPaperTarget,
    val subjectId: String,
    val subjectName: String,
    val isBookmarked: Boolean,
    val isResolvedMistake: Boolean
)

data class UpscCustomTestConfig(
    val paperTarget: UpscPaperTarget = UpscPaperTarget.GS_PAPER_I,
    val goal: UpscCustomGoalId = UpscCustomGoalId.QUICK_PRACTICE,
    val subjectId: String = "ALL",
    val topic: String = "ALL",
    val questionCount: Int = 15,
    val timed: Boolean = true,
    val durationMinutes: Int = 20,
    val shuffleOptions: Boolean = false
)

data class UpscSyllabusModuleSummary(
    val module: UpscSyllabusModuleId,
    val matchingPapersCount: Int,
    val matchingNotesCount: Int,
    val matchingDocumentsCount: Int,
    val matchingPaperIds: List<Long>,
    val matchingNoteIds: List<Long>,
    val matchingDocIds: List<String>
)

data class SecondThoughtEntry(
    val questionNum: Int,
    val initialAnswer: String,
    val finalAnswer: String,
    val initialWasCorrect: Boolean,
    val finalIsCorrect: Boolean,
    val changedAt: Long = System.currentTimeMillis()
) {
    val outcome: String
        get() = when {
            !initialWasCorrect && finalIsCorrect -> "HELPED"
            initialWasCorrect && !finalIsCorrect -> "HURT"
            else -> "NEUTRAL"
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("questionNum", questionNum)
        put("initialAnswer", initialAnswer)
        put("finalAnswer", finalAnswer)
        put("initialWasCorrect", initialWasCorrect)
        put("finalIsCorrect", finalIsCorrect)
        put("changedAt", changedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): SecondThoughtEntry = SecondThoughtEntry(
            questionNum = obj.optInt("questionNum", 0),
            initialAnswer = obj.optString("initialAnswer", ""),
            finalAnswer = obj.optString("finalAnswer", ""),
            initialWasCorrect = obj.optBoolean("initialWasCorrect", false),
            finalIsCorrect = obj.optBoolean("finalIsCorrect", false),
            changedAt = obj.optLong("changedAt", 0L)
        )
    }
}

data class UpscProfileState(
    val targetYear: Int = 2026,
    val preferredPaper: UpscPaperTarget = UpscPaperTarget.GS_PAPER_I,
    val resolvedMistakeKeys: Set<String> = emptySet(),
    val bookmarkedQuestionKeys: Set<String> = emptySet(),
    val secondThoughtsByAttemptKey: Map<String, List<SecondThoughtEntry>> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("targetYear", targetYear)
        put("preferredPaper", preferredPaper.code)
        put("resolvedMistakeKeys", JSONArray(resolvedMistakeKeys.toList().sorted()))
        put("bookmarkedQuestionKeys", JSONArray(bookmarkedQuestionKeys.toList().sorted()))
        val stObj = JSONObject()
        secondThoughtsByAttemptKey.forEach { (attemptKey, list) ->
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            stObj.put(attemptKey, arr)
        }
        put("secondThoughtsByAttemptKey", stObj)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpscProfileState {
            if (obj == null) return UpscProfileState()
            val resolved = mutableSetOf<String>()
            obj.optJSONArray("resolvedMistakeKeys")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { resolved.add(it) }
                }
            }
            val bookmarks = mutableSetOf<String>()
            obj.optJSONArray("bookmarkedQuestionKeys")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { bookmarks.add(it) }
                }
            }
            val stMap = mutableMapOf<String, List<SecondThoughtEntry>>()
            obj.optJSONObject("secondThoughtsByAttemptKey")?.let { stObj ->
                val keys = stObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = stObj.optJSONArray(key) ?: continue
                    val list = mutableListOf<SecondThoughtEntry>()
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { list.add(SecondThoughtEntry.fromJson(it)) }
                    }
                    if (list.isNotEmpty()) stMap[key] = list
                }
            }
            return UpscProfileState(
                targetYear = obj.optInt("targetYear", 2026).coerceIn(2024, 2040),
                preferredPaper = UpscPaperTarget.fromCode(obj.optString("preferredPaper")),
                resolvedMistakeKeys = resolved,
                bookmarkedQuestionKeys = bookmarks,
                secondThoughtsByAttemptKey = stMap,
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        fun mergeForRestore(existing: UpscProfileState, incoming: UpscProfileState): UpscProfileState {
            val newest = if (incoming.updatedAt >= existing.updatedAt) incoming else existing
            val mergedSt = existing.secondThoughtsByAttemptKey.toMutableMap()
            incoming.secondThoughtsByAttemptKey.forEach { (k, v) ->
                if (!mergedSt.containsKey(k) || v.size > (mergedSt[k]?.size ?: 0)) {
                    mergedSt[k] = v
                }
            }
            return UpscProfileState(
                targetYear = newest.targetYear,
                preferredPaper = newest.preferredPaper,
                resolvedMistakeKeys = existing.resolvedMistakeKeys + incoming.resolvedMistakeKeys,
                bookmarkedQuestionKeys = existing.bookmarkedQuestionKeys + incoming.bookmarkedQuestionKeys,
                secondThoughtsByAttemptKey = mergedSt,
                updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
            )
        }
    }
}

data class UpscSubjectWeightageEntry(
    val subjectId: String,
    val subjectName: String,
    val paperTarget: UpscPaperTarget,
    val totalQuestions: Int,
    val sharePercent: Int,
    val attemptedQuestions: Int,
    val correctQuestions: Int,
    val accuracyPercent: Int
)

data class UpscYearTrendEntry(
    val year: Int,
    val gsCount: Int,
    val csatCount: Int,
    val totalCount: Int
)

data class UpscRepeatConceptEntry(
    val concept: String,
    val frequency: Int,
    val questionKeys: List<String>,
    val sampleQuestionPreview: String
)

data class UpscSecondThoughtSummary(
    val totalChanges: Int = 0,
    val helpedCount: Int = 0,
    val hurtCount: Int = 0,
    val neutralCount: Int = 0
) {
    val netDeltaCount: Int get() = helpedCount - hurtCount
}

data class UpscPrelimsAnalyticsSummary(
    val totalIndexedQuestions: Int = 0,
    val pyqQuestionsCount: Int = 0,
    val subjectWeightage: List<UpscSubjectWeightageEntry> = emptyList(),
    val yearlyTrends: List<UpscYearTrendEntry> = emptyList(),
    val repeatConcepts: List<UpscRepeatConceptEntry> = emptyList(),
    val secondThoughtSummary: UpscSecondThoughtSummary = UpscSecondThoughtSummary()
)

enum class UpscDueAgainReason(val label: String) {
    BOTH("Mistake + Bookmark"),
    UNRESOLVED_MISTAKE("Unresolved Mistake"),
    BOOKMARKED("Bookmarked")
}

data class UpscDueAgainItem(
    val paperId: Long,
    val paperTitle: String,
    val question: McqQuestion,
    val questionKey: String,
    val paperTarget: UpscPaperTarget,
    val subjectId: String,
    val subjectName: String,
    val year: Int?,
    val reason: UpscDueAgainReason,
    val lastWrongAttemptAt: Long?,
    val isBookmarked: Boolean,
    val isUnresolvedMistake: Boolean
)

