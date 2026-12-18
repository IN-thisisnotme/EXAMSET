import type { QuestionPaper } from '../types/exam';
import { AnswerKeyMatcher } from './answerKeyMatcher';
import {
  type FlashcardPromptConfig,
  type FlashcardPromptStyle,
  KNOWLEDGE_COLLECTION_META,
  type KnowledgePromptConfig,
  type StudyNoteRecord,
} from '../types/phase4';
import { parseStudyNoteBlocks } from './studyNoteBlockParser';
import {
  escapeHtml,
  formatRichStudyHtml,
  isDisplayMathStart,
} from './studyNoteTransformsAndHelpers';

/**
 * Generates a Weak-Area Review StudyNote content string from wrong/skipped questions in an Exam Paper.
 */
export function compileWeakAreasFromPaper(
  paper: QuestionPaper,
  submittedAnswers: Record<number, string> = {}
): { title: string; rawContent: string; count: number } {
  const pos = paper.metadata.positiveMarks ?? 2.0;
  const neg = paper.metadata.negativeMarks ?? 0.66;
  const unk = paper.metadata.unattendedMarks ?? 0.0;
  const policy = paper.metadata.msqScoringPolicy || 'ALL_OR_NOTHING';

  const missed = paper.questions.filter((q) => {
    const chosen = submittedAnswers[q.num];
    if (!chosen) return true;
    const grade = AnswerKeyMatcher.scoreQuestion(q, chosen, pos, neg, unk, policy);
    return grade.status === 'INCORRECT' || grade.status === 'PARTIAL' || grade.status === 'UNANSWERED';
  });

  const lines: string[] = [`## Weak-Area & Mistake Review — ${paper.metadata.title}`, ''];
  missed.forEach((q, idx) => {
    const chosen = submittedAnswers[q.num];
    const statusText = !chosen
      ? 'Unattempted / Skipped'
      : `Marked ${chosen} (Wrong / Partial)`;
    lines.push(`${idx + 1}. **Q${q.num}: ${q.question.replace(/\n+/g, ' ').trim()}**`);
    lines.push(`  - Question Type: ${q.questionType || 'objective'}`);
    lines.push(`  - Status: ${statusText}`);
    lines.push(`  - Correct Answer: ${AnswerKeyMatcher.formatKeyForDisplay(q.correctAnswer)}`);
    if (q.formula) lines.push(`  - Formula: ${q.formula}`);
    if (q.explanation) lines.push(`  - Key Takeaway: ${q.explanation.replace(/\n+/g, ' ').trim()}`);
    lines.push('');
  });

  return {
    title: `Weak Areas: ${paper.metadata.title}`,
    rawContent: lines.join('\n').trim(),
    count: missed.length,
  };
}

