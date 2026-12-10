export type ExamMode = 'STANDARD' | 'UPSC_CSE';

export type UpscPaperTarget = 'GS_PAPER_I' | 'CSAT_PAPER_II';

export type UpscCustomGoalId =
  | 'FULL_MOCK'
  | 'MINI_MOCK'
  | 'QUICK_PRACTICE'
  | 'SUBJECT_DRILL'
  | 'TOPIC_DRILL'
  | 'REVISE_MISTAKES'
  | 'ONLY_NEW'
  | 'BOOKMARKS';

export type UpscSyllabusModuleId =
  | 'NCERT_6_12'
  | 'CONSTITUTION_INDIA'
  | 'MAPS_RIVERS'
  | 'CSAT_NOTES'
  | 'MAINS_NOTES'
  | 'QUOTES_BANK';

export interface SecondThoughtEntry {
  questionNum: number;
  initialAnswer: string;
  finalAnswer: string;
  initialWasCorrect: boolean;
  finalIsCorrect: boolean;
  changedAt: number;
}

export type SecondThoughtOutcome = 'HELPED' | 'HURT' | 'NEUTRAL';

export function getSecondThoughtOutcome(entry: SecondThoughtEntry): SecondThoughtOutcome {
  if (!entry.initialWasCorrect && entry.finalIsCorrect) return 'HELPED';
  if (entry.initialWasCorrect && !entry.finalIsCorrect) return 'HURT';
  return 'NEUTRAL';
}

export interface UpscSubjectWeightageEntry {
  subjectId: string;
  subjectName: string;
  paperTarget: UpscPaperTarget;
  totalQuestions: number;
  sharePercent: number;
  attemptedQuestions: number;
  correctQuestions: number;
  accuracyPercent: number;
}

export interface UpscYearTrendEntry {
  year: number;
  gsCount: number;
  csatCount: number;
  totalCount: number;
}

export interface UpscRepeatConceptEntry {
  concept: string;
  frequency: number;
  questionKeys: string[];
  sampleQuestionPreview: string;
}

export interface UpscSecondThoughtSummary {
  totalChanges: number;
  helpedCount: number;
  hurtCount: number;
  neutralCount: number;
  netDeltaCount: number;
}

export interface UpscPrelimsAnalyticsSummary {
  totalIndexedQuestions: number;
  pyqQuestionsCount: number;
  subjectWeightage: UpscSubjectWeightageEntry[];
  yearlyTrends: UpscYearTrendEntry[];
  repeatConcepts: UpscRepeatConceptEntry[];
  secondThoughtSummary: UpscSecondThoughtSummary;
}

export type UpscDueAgainReason = 'BOTH' | 'UNRESOLVED_MISTAKE' | 'BOOKMARKED';

export interface UpscDueAgainItem {
  paperId: string;
  paperTitle: string;
  question: import('./exam').QuestionItem;
  questionKey: string;
  paperTarget: UpscPaperTarget;
  subjectId: string;
  subjectName: string;
  year: number | null;
  reason: UpscDueAgainReason;
  lastWrongAttemptAt: number | null;
  isBookmarked: boolean;
  isUnresolvedMistake: boolean;
}

export interface UpscProfileState {
  targetYear: number;
  preferredPaper: UpscPaperTarget;
  resolvedMistakeKeys: string[];
  bookmarkedQuestionKeys: string[];
  secondThoughtsByAttemptKey: Record<string, SecondThoughtEntry[]>;
  updatedAt: number;
}

export function createDefaultUpscProfileState(): UpscProfileState {
  return {
    targetYear: 2026,
    preferredPaper: 'GS_PAPER_I',
    resolvedMistakeKeys: [],
    bookmarkedQuestionKeys: [],
    secondThoughtsByAttemptKey: {},
    updatedAt: Date.now(),
  };
}

export function mergeUpscProfileStates(
  existing: UpscProfileState,
  incoming: UpscProfileState
): UpscProfileState {
  const newest = incoming.updatedAt >= existing.updatedAt ? incoming : existing;
  const resolved = Array.from(
    new Set([...existing.resolvedMistakeKeys, ...incoming.resolvedMistakeKeys])
  ).sort();
  const bookmarks = Array.from(
    new Set([...existing.bookmarkedQuestionKeys, ...incoming.bookmarkedQuestionKeys])
  ).sort();
  const stMap: Record<string, SecondThoughtEntry[]> = {
    ...existing.secondThoughtsByAttemptKey,
  };
  for (const [k, v] of Object.entries(incoming.secondThoughtsByAttemptKey || {})) {
    if (!stMap[k] || v.length > stMap[k].length) {
      stMap[k] = v;
    }
  }
  return {
    targetYear: newest.targetYear,
    preferredPaper: newest.preferredPaper,
    resolvedMistakeKeys: resolved,
    bookmarkedQuestionKeys: bookmarks,
    secondThoughtsByAttemptKey: stMap,
    updatedAt: Math.max(existing.updatedAt, incoming.updatedAt),
  };
}

