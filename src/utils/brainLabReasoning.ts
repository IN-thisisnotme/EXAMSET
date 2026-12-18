import { randInt, type RngFn, shuffled } from './brainLabMemoryAndAttention';

export type SyllogismQuantifier = 'ALL' | 'NO' | 'SOME' | 'SOME_NOT';

export interface SyllogismStatement {
  quantifier: SyllogismQuantifier;
  subjectIdx: number;
  predicateIdx: number;
}

export type SyllogismAnswer = 'ONLY_I' | 'ONLY_II' | 'BOTH' | 'EITHER' | 'NEITHER';

export const SYLLOGISM_ANSWER_LABELS: Record<SyllogismAnswer, string> = {
  ONLY_I: 'Only Conclusion I follows',
  ONLY_II: 'Only Conclusion II follows',
  BOTH: 'Both I and II follow',
  EITHER: 'Either I or II follows',
  NEITHER: 'Neither I nor II follows',
};

export interface SyllogismVerification {
  conclusionIFollows: boolean;
  conclusionIIFollows: boolean;
  eitherOrValid: boolean;
  answer: SyllogismAnswer;
  explanation: string;
}

export interface SyllogismPuzzle {
  terms: string[];
  premises: SyllogismStatement[];
  conclusionI: SyllogismStatement;
  conclusionII: SyllogismStatement;
  verification: SyllogismVerification;
}

export function formatSyllogismStatement(stmt: SyllogismStatement, terms: string[]): string {
  const s = terms[stmt.subjectIdx] || 'A';
  const p = terms[stmt.predicateIdx] || 'B';
  switch (stmt.quantifier) {
    case 'ALL':
      return `All ${s} are ${p}`;
    case 'NO':
      return `No ${s} is ${p}`;
    case 'SOME':
      return `Some ${s} are ${p}`;
    case 'SOME_NOT':
      return `Some ${s} are not ${p}`;
  }
}

const TERM_GROUPS: string[][] = [
  ['Judges', 'Lawyers', 'Scholars', 'Orators'],
  ['Photons', 'Waves', 'Particles', 'Signals'],
  ['Sensors', 'Relays', 'Circuits', 'Modules'],
  ['Novels', 'Essays', 'Poems', 'Journals'],
  ['Atoms', 'Ions', 'Radicals', 'Catalysts'],
  ['Matrices', 'Vectors', 'Tensors', 'Scalars'],
];

function trailingZeroBitIndex(mask: number): number {
  let idx = 0;
  let m = mask;
  while ((m & 1) === 0 && idx < 31) {
    m >>= 1;
    idx++;
  }
  return idx;
}