export function generatePrintableStudyNoteHtml(note: StudyNoteRecord): string {
  const blocks = parseStudyNoteBlocks(note.rawContent, note.formatRule);
  const bookmarkedSet = new Set(note.bookmarkedIndices || []);
  const metaLabel =
    note.collectionType === 'CUSTOM' && note.customLabel
      ? note.customLabel
      : KNOWLEDGE_COLLECTION_META[note.collectionType]?.label || 'Study Notes';

  const bodyParts = blocks
    .map((block) => {
      if (block.kind === 'heading') {
        const tag = block.level <= 2 ? 'h2' : 'h3';
        return `<${tag}>${formatRichStudyHtml(block.text)}</${tag}>`;
      }
      if (block.kind === 'one_liner') {
        const star = bookmarkedSet.has(block.blockIndex);
        return `<div class="oneliner${star ? ' star' : ''}"><span class="idx">${
          star ? '★ ' : ''
        }${escapeHtml(block.displayIndex)}.</span>${
          block.leadTerm ? `<span class="lead">${formatRichStudyHtml(block.leadTerm)}</span> — ` : ''
        }${formatRichStudyHtml(block.detail)}</div>`;
      }
      if (block.kind === 'multi_liner_card') {
        const star = bookmarkedSet.has(block.blockIndex);
        return `<div class="multicard${star ? ' star' : ''}">
          <div><span class="idx">${star ? '★ ' : ''}${escapeHtml(
          block.displayIndex
        )}.</span><span class="lead">${formatRichStudyHtml(block.title)}</span>
            ${block.questionType ? `<span class="badge">${escapeHtml(block.questionType)}</span>` : ''}
            ${
              block.statusTag
                ? `<span class="badge" style="background:#FEE2E2;color:#991B1B;">${escapeHtml(
                    block.statusTag
                  )}</span>`
                : ''
            }
          </div>
          ${
            block.optionsList.length > 0
              ? `<ul class="nested" style="list-style:none;padding-left:0;">${block.optionsList
                  .map((o) => `<li><strong>(${escapeHtml(o.label)})</strong> ${formatRichStudyHtml(o.text)}</li>`)
                  .join('')}</ul>`
              : ''
          }
          ${
            block.richSections && block.richSections.length > 0
              ? (() => {
                  let htmlOut = '';
                  let inList = false;
                  const closeList = () => {
                    if (inList) {
                      htmlOut += '</ul>';
                      inList = false;
                    }
                  };
                  for (const sec of block.richSections) {
                    if (sec.kind === 'subheading') {
                      closeList();
                      htmlOut += `<div style="margin:12px 0 4px 0;font-size:15.5px;font-weight:700;text-decoration:underline;color:#0F172A;">${formatRichStudyHtml(
                        sec.text.replace(/:+$/, '')
                      )}:</div>`;
                    } else if (sec.kind === 'paragraph') {
                      closeList();
                      htmlOut += isDisplayMathStart(sec.text.trim())
                        ? `<div class="formula">${formatRichStudyHtml(sec.text)}</div>`
                        : `<p>${formatRichStudyHtml(sec.text)}</p>`;
                    } else if (sec.kind === 'bullet') {
                      if (!inList) {
                        htmlOut += '<ul class="nested">';
                        inList = true;
                      }
                      const indentStyle = sec.level > 1 ? ' style="margin-left:14px;"' : '';
                      htmlOut += `<li${indentStyle}>${formatRichStudyHtml(sec.text)}</li>`;
                    } else if (sec.kind === 'formula') {
                      closeList();
                      htmlOut += `<div class="formula">${formatRichStudyHtml(sec.text)}</div>`;
                    } else if (sec.kind === 'table') {
                      closeList();
                      htmlOut += `<table><thead><tr>${sec.headers
                        .map((h) => `<th>${formatRichStudyHtml(h)}</th>`)
                        .join('')}</tr></thead><tbody>${sec.rows
                        .map((r) => `<tr>${r.map((c) => `<td>${formatRichStudyHtml(c)}</td>`).join('')}</tr>`)
                        .join('')}</tbody></table>`;
                    } else if (sec.kind === 'callout') {
                      closeList();
                      htmlOut += `<div class="callout"><strong>${escapeHtml(
                        sec.label
                      )}:</strong> ${formatRichStudyHtml(sec.body)}</div>`;
                    }
                  }
                  closeList();
                  return htmlOut;
                })()
              : `${block.paragraphs
                  .map((p) =>
                    isDisplayMathStart(p.trim())
                      ? `<div class="formula">${formatRichStudyHtml(p)}</div>`
                      : `<p>${formatRichStudyHtml(p)}</p>`
                  )
                  .join('')}
                ${block.formula ? `<div class="formula">${formatRichStudyHtml(block.formula)}</div>` : ''}
                ${
                  block.nestedBullets.length > 0
                    ? `<ul class="nested">${block.nestedBullets
                        .map((nb) => `<li>${formatRichStudyHtml(nb.text)}</li>`)
                        .join('')}</ul>`
                    : ''
                }`
          }
          ${
            block.correctAnswer
              ? `<p style="color:#0F766E;"><strong>Correct Answer:</strong> ${formatRichStudyHtml(
                  block.correctAnswer
                )}</p>`
              : ''
          }
          ${
            block.keyTakeaway
              ? `<p><strong>Key Takeaway:</strong> ${formatRichStudyHtml(block.keyTakeaway)}</p>`
              : ''
          }
        </div>`;
      }
      if (block.kind === 'callout') {
        return `<div class="callout"><strong>${escapeHtml(block.label)}:</strong> ${formatRichStudyHtml(
          block.body
        )}</div>`;
      }
      if (block.kind === 'table') {
        return `<table><thead><tr>${block.headers
          .map((h) => `<th>${formatRichStudyHtml(h)}</th>`)
          .join('')}</tr></thead><tbody>${block.rows
          .map((r) => `<tr>${r.map((c) => `<td>${formatRichStudyHtml(c)}</td>`).join('')}</tr>`)
          .join('')}</tbody></table>`;
      }
      return isDisplayMathStart(block.text.trim())
        ? `<div class="formula">${formatRichStudyHtml(block.text)}</div>`
        : `<p>${formatRichStudyHtml(block.text)}</p>`;
    })
    .join('\n');

  return `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8"/>
  <title>${escapeHtml(note.title)}</title>
  <style>
    body { font-family: 'Segoe UI', Roboto, Arial, sans-serif; color: #0F172A; margin: 28px; line-height: 1.6; }
    .header { border-bottom: 2px solid #177E89; padding-bottom: 12px; margin-bottom: 18px; }
    .badge { display: inline-block; background: #EAF6F6; color: #0F5C64; padding: 2px 8px; border-radius: 6px; font-size: 11px; font-weight: 700; margin-left: 6px; }
    h1 { margin: 6px 0 4px 0; font-size: 20px; }
    h2 { font-size: 16px; color: #0F172A; font-weight: 800; margin: 18px 0 8px 0; border-bottom: 1px solid #CBD5E1; padding-bottom: 4px; }
    h3 { font-size: 14px; color: #334155; font-weight: 700; margin: 12px 0 6px 0; }
    .oneliner, .multicard { padding: 10px 13px; margin: 9px 0; background: #F8FAFC; border: 1px solid #D5E1E7; border-radius: 6px; break-inside: avoid; }
    .oneliner.star, .multicard.star { border-left: 4px solid #F59E0B; background: #FFFBEB; }
    .idx { font-weight: 700; color: #177E89; margin-right: 6px; }
    .lead { font-weight: 700; color: #0F172A; }
    .formula { margin: 8px 0; padding: 7px 10px; background: #EAF6F6; border-left: 3px solid #177E89; border-radius: 4px; font-family: monospace; font-size: 12.5px; }
    ul.nested { margin: 6px 0 2px 18px; padding-left: 8px; }
    ul.nested li { margin: 3px 0; font-size: 13px; }
    .callout { padding: 10px 12px; background: #EFF6FF; border-left: 4px solid #2563EB; border-radius: 6px; margin: 10px 0; }
    table { width: 100%; border-collapse: collapse; margin: 12px 0; font-size: 12.5px; }
    th, td { border: 1px solid #CBD5E1; padding: 6px 8px; text-align: left; }
    th { background: #F1F5F9; font-weight: 700; }
    p { margin: 6px 0; font-size: 13px; }
    code { background: #F1F5F9; padding: 1px 4px; border-radius: 3px; font-family: monospace; font-size: 12px; }
  </style>
</head>
<body>
  <div class="header">
    <span class="badge" style="margin-left:0;">${escapeHtml(metaLabel)}</span>
    ${note.subject ? `<span class="badge">${escapeHtml(note.subject)}</span>` : ''}
    <h1>${escapeHtml(note.title)}</h1>
  </div>
  ${bodyParts}
</body>
</html>`;
}