export interface UpscSubjectDefinition {
  id: string;
  name: string;
  paper: UpscPaperTarget;
  topics: string[];
  keywords: string[];
}

export interface UpscCustomGoalDefinition {
  id: UpscCustomGoalId;
  label: string;
  subtitle: string;
  defaultCount: number;
  defaultDurationMinutes: number;
}

export const UPSC_CUSTOM_GOALS: UpscCustomGoalDefinition[] = [
  { id: 'FULL_MOCK', label: 'Full Mock', subtitle: 'Standard full-length exam simulation', defaultCount: 100, defaultDurationMinutes: 120 },
  { id: 'MINI_MOCK', label: 'Mini Mock', subtitle: 'Half-length timed mixed test', defaultCount: 50, defaultDurationMinutes: 60 },
  { id: 'QUICK_PRACTICE', label: 'Quick Practice', subtitle: 'Short focused sprint', defaultCount: 15, defaultDurationMinutes: 20 },
  { id: 'SUBJECT_DRILL', label: 'Subject Drill', subtitle: 'Filter by single Prelims subject', defaultCount: 25, defaultDurationMinutes: 30 },
  { id: 'TOPIC_DRILL', label: 'Topic Drill', subtitle: 'Narrow down to a specific topic', defaultCount: 15, defaultDurationMinutes: 20 },
  { id: 'REVISE_MISTAKES', label: 'Revise Mistakes', subtitle: 'Unresolved errors & wrong attempts', defaultCount: 25, defaultDurationMinutes: 30 },
  { id: 'ONLY_NEW', label: 'Only New', subtitle: 'Questions not attempted yet', defaultCount: 25, defaultDurationMinutes: 30 },
  { id: 'BOOKMARKS', label: 'Bookmarked Qs', subtitle: 'Your saved UPSC bookmarks', defaultCount: 25, defaultDurationMinutes: 30 },
];

export interface UpscSyllabusModuleDefinition {
  id: UpscSyllabusModuleId;
  title: string;
  subtitle: string;
  keywords: string[];
}

export const UPSC_SYLLABUS_MODULES: UpscSyllabusModuleDefinition[] = [
  {
    id: 'NCERT_6_12',
    title: 'NCERT (Classes 6–12)',
    subtitle: 'Foundational History, Geography, Polity, Economy & Science imports',
    keywords: ['ncert', 'class 6', 'class 7', 'class 8', 'class 9', 'class 10', 'class 11', 'class 12', 'foundation'],
  },
  {
    id: 'CONSTITUTION_INDIA',
    title: 'Constitution of India',
    subtitle: 'Articles, Schedules, Amendments, DPSP & Fundamental Rights',
    keywords: ['constitution', 'article', 'schedule', 'amendment', 'preamble', 'polity', 'parliament', 'fundamental right', 'dpsp'],
  },
  {
    id: 'MAPS_RIVERS',
    title: 'Maps & River Journeys',
    subtitle: 'Drainage systems, passes, wetlands, Biosphere & Ramsar sites',
    keywords: ['map', 'river', 'tributary', 'drainage', 'mountain', 'pass', 'ganga', 'indus', 'brahmaputra', 'godavari', 'ramsar', 'national park', 'biosphere'],
  },
  {
    id: 'CSAT_NOTES',
    title: 'CSAT Notes',
    subtitle: 'Paper II comprehension frameworks, quant formulas & reasoning',
    keywords: ['csat', 'paper ii', 'comprehension', 'aptitude', 'reasoning', 'permutation', 'syllogism', 'number system'],
  },
  {
    id: 'MAINS_NOTES',
    title: 'Mains Notes',
    subtitle: 'GS I–IV structured frameworks, committees & case notes',
    keywords: ['mains', 'gs1', 'gs2', 'gs3', 'gs4', 'ethics', 'governance', 'essay', 'committee'],
  },
  {
    id: 'QUOTES_BANK',
    title: 'Quotes Bank',
    subtitle: 'Thinkers, constitutional debates & essay introductions',
    keywords: ['quote', 'quotations', 'thinker', 'gandhi', 'ambedkar', 'tagore', 'philosophy', 'essay'],
  },
];