export function verifySyllogism(
  terms: string[],
  premises: SyllogismStatement[],
  conclusionI: SyllogismStatement,
  conclusionII: SyllogismStatement
): SyllogismVerification | null {
  const termCount = Math.max(3, Math.min(4, terms.length));
  const regionCount = 1 << termCount;
  const allRegionsMask = (1 << regionCount) - 1;

  const maskFor = (stmt: SyllogismStatement, positivePredicate: boolean): number => {
    let mask = 0;
    for (let r = 0; r < regionCount; r++) {
      const inS = ((r >> stmt.subjectIdx) & 1) === 1;
      const inP = ((r >> stmt.predicateIdx) & 1) === 1;
      if (inS && (positivePredicate ? inP : !inP)) {
        mask |= 1 << r;
      }
    }
    return mask;
  };

  let allowedMask = allRegionsMask;
  const existentialReqMasks: number[] = [];

  for (const p of premises) {
    if (p.quantifier === 'ALL') {
      allowedMask &= ~maskFor(p, false);
    } else if (p.quantifier === 'NO') {
      allowedMask &= ~maskFor(p, true);
    } else if (p.quantifier === 'SOME') {
      existentialReqMasks.push(maskFor(p, true));
    } else {
      existentialReqMasks.push(maskFor(p, false));
    }
  }

  for (const req of existentialReqMasks) {
    if ((req & allowedMask) === 0) return null;
  }

  for (let tIdx = 0; tIdx < termCount; tIdx++) {
    let termAllowed = 0;
    for (let r = 0; r < regionCount; r++) {
      if (((r >> tIdx) & 1) === 1 && ((allowedMask >> r) & 1) === 1) {
        termAllowed |= 1 << r;
      }
    }
    if (termAllowed === 0) return null;
  }

  const describeRegion = (region: number): string => {
    const inside: string[] = [];
    const outside: string[] = [];
    for (let i = 0; i < termCount; i++) {
      if (((region >> i) & 1) === 1) inside.push(terms[i]);
      else outside.push(terms[i]);
    }
    const inStr = inside.length === 0 ? 'None' : inside.join(' ∩ ');
    const outStr = outside.length === 0 ? '' : ` (outside ${outside.join(', ')})`;
    return `[${inStr}${outStr}]`;
  };

  const evaluateConclusion = (conc: SyllogismStatement): [boolean, string] => {
    const label = formatSyllogismStatement(conc, terms);
    if (conc.quantifier === 'ALL' || conc.quantifier === 'NO') {
      const forbidMask = maskFor(conc, conc.quantifier === 'NO');
      const counterRegions = allowedMask & forbidMask;
      if (counterRegions === 0) {
        return [
          true,
          `${label} holds in all Venn subsets because every counterexample region is ruled out by the universal premises.`,
        ];
      }
      const witness = trailingZeroBitIndex(counterRegions);
      return [
        false,
        `${label} does NOT necessarily follow. Counterexample Venn subset ${describeRegion(witness)} satisfies all premises while violating the conclusion.`,
      ];
    }

    const targetMask = maskFor(conc, conc.quantifier === 'SOME');
    const forced = existentialReqMasks.some((req) => {
      const active = req & allowedMask;
      return active !== 0 && (active & ~targetMask) === 0;
    });
    if (forced) {
      return [
        true,
        `${label} necessarily follows because an existential premise forces at least one element inside the target Venn intersection.`,
      ];
    }

    const witnessNotes: string[] = [];
    for (const req of existentialReqMasks) {
      const safe = req & allowedMask & ~targetMask;
      if (safe !== 0) {
        const desc = describeRegion(trailingZeroBitIndex(safe));
        if (!witnessNotes.includes(desc)) witnessNotes.push(desc);
      }
    }
    const fallback = allowedMask & ~targetMask;
    const witnessDesc =
      witnessNotes.length > 0
        ? `Counterexample: placing witnesses in ${witnessNotes.join(' and ')}`
        : fallback !== 0
        ? `Counterexample: elements residing in ${describeRegion(trailingZeroBitIndex(fallback))}`
        : 'Counterexample: empty target subset';
    return [
      false,
      `${label} does NOT necessarily follow. ${witnessDesc} satisfies every premise without making this conclusion true.`,
    ];
  };

  const [iFollows, iExpl] = evaluateConclusion(conclusionI);
  const [iiFollows, iiExpl] = evaluateConclusion(conclusionII);

  const isComplementaryPair = (a: SyllogismStatement, b: SyllogismStatement): boolean => {
    const sameDir = a.subjectIdx === b.subjectIdx && a.predicateIdx === b.predicateIdx;
    const swappedDir = a.subjectIdx === b.predicateIdx && a.predicateIdx === b.subjectIdx;
    const set = new Set([a.quantifier, b.quantifier]);
    if (sameDir && (set.has('NO') && set.has('SOME'))) return true;
    if (sameDir && (set.has('ALL') && set.has('SOME_NOT'))) return true;
    if (swappedDir && (set.has('NO') && set.has('SOME'))) return true;
    return false;
  };

  const eitherOr = !iFollows && !iiFollows && isComplementaryPair(conclusionI, conclusionII);
  const finalAnswer: SyllogismAnswer =
    iFollows && iiFollows
      ? 'BOTH'
      : iFollows
      ? 'ONLY_I'
      : iiFollows
      ? 'ONLY_II'
      : eitherOr
      ? 'EITHER'
      : 'NEITHER';

  let explanation = `Conclusion I: ${iExpl}\nConclusion II: ${iiExpl}`;
  if (eitherOr) {
    explanation +=
      '\nEither/Or Check: Together, I and II form a strict complementary Venn partition, so in every valid model at least one must hold.';
  }

  return {
    conclusionIFollows: iFollows,
    conclusionIIFollows: iiFollows,
    eitherOrValid: eitherOr,
    answer: finalAnswer,
    explanation,
  };
}