export function compileKnowledgePrompt(cfg: KnowledgePromptConfig): string {
  const cleanTopic = cfg.topic.trim() || cfg.subject.trim() || '[ENTER TOPIC / CHAPTER HERE]';
  const cleanSubject = cfg.subject.trim();
  const cleanExam = cfg.examTarget.trim();
  const cleanModule = (cfg.moduleCode || '').trim();
  const cleanWordTarget = (cfg.answerWordTarget || '').trim();
  const targetLang = cfg.language.trim() || 'English';
  const meta = KNOWLEDGE_COLLECTION_META[cfg.collectionType];
  const collectionTitle =
    cfg.collectionType === 'CUSTOM' && cfg.customCollectionLabel.trim()
      ? cfg.customCollectionLabel.trim()
      : meta.label;

  const isOneLiner = cfg.collectionType === 'ONE_LINERS';
  const isLong = cfg.collectionType === 'LONG_ANSWER';
  const isTable = cfg.collectionType === 'COMPARISON_TABLE';

  const depthLine = isOneLiner
    ? 'Keep every item ultra-crisp and high-yield on a single line (<= 140 chars after `->`).'
    : isLong
    ? cleanWordTarget
      ? `Write structured ${cleanWordTarget} examination-grade model answers with contextual Introduction, multi-dimensional Body sub-headings, supporting data/cases/equations, and a concise Conclusion / Way Forward.`
      : cfg.depth === 'CRISP'
      ? 'Write structured ~150-word model answers with Introduction, bulleted Core Arguments, and 2-line Conclusion.'
      : cfg.depth === 'DEEP'
      ? 'Write exhaustive 400+ word analytical model answers with historical context, data/citations, LaTeX, and Way Forward.'
      : 'Write ~250-word examination-grade model answers with Introduction, Core Analytical Dimensions, Data/Cases, and Way Forward.'
    : isTable
    ? 'Keep every comparison table cell concise (3–12 words) highlighting core mechanisms and exam traps.'
    : cfg.depth === 'CRISP'
    ? 'Keep every item crisp and exam-focused (1–2 lines max).'
    : cfg.depth === 'DEEP'
    ? 'Provide deep conceptual breakdowns covering definitions, mechanisms, edge-cases, and exam traps.'
    : 'Use balanced multi-layer structure: bold key concept followed by clear core reasoning and 1–2 nested sub-points.';

  const layerLine = isTable
    ? 'Format entries as clean single-line Markdown table rows (`| Parameter | Item A | Item B |`) with a `| --- |` header separator.'
    : cfg.layerOrder === 'BACKWARDS_ANSWER_FIRST'
    ? 'State the scenario/clue FIRST followed by `->` and the exact **Concept** in bold at the end (`1. Clue... -> **Target Concept**`).'
    : cfg.layerOrder === 'QA_SEPARATE_LINES'
    ? 'Format each item as `Q: <concept question>` on line 1, followed immediately on line 2 by `A: <explanation>` (no blank line between Q and A).'
    : 'Put Key Term FIRST in **bold**, followed by `->` and explanation (`1. **Term** -> Crisp detail`).';

  const styleLine =
    cfg.collectionType === 'ONE_LINERS'
      ? `Generate exactly ${cfg.itemCount} ultra-dense exam one-liners grouped under \`## Section Headings\`.`
      : cfg.collectionType === 'COMPARISON_TABLE'
      ? `Cover ${cfg.itemCount} comparison rows cleanly inside Markdown pipe tables under \`## Section Headings\`.`
      : cfg.collectionType === 'FORMULA_SHEET'
      ? `Generate exactly ${cfg.itemCount} core laws/formulas with \`  - Formula:\` and \`  - Units & Conditions:\` sub-bullets.`
      : cfg.collectionType === 'WEAK_AREA_REVIEW'
      ? `Generate ${cfg.itemCount} remediation cards using \`  - Trap:\`, \`  - Correct Rule:\`, and \`  - Memory Anchor:\` sub-bullets.`
      : cfg.collectionType === 'LONG_ANSWER'
      ? `Generate ${Math.min(cfg.itemCount, 12)} full-length long-form Q&A answers grouped under \`## Theme Headings\`.`
      : `Generate exactly ${cfg.itemCount} structured **${collectionTitle}** entries grouped under \`## Topic Headings\`.`;

  const pyqTag = cfg.includePyqTags ? ' [PYQ Focus]' : '';
  const sample = isTable
    ? `## Key Comparison\n| Parameter | Isothermal | Adiabatic |\n| --- | --- | --- |\n| Constant | Temperature ($T$) | Heat ($Q = 0$) |${
        cfg.includeCallouts ? `\n\n> Exam Tip: Adiabatic slope is always steeper than isothermal.${pyqTag}` : ''
      }`
    : cfg.layerOrder === 'QA_SEPARATE_LINES'
    ? `## Core Concepts\nQ: What governs induced EMF direction?\nA: Lenz's Law — induced EMF always opposes the flux change producing it.${pyqTag}`
    : cfg.layerOrder === 'BACKWARDS_ANSWER_FIRST'
    ? `## High-Yield Facts\n1. Voltage spike opposing magnetic flux change across an inductor${pyqTag} -> **Lenz's Law**`
    : `## Core Concept Sheet\n1. **Lenz's Law** -> Induced EMF always opposes the flux change causing it.${pyqTag}\n  - Formula: $\\mathcal{E} = -N \\frac{d\\Phi_B}{dt}$\n  - Exam Trap: Minus sign indicates direction opposition, not negative magnitude.`;

  const lines: string[] = [
    cleanExam
      ? `Act as a senior ${cleanExam} educator and curriculum designer.`
      : 'Act as a senior competitive-exam educator and curriculum designer.',
    `Create a high-yield **${collectionTitle}** study sheet for: ${cleanTopic}`,
    ...(cleanSubject && cleanSubject.toLowerCase() !== cleanTopic.toLowerCase()
      ? [`Subject Domain: ${cleanSubject}`]
      : []),
    ...(cleanExam ? [`Target Examination: ${cleanExam}`] : []),
    ...(cleanModule ? [`Module / Paper Code: ${cleanModule}`] : []),
    `Output Language: ${targetLang}`,
    '',
    'ACCURACY & STRICT FORMATTING RULES:',
    `1. ${styleLine}`,
    `2. ${depthLine}`,
    `3. ${layerLine}`,
    isOneLiner
      ? '4. Keep each numbered fact on a single crisp line with NO nested sub-bullets.'
      : '4. Indent sub-points with exactly 2 spaces (`  - Formula: ...`, `  - Example: ...`) directly under the parent item.',
    cfg.includeLatexMath
      ? '5. Wrap mathematical symbols and equations in inline `$...$` LaTeX (keep commands ASCII).'
      : '5. Write mathematical expressions in plain Unicode without LaTeX delimiters.',
    ...(cfg.includeCallouts
      ? ['6. Highlight high-risk traps/mnemonics using flush-left `> Exam Tip: ...` blockquotes.']
      : []),
    ...(cfg.includeComparisonTable && !isTable
      ? ['- Include at least one Markdown comparison table (`| Parameter | ... |`).']
      : []),
    ...(cfg.includeBilingualTerms && targetLang.toLowerCase() !== 'english'
      ? [`- Keep technical terms in English in parentheses alongside ${targetLang} explanations.`]
      : []),
    ...(cfg.includePyqTags
      ? ['- Append concise `[High-Yield]` / `[PYQ Focus]` markers at the end of explanations.']
      : []),
    '- Output ONLY the structured notes directly without conversational intro or closing chatter.',
    '',
    'EXACT OUTPUT EXAMPLE:',
    sample,
    ...(cfg.customInstruction.trim() ? ['', 'USER CUSTOM REQUIREMENT:', cfg.customInstruction.trim()] : []),
  ];
  return lines.join('\n');
}