export const UPSC_PRELIMS_SUBJECTS: UpscSubjectDefinition[] = [
  {
    id: 'polity',
    name: 'Indian Polity & Governance',
    paper: 'GS_PAPER_I',
    topics: [
      'Historical Background & Making',
      'Preamble & Salient Features',
      'Fundamental Rights, DPSP & Duties',
      'Parliament & State Legislatures',
      'Union & State Executive',
      'Judiciary & Constitutional Bodies',
      'Federalism & Local Government',
    ],
    keywords: ['polity', 'constitution', 'parliament', 'supreme court', 'fundamental right', 'dpsp', 'president', 'governor', 'panchayat', 'municipality', 'schedule', 'article'],
  },
  {
    id: 'economy',
    name: 'Economy & Social Development',
    paper: 'GS_PAPER_I',
    topics: [
      'National Income & Fiscal Policy',
      'Monetary Policy & Banking (RBI)',
      'Inflation, Markets & External Sector',
      'Agriculture, Subsidies & Food Security',
      'Infrastructure & Budget Trends',
    ],
    keywords: ['economy', 'fiscal', 'rbi', 'monetary', 'repo', 'inflation', 'gdp', 'budget', 'gst', 'msp', 'bop', 'forex', 'sebi'],
  },
  {
    id: 'modern_history',
    name: 'Modern History & National Movement',
    paper: 'GS_PAPER_I',
    topics: [
      'Advent of Europeans & 1857',
      'Socio-Religious Reform Movements',
      'Moderate & Extremist Phases',
      'Gandhian Mass Movements',
      'Constitutional Acts & Independence',
    ],
    keywords: ['modern history', '1857', 'congress', 'gandhi', 'swadeshi', 'non-cooperation', 'civil disobedience', 'quit india', 'viceroy', 'governor-general', 'national movement', 'charter act'],
  },
  {
    id: 'ancient_medieval_art',
    name: 'Ancient, Medieval & Art & Culture',
    paper: 'GS_PAPER_I',
    topics: [
      'Indus Valley, Vedic & Mahajanapadas',
      'Mauryan & Gupta Empires',
      'Buddhism, Jainism & Philosophy',
      'Bhakti & Sufi Movements',
      'Temple Architecture, Paintings & UNESCO',
    ],
    keywords: ['ancient', 'medieval', 'art', 'culture', 'indus', 'harappa', 'vedic', 'maurya', 'ashoka', 'gupta', 'buddhism', 'jainism', 'bhakti', 'sufi', 'temple', 'nagara', 'dravidian', 'mughal', 'chola'],
  },
  {
    id: 'geography',
    name: 'Geography (India & World)',
    paper: 'GS_PAPER_I',
    topics: [
      'Geomorphology & Climatology',
      'Oceanography & El Nino/Monsoon',
      'Indian Physiography & Drainage Systems',
      'Soils, Vegetation & Agriculture',
      'Minerals, Energy & World Mapping',
    ],
    keywords: ['geography', 'monsoon', 'el nino', 'river', 'tributary', 'himalaya', 'plateau', 'soil', 'latitudinal', 'cyclone', 'ocean', 'current', 'mineral'],
  },
  {
    id: 'environment',
    name: 'Environment, Ecology & Climate',
    paper: 'GS_PAPER_I',
    topics: [
      'Ecosystems & Biodiversity Conservation',
      'Protected Areas, Ramsar & Tiger Reserves',
      'Environmental Legislation (WPA, EPA, FCA)',
      'Climate Conventions (UNFCCC, CBD, CITES)',
      'Pollution & Renewable Transition',
    ],
    keywords: ['environment', 'ecology', 'biodiversity', 'ramsar', 'tiger reserve', 'national park', 'biosphere', 'wildlife protection', 'unfccc', 'cop', 'cites', 'iucn', 'wetland', 'carbon'],
  },
  {
    id: 'science_tech',
    name: 'Science & Technology',
    paper: 'GS_PAPER_I',
    topics: [
      'Space Missions & Defence Tech',
      'Biotechnology, CRISPR & Vaccines',
      'AI, Quantum & Semiconductors',
      'Energy & Nuclear Technology',
    ],
    keywords: ['science', 'space', 'isro', 'satellite', 'crispr', 'mrna', 'vaccine', 'quantum', 'semiconductor', 'nuclear', 'biotech', 'gene'],
  },
  {
    id: 'current_ir',
    name: 'International Relations & Current Affairs',
    paper: 'GS_PAPER_I',
    topics: [
      'UN, Multilateral Groupings & Treaties',
      'India & Neighbourhood',
      'Government Schemes & Indices',
    ],
    keywords: ['international', 'un ', 'united nations', 'g20', 'brics', 'quad', 'asean', 'bimstec', 'treaty', 'scheme', 'yojana', 'current affairs', 'index'],
  },
  {
    id: 'csat_comprehension',
    name: 'CSAT Reading Comprehension',
    paper: 'CSAT_PAPER_II',
    topics: ['Main Idea & Inference', 'Assumption & Corollary', 'Tone & Critical Reasoning'],
    keywords: ['passage', 'comprehension', 'inference', 'assumption', 'corollary', 'csat'],
  },
  {
    id: 'csat_quant',
    name: 'CSAT Quantitative Aptitude',
    paper: 'CSAT_PAPER_II',
    topics: ['Number System & Divisibility', 'Permutations & Probability', 'Percentages, Ratio & Work'],
    keywords: ['quant', 'number system', 'divisible', 'remainder', 'permutation', 'combination', 'probability', 'percentage', 'ratio', 'average'],
  },
  {
    id: 'csat_reasoning',
    name: 'CSAT Logical Reasoning & Data',
    paper: 'CSAT_PAPER_II',
    topics: ['Data Sufficiency', 'Syllogism & Statements', 'Arrangements & Series'],
    keywords: ['reasoning', 'syllogism', 'statement-i', 'data sufficiency', 'seating', 'series', 'coding', 'direction'],
  },
];