export function generateSyllogismPuzzle(
  desiredAnswer: SyllogismAnswer | null = null,
  rng: RngFn = Math.random
): SyllogismPuzzle {
  const answers: SyllogismAnswer[] = ['ONLY_I', 'ONLY_II', 'BOTH', 'EITHER', 'NEITHER'];
  const target = desiredAnswer ?? answers[randInt(rng, 0, answers.length)];
  const terms = shuffled(TERM_GROUPS[randInt(rng, 0, TERM_GROUPS.length)], rng);
  const qTypes: SyllogismQuantifier[] = ['ALL', 'NO', 'SOME', 'SOME_NOT'];

  const stmtEq = (a: SyllogismStatement, b: SyllogismStatement) =>
    a.quantifier === b.quantifier && a.subjectIdx === b.subjectIdx && a.predicateIdx === b.predicateIdx;

  for (let attempt = 0; attempt < 400; attempt++) {
    const p1: SyllogismStatement = { quantifier: qTypes[randInt(rng, 0, 4)], subjectIdx: 0, predicateIdx: 1 };
    const p2: SyllogismStatement = { quantifier: qTypes[randInt(rng, 0, 4)], subjectIdx: 1, predicateIdx: 2 };
    const useThird = rng() < 0.5;
    const premises = useThird
      ? [p1, p2, { quantifier: qTypes[randInt(rng, 0, 4)], subjectIdx: 2, predicateIdx: 3 }]
      : [p1, p2];
    const maxTerm = useThird ? 3 : 2;

    let c1: SyllogismStatement;
    let c2: SyllogismStatement;
    if (target === 'EITHER') {
      const s = randInt(rng, 0, maxTerm + 1);
      let p = randInt(rng, 0, maxTerm + 1);
      if (p === s) p = (s + 1) % (maxTerm + 1);
      if (rng() < 0.5) {
        c1 = { quantifier: 'SOME', subjectIdx: s, predicateIdx: p };
        c2 = { quantifier: 'NO', subjectIdx: s, predicateIdx: p };
      } else {
        c1 = { quantifier: 'ALL', subjectIdx: s, predicateIdx: p };
        c2 = { quantifier: 'SOME_NOT', subjectIdx: s, predicateIdx: p };
      }
    } else {
      const s1 = randInt(rng, 0, maxTerm + 1);
      let p1c = randInt(rng, 0, maxTerm + 1);
      if (p1c === s1) p1c = (s1 + 1) % (maxTerm + 1);
      const s2 = randInt(rng, 0, maxTerm + 1);
      let p2c = randInt(rng, 0, maxTerm + 1);
      if (p2c === s2) p2c = (s2 + 1) % (maxTerm + 1);
      c1 = { quantifier: qTypes[randInt(rng, 0, 4)], subjectIdx: s1, predicateIdx: p1c };
      c2 = { quantifier: qTypes[randInt(rng, 0, 4)], subjectIdx: s2, predicateIdx: p2c };
    }

    if (premises.some((pr) => stmtEq(pr, c1) || stmtEq(pr, c2)) || stmtEq(c1, c2)) continue;

    const sliceTerms = terms.slice(0, maxTerm + 1);
    const verified = verifySyllogism(sliceTerms, premises, c1, c2);
    if (verified && verified.answer === target) {
      return {
        terms: sliceTerms,
        premises,
        conclusionI: c1,
        conclusionII: c2,
        verification: verified,
      };
    }
  }

  const fallbackTerms = ['Alphas', 'Betas', 'Gammas', 'Deltas'];
  const fp: SyllogismStatement[] = [
    { quantifier: 'ALL', subjectIdx: 0, predicateIdx: 1 },
    { quantifier: 'NO', subjectIdx: 1, predicateIdx: 2 },
    { quantifier: 'SOME', subjectIdx: 2, predicateIdx: 3 },
  ];
  const fc1: SyllogismStatement = { quantifier: 'NO', subjectIdx: 0, predicateIdx: 2 };
  const fc2: SyllogismStatement = { quantifier: 'SOME_NOT', subjectIdx: 3, predicateIdx: 1 };
  const ver = verifySyllogism(fallbackTerms, fp, fc1, fc2)!;
  return { terms: fallbackTerms, premises: fp, conclusionI: fc1, conclusionII: fc2, verification: ver };
}

export interface SeatingPuzzle {
  id: string;
  isCircular: boolean;
  people: string[];
  clues: string[];
  promptQuestion: string;
  options: string[];
  correctIndex: number;
  explanation: string;
  solutionOrder: string[];
}

interface SeatRule {
  holds: (perm: number[], isCircular: boolean) => boolean;
  describe: (names: string[], isCircular: boolean) => string;
}