export function compileFlashcardPrompt(cfg: FlashcardPromptConfig): string {
  const cleanTopic = cfg.topic.trim() || cfg.subject.trim() || '[ENTER DECK TOPIC HERE]';
  const targetLang = cfg.language.trim() || 'English';
  const safeCount = Math.max(5, Math.min(100, cfg.cardCount));

  const formatRule =
    cfg.cardStyle === 'QA_RETRIEVAL'
      ? 'Format EVERY flashcard strictly with `Q<N>: <Focused active-recall question>` on line 1, followed immediately on line 2 by `A: <Core answer>`.'
      : cfg.cardStyle === 'CLOZE_SCENARIO'
      ? 'Format EVERY flashcard for reverse active recall: `<N>. <Diagnostic clue or scenario> -> **<Exact Target Concept>**`.'
      : cfg.cardStyle === 'FORMULA_TRAP'
      ? 'Format EVERY flashcard strictly as `<N>. **<Law / Equation>** -> <When it applies>` followed by `  - Formula: <equation>`.'
      : 'Format EVERY flashcard strictly as `<N>. **<Front Term>** -> <Concise back definition/rule>`.';

  const extras: string[] = [];
  if (cfg.includeLatexMath && cfg.cardStyle !== 'FORMULA_TRAP') extras.push('`  - Formula: ...`');
  if (cfg.includeMnemonics) extras.push('`  - Mnemonic: ...`');
  if (cfg.includeExamples) extras.push('`  - Example: ...`');
  if (cfg.includeExamTraps) extras.push('`  - Exam Trap: ...`');

  const eq1 = cfg.includeLatexMath ? '$\\Delta G = \\Delta H - T\\Delta S$' : 'ΔG = ΔH - TΔS';
  const eq2 = cfg.includeLatexMath ? '$\\text{pH} = \\text{p}K_a + \\log([\\text{A}^-]/[\\text{HA}])$' : 'pH = pKa + log([A-]/[HA])';

  const sample =
    cfg.cardStyle === 'QA_RETRIEVAL'
      ? `## Core Active-Recall Deck\nQ1: Under what thermodynamic condition is a process spontaneous at all temperatures?\nA: When enthalpy is exothermic (${cfg.includeLatexMath ? '$\\Delta H < 0$' : 'ΔH < 0'}) and entropy increases (${cfg.includeLatexMath ? '$\\Delta S > 0$' : 'ΔS > 0'}).\n  - Formula: ${eq1}${cfg.includeExamTraps ? '\n  - Exam Trap: Exothermic alone does not guarantee spontaneity at high T.' : ''}`
      : cfg.cardStyle === 'CLOZE_SCENARIO'
      ? `## Core Active-Recall Deck\n1. Buffer pH equals pKa when acid and conjugate base concentrations match 1:1 -> **Half-Equivalence Point**\n  - Formula: ${eq2}${cfg.includeExamTraps ? '\n  - Exam Trap: Peak buffer capacity occurs at pH = pKa.' : ''}`
      : `## Core Active-Recall Deck\n1. **Gibbs Free Energy Criterion** -> Predicts reaction spontaneity at constant T and P.\n  - Formula: ${eq1}${cfg.includeExamTraps ? '\n  - Exam Trap: Negative ΔG denotes thermodynamics, not kinetic rate.' : ''}`;

  return [
    cfg.examTarget.trim()
      ? `Act as a senior spaced-repetition flashcard designer for ${cfg.examTarget.trim()}.`
      : 'Act as a senior cognitive-science educator and spaced-repetition flashcard designer.',
    `Create a high-yield **SM-2 Flashcard Deck** of exactly **${safeCount} cards** for: ${cleanTopic}`,
    ...(cfg.subject.trim() ? [`Subject Domain: ${cfg.subject.trim()}`] : []),
    `Output Language: ${targetLang}`,
    '',
    'SPACED REPETITION RULES:',
    `1. Output strictly all ${safeCount} flashcards grouped under 2–5 \`## Deck Section\` headings; do not truncate or write 'etc.'.`,
    cfg.atomicSrsMode
      ? '2. Minimum-Information Principle: Test ONE atomic fact, threshold, or formula per card (Front <= 22 words).'
      : '2. Group closely contrasting sub-facts when contrast aids retention.',
    `3. ${formatRule}`,
    extras.length > 0
      ? `4. Optional 2-space indented back helpers directly below answer: ${extras.join(', ')}.`
      : '4. Keep flashcards strictly compact without extra helper bullets.',
    cfg.includeLatexMath
      ? '5. Wrap formulas in inline `$...$` LaTeX (ASCII commands).'
      : '5. Use clean plain Unicode math without LaTeX delimiters.',
    '6. Output ONLY the structured flashcard deck directly (no intro chatter or code fences).',
    '',
    'EXACT OUTPUT EXAMPLE:',
    sample,
    ...(cfg.customInstruction.trim() ? ['', 'USER CUSTOM REQUIREMENT:', cfg.customInstruction.trim()] : []),
  ].join('\n');
}

export function createFlashcardDeckStatsLabel(style: FlashcardPromptStyle): string {
  switch (style) {
    case 'QA_RETRIEVAL':
      return 'Q & A Active Recall';
    case 'TERM_DEFINITION':
      return 'Term -> Definition';
    case 'CLOZE_SCENARIO':
      return 'Scenario / Clue -> Rule';
    case 'FORMULA_TRAP':
      return 'Formula & Exam Trap';
  }
}