const SEAT_NAME_POOLS: string[][] = [
  ['Aarav', 'Bhavna', 'Chirag', 'Diya', 'Eshan'],
  ['Kabir', 'Meera', 'Nikhil', 'Priya', 'Rohan'],
  ['Ananya', 'Dev', 'Farah', 'Gaurav', 'Ira'],
];

export function generateSeatingPuzzle(
  seatCount: number = 4,
  isCircular: boolean = false,
  rng: RngFn = Math.random
): SeatingPuzzle {
  const count = Math.max(4, Math.min(5, seatCount));
  const pool = SEAT_NAME_POOLS[randInt(rng, 0, SEAT_NAME_POOLS.length)];
  const names = pool.slice(0, count);

  const allPerms: number[][] = [];
  const used = new Array<boolean>(count).fill(false);
  const current: number[] = [];
  const buildPerms = () => {
    if (current.length === count) {
      allPerms.push([...current]);
      return;
    }
    for (let i = 0; i < count; i++) {
      if (!used[i]) {
        used[i] = true;
        current.push(i);
        buildPerms();
        current.pop();
        used[i] = false;
      }
    }
  };
  buildPerms();

  const fixedRule = (personIdx: number, seatIdx: number): SeatRule => ({
    holds: (perm) => perm[seatIdx] === personIdx,
    describe: (ns, circ) =>
      circ
        ? `${ns[personIdx]} sits at Seat #${seatIdx + 1}.`
        : `${ns[personIdx]} sits at position ${seatIdx + 1} from the left.`,
  });

  const offsetRule = (personIdx: number, anchorIdx: number, offset: number): SeatRule => ({
    holds: (perm, circ) => {
      const posA = perm.indexOf(personIdx);
      const posB = perm.indexOf(anchorIdx);
      return circ ? (posB + offset + perm.length) % perm.length === posA : posB + offset === posA;
    },
    describe: (ns) => {
      const absOff = Math.abs(offset);
      const dir = offset > 0 ? 'right' : 'left';
      if (absOff === 1) return `${ns[personIdx]} sits immediately to the ${dir} of ${ns[anchorIdx]}.`;
      const ord = absOff === 2 ? '2nd to the' : `${absOff}th to the`;
      return `${ns[personIdx]} sits ${ord} ${dir} of ${ns[anchorIdx]}.`;
    },
  });

  const notAdjRule = (personA: number, personB: number): SeatRule => ({
    holds: (perm, circ) => {
      const diff = Math.abs(perm.indexOf(personA) - perm.indexOf(personB));
      const adj = circ ? diff === 1 || diff === perm.length - 1 : diff === 1;
      return !adj;
    },
    describe: (ns) => `${ns[personA]} and ${ns[personB]} do NOT sit next to each other.`,
  });

  const notEndsRule = (personIdx: number): SeatRule => ({
    holds: (perm) => {
      const pos = perm.indexOf(personIdx);
      return pos !== 0 && pos !== perm.length - 1;
    },
    describe: (ns) => `${ns[personIdx]} does NOT sit at either extreme end.`,
  });

  for (let attempt = 0; attempt < 80; attempt++) {
    const truth = shuffled(Array.from({ length: count }, (_, i) => i), rng);
    const candidateRules: SeatRule[] = [];
    if (isCircular) {
      candidateRules.push(fixedRule(truth[0], 0));
    } else {
      const anchor = randInt(rng, 0, count);
      candidateRules.push(fixedRule(truth[anchor], anchor));
    }

    for (let i = 0; i < count; i++) {
      for (let j = 0; j < count; j++) {
        if (i === j) continue;
        const posI = truth.indexOf(i);
        const posJ = truth.indexOf(j);
        const rawOffset = posI - posJ;
        if (isCircular) {
          const cw = (posI - posJ + count) % count;
          if (cw === 1 || cw === 2) candidateRules.push(offsetRule(i, j, cw));
          const ccw = (posJ - posI + count) % count;
          if (ccw === 1 || ccw === 2) candidateRules.push(offsetRule(i, j, -ccw));
        } else if (rawOffset >= -2 && rawOffset <= 2 && rawOffset !== 0) {
          candidateRules.push(offsetRule(i, j, rawOffset));
        }
        if (i < j && notAdjRule(i, j).holds(truth, isCircular)) {
          candidateRules.push(notAdjRule(i, j));
        }
      }
      if (!isCircular && notEndsRule(i).holds(truth, false)) {
        candidateRules.push(notEndsRule(i));
      }
    }

    const chosen: SeatRule[] = [candidateRules[0]];
    const remaining = shuffled(candidateRules.slice(1), rng);
    let matching = allPerms.filter((p) => chosen[0].holds(p, isCircular));

    for (const rule of remaining) {
      if (matching.length <= 1) break;
      const narrowed = matching.filter((p) => rule.holds(p, isCircular));
      if (narrowed.length > 0 && narrowed.length < matching.length) {
        chosen.push(rule);
        matching = narrowed;
      }
    }

    if (matching.length === 1 && chosen.length <= 5) {
      const solution = matching[0];
      const solutionNames = solution.map((idx) => names[idx]);
      const targetSeat = isCircular ? randInt(rng, 1, count) : randInt(rng, 0, count);
      const targetName = solutionNames[targetSeat];
      const promptQuestion = isCircular
        ? `Everyone faces the center of a ${count}-seat circular table. Who sits at Seat #${targetSeat + 1}?`
        : `All ${count} people sit in a straight row facing North. Who sits at position ${targetSeat + 1} from the left?`;
      const options = shuffled(names, rng);
      const orderStr = isCircular
        ? solutionNames.map((n, idx) => `#${idx + 1}:${n}`).join(' → ')
        : solutionNames.join(' | ');
      return {
        id: `seat_${count}_${randInt(rng, 1000, 9999)}`,
        isCircular,
        people: names,
        clues: chosen.map((r) => r.describe(names, isCircular)),
        promptQuestion,
        options,
        correctIndex: options.indexOf(targetName),
        explanation: `Unique verified arrangement: ${orderStr}. Therefore ${targetName} occupies Seat ${targetSeat + 1}.`,
        solutionOrder: solutionNames,
      };
    }
  }

  const fallbackOrder = ['Aarav', 'Chirag', 'Bhavna', 'Diya'];
  return {
    id: 'seat_fallback',
    isCircular: false,
    people: fallbackOrder,
    clues: [
      'Aarav sits at position 1 from the left.',
      'Bhavna sits 2nd to the right of Aarav.',
      'Chirag sits immediately to the left of Bhavna.',
    ],
    promptQuestion: 'All 4 people sit in a row facing North. Who sits at position 4 from the left?',
    options: ['Aarav', 'Bhavna', 'Chirag', 'Diya'],
    correctIndex: 3,
    explanation: 'Unique verified arrangement: Aarav | Chirag | Bhavna | Diya.',
    solutionOrder: fallbackOrder,
  };
}

export interface ArgumentQuestion {
  id: string;
  categoryTag: string;
  passage: string;
  prompt: string;
  options: string[];
  correctIndex: number;
  explanation: string;
}

const ARGUMENT_BANK: ArgumentQuestion[] = [
  {
    id: 'arg_1',
    categoryTag: 'Correlation ≠ Causation',
    passage: 'A city survey found that students who carry expensive scientific calculators score 18% higher on quantitative exams than those using basic calculators. Therefore, buying an advanced calculator boosts quantitative reasoning ability.',
    prompt: 'Which flaw most undermines the conclusion?',
    options: [
      'Confuses correlation with causation by ignoring confounding preparation or track differences',
      'Uses circular reasoning by restating the conclusion in the premise',
      'Commits a strawman fallacy by misrepresenting student preferences',
      'Relies on an appeal to authority without statistical evidence',
    ],
    correctIndex: 0,
    explanation: 'Students enrolled in advanced STEM tracks are more likely both to own scientific calculators and to have stronger quantitative training. Correlation alone does not prove the calculator caused higher scores.',
  },
  {
    id: 'arg_2',
    categoryTag: 'Required Assumption',
    passage: 'To cut highway congestion during peak hours, the municipal council plans to double toll charges between 8 AM and 10 AM. Because commuters dislike higher fees, morning highway traffic will drop sharply.',
    prompt: 'Which assumption is strictly required for the plan to work?',
    options: [
      'Commuters have feasible alternatives (such as shifting travel times or using transit) instead of paying the toll',
      'Doubling the toll will generate enough revenue to build two additional highway lanes',
      'Afternoon traffic will decrease by the exact same proportion as morning traffic',
      'All morning commuters currently travel alone in private cars',
    ],
    correctIndex: 0,
    explanation: 'Even if commuters dislike higher fees, if morning travel is completely inelastic (no transit or flexible hours), traffic will not drop—commuters will simply pay more.',
  },
  {
    id: 'arg_3',
    categoryTag: 'False Dilemma',
    passage: "Editorial: 'Either the examination board cancels negative marking entirely, or deserving students will continue losing marks due to careless clerical errors.'",
    prompt: 'Which logical fallacy is committed in the editorial?',
    options: [
      'False Dilemma — treats two extreme choices as the only possibilities',
      'Hasty Generalization — extrapolates from an unrepresentative sample',
      'Ad Hominem — attacks the motives of the examination board',
      'Post Hoc — assumes an earlier event caused a later one',
    ],
    correctIndex: 0,
    explanation: 'Middle-ground options exist (partial credit, clearer OMR formatting, or lower penalty ratios), so presenting only two extremes is a False Dilemma.',
  },
  {
    id: 'arg_4',
    categoryTag: 'Direct Inference',
    passage: 'Every candidate shortlisted for the final interview passed both the written aptitude screen and the domain essay. Priya was shortlisted for the final interview, whereas Rohan passed the written aptitude screen but was not shortlisted.',
    prompt: 'Which statement must be true based strictly on the passage?',
    options: [
      'Priya passed the domain essay',
      'Rohan failed the domain essay',
      'Everyone who passed both papers was shortlisted',
      'Priya scored higher than Rohan on the written aptitude screen',
    ],
    correctIndex: 0,
    explanation: 'Passing both tests is a necessary condition for shortlisting. Since Priya was shortlisted, she must have passed the domain essay. Rohan might have passed both yet missed a tie-breaker or quota.',
  },
  {
    id: 'arg_5',
    categoryTag: 'Circular Reasoning',
    passage: 'The new textbook is undeniably the most accurate syllabus guide on the market, because every statement in it conforms completely to the authoritative facts presented inside the textbook itself.',
    prompt: 'Which reasoning error appears here?',
    options: [
      "Circular Reasoning — uses the textbook's own claims to prove its accuracy",
      "Strawman — exaggerates a rival textbook's weaknesses",
      'Slippery Slope — predicts an unsupported chain of disasters',
      'Equivocation — shifts the meaning of a technical term mid-argument',
    ],
    correctIndex: 0,
    explanation: "Justifying a source's accuracy solely by referencing the source itself assumes what needs independent verification.",
  },
  {
    id: 'arg_6',
    categoryTag: 'Strawman Fallacy',
    passage: "A: 'We should allocate 15 minutes of class time daily to silent reading comprehension.'\nB: 'My opponent wants to abolish mathematics instruction and turn the entire school day into leisure reading!'",
    prompt: 'How does Speaker B distort the debate?',
    options: [
      "Strawman — replaces A's modest proposal with an extreme caricature that is easy to attack",
      'False Analogy — compares two unrelated educational systems',
      'Bandwagon — appeals to majority opinion rather than evidence',
      'Red Herring — introduces an irrelevant budget statistic',
    ],
    correctIndex: 0,
    explanation: "Speaker A proposed 15 minutes of reading comprehension, not abolishing math. Attacking an exaggerated version of an opponent's position is a Strawman.",
  },
  {
    id: 'arg_7',
    categoryTag: 'Hasty Generalization',
    passage: 'Two candidates from District X who enrolled in our weekend mock series topped the state rank list. Therefore, every weekend-series student from District X is guaranteed a top-100 state rank.',
    prompt: 'What is the primary logical flaw?',
    options: [
      'Hasty Generalization — leaps to a universal guarantee from only two standout cases',
      'Tu Quoque — accuses critics of hypocrisy',
      "Equivocation — uses 'top' in two incompatible senses",
      'Composition — assumes parts inherit properties of the whole',
    ],
    correctIndex: 0,
    explanation: "Drawing an 'every student is guaranteed' conclusion from two top performers ignores sample size and survivorship bias.",
  },
  {
    id: 'arg_8',
    categoryTag: 'Necessary vs Sufficient',
    passage: "Policy: 'To qualify for a research stipend, an applicant must publish at least one peer-reviewed paper.' Meera has published three peer-reviewed papers, so she is assured of receiving the stipend.",
    prompt: 'Why is the conclusion flawed?',
    options: [
      'Confuses a necessary condition with a sufficient condition',
      'Relies on an outdated definition of peer review',
      'Assumes publication quality equals publication count',
      'Neglects to specify when the stipend is disbursed',
    ],
    correctIndex: 0,
    explanation: "Publishing one paper is required ('must'), not sufficient on its own—other criteria such as GPA, funding caps, or interviews may still disqualify Meera.",
  },
  {
    id: 'arg_9',
    categoryTag: 'Base Rate Neglect',
    passage: 'Diagnostic Alert: A rapid test is 95% accurate. It flags a rare syllabus misconception found in only 1% of test-takers. Therefore, a student flagged positive has a 95% chance of actually having the misconception.',
    prompt: 'Why is the 95% probability claim incorrect?',
    options: [
      'It ignores the 1% base rate: out of 1,000 students, ~50 false positives outnumber ~10 true positives',
      'It assumes students take the test twice independently',
      'It confuses precision with recall in reverse',
      'It overlooks the confidence interval of the sample size',
    ],
    correctIndex: 0,
    explanation: 'With 1% prevalence in 1,000 students: ~10 true cases (~9.5 flagged) vs ~990 non-misconception cases (~49.5 false positives). Most positive flags are false positives!',
  },
  {
    id: 'arg_10',
    categoryTag: 'Required Assumption',
    passage: 'After installing glare-free LED lamps in Study Hall B, average reading speed rose by 12% over the next month. Hence, glare-free lighting directly increases reading speed.',
    prompt: 'Which unstated assumption does the conclusion depend upon?',
    options: [
      'No other factor (such as easier practice passages or self-selection of fast readers into Hall B) changed during that month',
      'Glare-free LEDs consume less electricity than fluorescent tubes',
      'All students in Study Hall B prefer bright white lighting over warm lighting',
      'Reading comprehension accuracy also increased by at least 12%',
    ],
    correctIndex: 0,
    explanation: 'Causal attribution from a before-and-after observation requires ruling out rival explanations like passage difficulty or student cohort changes.',
  },
];

export function getShuffledArgumentBank(rng: RngFn = Math.random): ArgumentQuestion[] {
  return shuffled(ARGUMENT_BANK, rng).map((q) => {
    const indexed = shuffled(
      q.options.map((text, idx) => ({ idx, text })),
      rng
    );
    return {
      ...q,
      options: indexed.map((i) => i.text),
      correctIndex: indexed.findIndex((i) => i.idx === q.correctIndex),
    };
  });
}

export type DataSufficiencyAnswer =
  | 'STATEMENT_I_ALONE'
  | 'STATEMENT_II_ALONE'
  | 'EITHER_ALONE'
  | 'BOTH_TOGETHER'
  | 'NEITHER';

export const DATA_SUFFICIENCY_LABELS: Record<DataSufficiencyAnswer, string> = {
  STATEMENT_I_ALONE: 'Statement I alone is sufficient',
  STATEMENT_II_ALONE: 'Statement II alone is sufficient',
  EITHER_ALONE: 'Either Statement I alone OR II alone is sufficient',
  BOTH_TOGETHER: 'Both Statements I and II together are needed',
  NEITHER: 'Neither I nor II (even together) is sufficient',
};

export interface DataSufficiencyQuestion {
  id: string;
  trapTag: string;
  question: string;
  statementI: string;
  statementII: string;
  answer: DataSufficiencyAnswer;
  explanation: string;
}

const DATA_SUFFICIENCY_BANK: DataSufficiencyQuestion[] = [
  {
    id: 'ds_1',
    trapTag: 'Negative & Fractional Trap',
    question: 'Is x² > x ?',
    statementI: 'x > 0',
    statementII: 'x < 1',
    answer: 'BOTH_TOGETHER',
    explanation: "From I alone: x = 0.5 gives x² = 0.25 < x (No), whereas x = 2 gives 4 > 2 (Yes). Not sufficient.\nFrom II alone: x = 0.5 gives No, x = -2 gives 4 > -2 (Yes). Not sufficient.\nTogether (0 < x < 1): x² is ALWAYS strictly less than x, giving a definite 'NO'. BOTH together suffice!",
  },
  {
    id: 'ds_2',
    trapTag: 'Even Power Sign Trap',
    question: 'What is the exact value of real number x ?',
    statementI: 'x² = 25',
    statementII: 'x³ = -125',
    answer: 'STATEMENT_II_ALONE',
    explanation: 'Statement I gives x = +5 or x = -5 (two values, not unique).\nStatement II gives only one real solution: x = -5. Hence II alone is sufficient.',
  },
  {
    id: 'ds_3',
    trapTag: 'Factor Independence',
    question: 'Is integer n divisible by 6?',
    statementI: 'n is divisible by 2.',
    statementII: 'n is divisible by 3.',
    answer: 'BOTH_TOGETHER',
    explanation: 'Statement I alone allows n = 4 (No) or n = 6 (Yes). Statement II alone allows n = 9 (No) or n = 6 (Yes). Because gcd(2, 3) = 1, combining both guarantees n is divisible by 6.',
  },
  {
    id: 'ds_4',
    trapTag: 'Negative Multiplier Flip',
    question: 'Is a > b ?',
    statementI: 'a / c > b / c',
    statementII: 'c > 0',
    answer: 'BOTH_TOGETHER',
    explanation: 'From I alone, c could be negative (c = -1 flips the inequality: -2 > -4 gives 2 < 4). From II alone, we know nothing about a or b. Together, c > 0 lets us multiply safely: a > b.',
  },
  {
    id: 'ds_5',
    trapTag: 'Linear Equation Elimination',
    question: 'What is the value of (3x + 2y)?',
    statementI: '6x + 4y = 28',
    statementII: 'x - y = 3',
    answer: 'STATEMENT_I_ALONE',
    explanation: 'Do not rush to solve for x and y separately! Dividing Statement I by 2 immediately gives 3x + 2y = 14. Statement I alone suffices.',
  },
  {
    id: 'ds_6',
    trapTag: 'Algebraic Parity Identity',
    question: 'Is x an odd integer?',
    statementI: '2x is an even integer.',
    statementII: '3x is an odd integer.',
    answer: 'BOTH_TOGETHER',
    explanation: 'From I alone: 2x is even ⇒ x can be 2 (No) or 3 (Yes).\nFrom II alone: 3x is odd ⇒ x could be 1 (Yes) or 1/3 (Not an integer, No!).\nTogether: Since 3x and 2x are both integers, x = 3x - 2x MUST be an integer; and since 3x is odd, x must be an odd integer!',
  },
  {
    id: 'ds_7',
    trapTag: 'Sign of Product Trap',
    question: 'Is xy > 0 ?',
    statementI: 'x + y > 0',
    statementII: '|x| > |y|',
    answer: 'NEITHER',
    explanation: 'Test boundary values satisfying both I and II:\nCase 1: x = 5, y = 2 ⇒ x+y = 7 > 0, |5| > |2|, and xy = 10 > 0 (Yes).\nCase 2: x = 5, y = -2 ⇒ x+y = 3 > 0, |5| > |-2|, yet xy = -10 < 0 (No). Even together they are insufficient.',
  },
  {
    id: 'ds_8',
    trapTag: 'Absolute Value Equivalence',
    question: 'Is |x - 3| < 2 ?',
    statementI: '1 < x < 5',
    statementII: 'x² - 6x + 5 < 0',
    answer: 'EITHER_ALONE',
    explanation: '|x - 3| < 2 simplifies to 1 < x < 5.\nStatement I states 1 < x < 5 directly.\nStatement II factors as (x - 1)(x - 5) < 0, which ALSO holds iff 1 < x < 5.\nSo either statement alone is sufficient!',
  },
  {
    id: 'ds_9',
    trapTag: 'Zero Solution Trap',
    question: 'What is the value of real number p ?',
    statementI: 'p² = p',
    statementII: 'p > 0',
    answer: 'BOTH_TOGETHER',
    explanation: 'Statement I gives p(p - 1) = 0, so p = 0 or p = 1. Statement II rules out p = 0, leaving uniquely p = 1. Together they suffice.',
  },
  {
    id: 'ds_10',
    trapTag: 'Margin & Revenue Dependency',
    question: 'Did Store A earn a higher total profit in May than in April?',
    statementI: "Store A's revenue rose 20% from April to May.",
    statementII: "Store A's profit margin (% of revenue) stayed constant at +15% in both months.",
    answer: 'BOTH_TOGETHER',
    explanation: 'Revenue alone (I) could accompany rising costs and lower profit. A constant +15% margin alone (II) gives no revenue comparison. Together, 15% of 1.2R > 15% of R (with positive revenue), so May profit is strictly higher.',
  },
];

export function getShuffledDataSufficiencyBank(rng: RngFn = Math.random): DataSufficiencyQuestion[] {
  return shuffled(DATA_SUFFICIENCY_BANK, rng);
}
