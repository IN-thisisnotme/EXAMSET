import { LatexHelper } from './latexHelper';
import { RichTextHelper } from './richTextHelper';
import type {
  KnowledgeLayerOrder,
  KnowledgeTransformAction,
  StudyNoteBlock,
} from '../types/phase4';

export interface ColonHierarchySplit {
  label: string;
  body: string;
  isStandaloneHeading: boolean;
}

export function escapeHtml(str: string): string {
  return (str || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function cleanMarkdownDecorators(text: string): string {
  return (text || '')
    .replace(/\*\*\*(.+?)\*\*\*/g, '$1')
    .replace(/\*\*(.+?)\*\*/g, '$1')
    .replace(/__(.+?)__/g, '$1')
    .replace(/`([^`]+)`/g, '$1')
    .replace(/^(?:\*\*|__|`)+/, '')
    .replace(/(?:\*\*|__|`)+$/, '')
    .trim();
}

export function normalizeDelimiters(text: string): string {
  return (text || '')
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .replace(/\\\((.+?)\\\)/gs, (_, inner) => `$${inner}$`);
}

export function leadingSpaces(line: string): number {
  let count = 0;
  for (const ch of line) {
    if (ch === ' ') count++;
    else if (ch === '\t') count += 2;
    else break;
  }
  return count;
}

export function countIndentLevel(line: string): number {
  return Math.max(1, Math.min(3, Math.floor(leadingSpaces(line) / 2)));
}

export function findNextNonEmptyLine(lines: string[], startIdx: number): number {
  for (let idx = startIdx; idx < lines.length; idx++) {
    if (lines[idx].trim().length > 0) return idx;
  }
  return -1;
}

export function isDisplayMathStart(trimmed: string): boolean {
  return trimmed.startsWith('$$') || trimmed.startsWith('\\[');
}

export function collectDisplayMathBlock(
  lines: string[],
  startIdx: number
): { block: string; nextIdx: number } {
  const firstTrim = lines[startIdx].trim();
  const isDollar = firstTrim.startsWith('$$');
  const endDelim = isDollar ? '$$' : '\\]';
  if (firstTrim.length > 2 && firstTrim.endsWith(endDelim)) {
    return { block: firstTrim, nextIdx: startIdx + 1 };
  }
  const buf = [firstTrim];
  let j = startIdx + 1;
  while (j < lines.length) {
    const lineTrim = lines[j].trim();
    buf.push(lineTrim);
    if (lineTrim.endsWith(endDelim) || lineTrim.includes(endDelim)) {
      j++;
      break;
    }
    j++;
  }
  return { block: buf.join('\n'), nextIdx: j };
}

export function isStructuralBoundary(trimmed: string): boolean {
  if (
    trimmed.startsWith('#') ||
    trimmed.startsWith('|') ||
    trimmed.startsWith('>') ||
    trimmed === '---' ||
    trimmed === '***' ||
    trimmed.startsWith('```')
  ) {
    return true;
  }
  if (/^(?:Q(?:\d+)?|Question)\s*[:.-]\s*/i.test(trimmed)) return true;
  if (
    /^(?:TOPIC|SECTION|UNIT|CHAPTER|PART|MODULE)\s*[\dIVXA-Z]*\s*[:-]\s*.+/i.test(trimmed) &&
    trimmed.length <= 120
  ) {
    return true;
  }
  return false;
}

export function matchMarkdownHeading(line: string): { level: number; text: string } | null {
  const trimmed = (line || '').trim();
  const multi = /^(#{2,4})\s*([^#\s].*)$/.exec(trimmed);
  if (multi) {
    const clean = cleanMarkdownDecorators(multi[2]);
    return clean ? { level: multi[1].length, text: clean } : null;
  }
  const h1Spaced = /^(#)\s+(.+)$/.exec(trimmed);
  if (h1Spaced) {
    const clean = cleanMarkdownDecorators(h1Spaced[2]);
    return clean ? { level: 1, text: clean } : null;
  }
  const h1Alpha = /^(#)([A-Za-z][A-Za-z0-9\s,&'()/:+-]{2,})$/.exec(trimmed);
  if (h1Alpha) {
    const clean = cleanMarkdownDecorators(h1Alpha[2]);
    return clean ? { level: 1, text: clean } : null;
  }
  return null;
}

function stripDecoratorsForWordCount(text: string): string {
  return (text || '')
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/\$\$|\\\[|\\\]|\$/g, ' ')
    .replace(/\*\*\*|\*\*|__|`|~~/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function countAnswerWords(block: StudyNoteBlock): number {
  if (block.kind === 'one_liner') {
    const cleaned = stripDecoratorsForWordCount(block.detail);
    return cleaned ? cleaned.split(/\s+/).filter(Boolean).length : 0;
  }
  if (block.kind !== 'multi_liner_card') return 0;

  // Strictly count answer content after question/title (excludes block.title and optionsList).
  const chunks: string[] = [];
  if (block.richSections && block.richSections.length > 0) {
    let formulaAlreadyInRich = false;
    for (const sec of block.richSections) {
      if (sec.kind === 'subheading' || sec.kind === 'paragraph' || sec.kind === 'bullet') {
        chunks.push(sec.text);
      } else if (sec.kind === 'formula') {
        formulaAlreadyInRich = true;
        chunks.push(sec.text);
      } else if (sec.kind === 'callout') {
        chunks.push(sec.label, sec.body);
      } else if (sec.kind === 'table') {
        chunks.push(...sec.headers);
        for (const row of sec.rows) chunks.push(...row);
      }
    }
    if (!formulaAlreadyInRich && block.formula) {
      chunks.push(block.formula);
    }
  } else {
    chunks.push(...block.paragraphs);
    for (const nb of block.nestedBullets) chunks.push(nb.text);
    if (block.formula) chunks.push(block.formula);
  }

  if (block.correctAnswer) chunks.push(block.correctAnswer);
  if (block.keyTakeaway) chunks.push(block.keyTakeaway);

  const combined = stripDecoratorsForWordCount(chunks.join(' '));
  return combined ? combined.split(/\s+/).filter(Boolean).length : 0;
}

function orientPair(
  left: string,
  right: string,
  layerOrder: KnowledgeLayerOrder,
  explicitBoldLeft: boolean
): { lead: string; detail: string; hasRecallTarget: boolean; isReversed: boolean } {
  if (layerOrder === 'BACKWARDS_ANSWER_FIRST') {
    if (right.length <= 68 && (left.length > right.length || !explicitBoldLeft)) {
      return { lead: right, detail: left, hasRecallTarget: true, isReversed: true };
    }
    return { lead: left, detail: right, hasRecallTarget: true, isReversed: false };
  }
  if (layerOrder === 'AUTO_DETECT') {
    const autoReversed =
      !explicitBoldLeft &&
      left.length > 52 &&
      right.length >= 2 &&
      right.length <= 42 &&
      !right.endsWith('.');
    if (autoReversed) {
      return { lead: right, detail: left, hasRecallTarget: true, isReversed: true };
    }
    return { lead: left, detail: right, hasRecallTarget: true, isReversed: false };
  }
  return { lead: left, detail: right, hasRecallTarget: true, isReversed: false };
}

export function splitDirectKeyValue(
  line: string,
  layerOrder: KnowledgeLayerOrder
): { lead: string; detail: string; hasRecallTarget: boolean; isReversed: boolean } | null {
  const cleaned = line.trim();
  const separators = [' -> ', ' => ', ' — ', ' – ', ': ', ' - '];
  for (const sep of separators) {
    const idx = cleaned.indexOf(sep);
    if (idx >= 2 && idx < cleaned.length - sep.length) {
      const left = cleanMarkdownDecorators(cleaned.slice(0, idx));
      const right = cleanMarkdownDecorators(cleaned.slice(idx + sep.length));
      if (left && right) {
        const looksReversed = left.length > 55 && right.length >= 2 && right.length <= 48;
        if (left.length <= 80 || looksReversed || layerOrder === 'BACKWARDS_ANSWER_FIRST') {
          return orientPair(left, right, layerOrder, false);
        }
      }
    }
  }
  return null;
}

export function splitLeadAndDetail(
  content: string,
  layerOrder: KnowledgeLayerOrder
): { lead: string; detail: string; hasRecallTarget: boolean; isReversed: boolean } {
  const boldMatch = /^\*\*(.+?)\*\*\s*(?:[:-–—=]|->|=>)?\s*(.*)$/.exec(content);
  if (boldMatch && boldMatch[2].trim()) {
    const left = cleanMarkdownDecorators(boldMatch[1]);
    const right = cleanMarkdownDecorators(boldMatch[2]);
    return orientPair(left, right, layerOrder, true);
  }
  const trailingBold = /^(.+?)\s*(?:->|=>|[:-–—])\s*\*\*(.+?)\*\*$/.exec(content);
  if (trailingBold) {
    const left = cleanMarkdownDecorators(trailingBold[1]);
    const right = cleanMarkdownDecorators(trailingBold[2]);
    if (right.length <= 64 && left.length > right.length) {
      return { lead: right, detail: left, hasRecallTarget: true, isReversed: true };
    }
  }
  const direct = splitDirectKeyValue(content, layerOrder);
  if (direct) return direct;
  return {
    lead: '',
    detail: cleanMarkdownDecorators(content),
    hasRecallTarget: false,
    isReversed: false,
  };
}

export function isQaBlockBoundary(
  trimmed: string,
  indent: number,
  layerOrder: KnowledgeLayerOrder
): boolean {
  if (isStructuralBoundary(trimmed)) return true;
  if (indent === 0 && /^\d{1,4}[.)]\s+/.test(trimmed)) {
    const stripped = trimmed.replace(/^\d{1,4}[.)]\s+/, '');
    const cleanedStripped = cleanMarkdownDecorators(stripped);
    if (/^Q\d+\s*[:.]/i.test(cleanedStripped)) return true;
    if (stripped.includes(' -> ') || stripped.includes(' => ')) {
      if (splitDirectKeyValue(stripped, layerOrder) !== null) return true;
      if (/^\d{1,4}[.)]\s+\*\*.+?\*\*/.test(trimmed)) return true;
    }
  }
  return false;
}

export const CALLOUT_TAG_REGEX =
  /^(?:Exam Tip|Exam Trap|Common Mistake|Pitfall|Trap|Trick|Mnemonic|Memory Hook|Hint|Key Idea|Important Note|Quick Recap|PYQ Note|Warning|Case Study)$/i;

const STANDALONE_CALLOUT_REGEX =
  /^(?:\*\*|__)?(Exam Tip|Exam Trap|Common Mistake|Pitfall|Trick|Mnemonic|Memory Hook|Key Idea|Important Note|Quick Recap|PYQ Note|Warning)(?:\*\*|__)?\s*[:-]\s*(.+)$/i;

const STANDALONE_CALLOUT_LABEL_ONLY_REGEX =
  /^(?:\*\*|__)?(Exam Tip|Exam Trap|Common Mistake|Pitfall|Trick|Mnemonic|Memory Hook|Key Idea|Important Note|Quick Recap|PYQ Note|Warning)(?:\*\*|__)?\s*:\s*$/i;

const STRUCTURAL_LABEL_REGEX =
  /^(?:Introduction|Background|Historical Background|Context|Overview|Definition|Meaning|Concept|Objectives?|Features?|Characteristics|Principles?|Scope|Structure|Architecture|Framework|Institutional Framework|Institutional Mechanism|Constitutional Provisions?|Statutory Basis|Legal Framework|National Level|State Level|District Level|Local Level|Role of [^:]+|Functions?|Powers?|Methodology|Mechanism|Components?|Dimensions?|Impact|Significance|Importance|Applications?|Advantages?|Benefits?|Limitations?|Challenges?|Issues?|Gaps?|Criticism|Critical Appraisal|Critical Evaluation|Evaluation|Analysis|Conclusion|Way Forward|Recommendations?|Key Takeaways?|Summary|Examples?)(?:\s*\/\s*(?:Introduction|Background|Overview|Significance|Importance|Advantages?|Benefits?|Limitations?|Challenges?|Issues?|Criticism|Evaluation|Analysis|Conclusion|Way Forward|Recommendations?|Key Takeaways?|Summary|Examples?))?$/i;

export function matchStandaloneCallout(line: string): { label: string; body: string } | null {
  const t = (line || '').trim();
  if (!t || t.startsWith('#') || t.startsWith('|') || t.startsWith('>')) return null;
  const m = STANDALONE_CALLOUT_REGEX.exec(t);
  if (!m) return null;
  const rawLabel = cleanMarkdownDecorators(m[1]);
  const body = m[2].replace(/^(?:\*\*|__)\s*/, '').trim();
  if (!body) return null;
  return { label: rawLabel, body };
}

export function matchStandaloneCalloutLabelOnly(line: string): string | null {
  const t = (line || '').trim();
  const m = STANDALONE_CALLOUT_LABEL_ONLY_REGEX.exec(t);
  return m ? cleanMarkdownDecorators(m[1]) : null;
}

export function extractColonHeadingOrLead(
  line: string,
  requireKnownForInlineBody: boolean = true
): ColonHierarchySplit | null {
  const trimmed = (line || '').trim();
  if (
    !trimmed ||
    trimmed.startsWith('#') ||
    trimmed.startsWith('>') ||
    trimmed.startsWith('|') ||
    trimmed.startsWith('$$') ||
    trimmed.startsWith('\\[') ||
    /^https?:\/\//i.test(trimmed) ||
    looksLikeFormula(trimmed)
  ) {
    return null;
  }

  // Locate first structural colon outside URLs (://), time/ratios (digit:digit), parentheses, and $...$
  let colonIdx = -1;
  let parenDepth = 0;
  let inMath = false;
  for (let idx = 0; idx < trimmed.length; idx++) {
    const ch = trimmed[idx];
    if (ch === '$') {
      inMath = !inMath;
    } else if (ch === '(' && !inMath) {
      parenDepth++;
    } else if (ch === ')' && !inMath && parenDepth > 0) {
      parenDepth--;
    } else if (ch === ':' && !inMath && parenDepth === 0) {
      const prevChar = idx > 0 ? trimmed[idx - 1] : '';
      const nextChar = idx + 1 < trimmed.length ? trimmed[idx + 1] : '';
      const nextThree = trimmed.slice(idx, idx + 3);
      const isUrlScheme = nextThree === '://';
      const isDigitPair = /\d/.test(prevChar) && /\d/.test(nextChar);
      if (!isUrlScheme && !isDigitPair) {
        colonIdx = idx;
        break;
      }
    }
  }
  if (colonIdx <= 1) return null;

  const rawPrefix = trimmed.slice(0, colonIdx).trim();
  const afterColon = trimmed
    .slice(colonIdx + 1)
    .replace(/^\s*(?:\*\*|__)?\s*/, '')
    .trim();
  const cleanPrefix = cleanMarkdownDecorators(rawPrefix);
  if (cleanPrefix.length < 2 || cleanPrefix.length > 64) return null;
  if (!/[A-Za-z\u0900-\u097F]/.test(cleanPrefix)) return null;
  if (/[?!;=]/.test(cleanPrefix)) return null;

  const withoutNum = cleanPrefix.replace(/^\d{1,4}[.)]\s+/, '').trim();
  const wordCount = withoutNum.split(/\s+/).filter(Boolean).length;
  if (wordCount === 0 || wordCount > 8) return null;
  if (withoutNum.includes('. ')) return null;

  if (!afterColon) {
    return { label: cleanPrefix, body: '', isStandaloneHeading: true };
  }

  if (!requireKnownForInlineBody) {
    return { label: cleanPrefix, body: afterColon, isStandaloneHeading: false };
  }

  const wasExplicitlyBolded = rawPrefix.startsWith('**') || rawPrefix.startsWith('__');
  if (wasExplicitlyBolded || STRUCTURAL_LABEL_REGEX.test(withoutNum)) {
    return { label: cleanPrefix, body: afterColon, isStandaloneHeading: false };
  }
  return null;
}

export function matchTagSubLine(trimmed: string): RegExpExecArray | null {
  return /^(?:\*\*|__)?(?:Formula|Equation|Example|E\.g\.|Note|Why|Trick|Mnemonic|Hint|Memory Hook|Exam Tip|Exam Trap|Pitfall|Trap|Application|Rule|Cloze|Answer|Correct Answer|Key Takeaway|Key Idea|Explanation|Solution|Status|Type|Question Type|Concept|Takeaway|Introduction|Body|Conclusion|Way Forward|Arguments|Challenges|Significance|Case Study|Keywords|Data|Committee|Criticism|Analysis|Derivation|Proof)(?:\*\*|__)?\s*[:-]\s*(.+)$/i.exec(
    trimmed
  );
}

export function looksLikeFormula(text: string): boolean {
  const t = text.trim();
  if (!t) return false;
  const isPureMath =
    (t.startsWith('$$') && t.endsWith('$$')) ||
    (t.startsWith('\\[') && t.endsWith('\\]')) ||
    (t.startsWith('$') && t.endsWith('$') && t.split('$').length === 3);
  if (isPureMath) return true;
  return t.includes('=') && t.length <= 90 && !t.includes('http') && !t.includes('. ');
}

export function appendSectionText(existing: string, addition: string): string {
  const add = addition.trim();
  if (!add) return existing;
  return existing ? `${existing}\n\n${add}` : add;
}

function stripAiChatter(text: string): string {
  return text
    .split('\n')
    .filter((line) => {
      const t = line.trim().toLowerCase();
      if (!t) return true;
      if (/^(here (is|are)|sure[!,.]|certainly[!,.]|below (is|are)|hope this helps|let me know)/i.test(t)) {
        return false;
      }
      if (t.startsWith('```')) return false;
      return true;
    })
    .join('\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}

function fixBackwardsChatGpt(text: string): string {
  const cleaned = stripAiChatter(text);
  return cleaned
    .split('\n')
    .map((raw) => {
      const indent = raw.slice(0, raw.length - raw.trimStart().length);
      const t = raw.trim();
      if (!t) return '';
      const prefixM = /^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$/.exec(t);
      const prefix = prefixM ? prefixM[1] : '';
      const body = prefixM ? prefixM[2] : t;
      const normPrefix = prefix && !/^\d/.test(prefix) ? '- ' : prefix;
      const split = splitLeadAndDetail(body, 'BACKWARDS_ANSWER_FIRST');
      if (split.hasRecallTarget && split.lead && split.detail) {
        return `${indent}${normPrefix}**${split.lead}** -> ${split.detail}`;
      }
      return `${indent}${normPrefix}${body}`;
    })
    .join('\n')
    .trim();
}

function swapLeadDetail(text: string): string {
  return text
    .split('\n')
    .map((raw) => {
      const indent = raw.slice(0, raw.length - raw.trimStart().length);
      const t = raw.trim();
      const prefixM = /^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$/.exec(t);
      const prefix = prefixM ? prefixM[1] : '';
      const body = prefixM ? prefixM[2] : t;
      const pair = splitDirectKeyValue(body, 'TERM_FIRST');
      if (pair && pair.lead && pair.detail) {
        return `${indent}${prefix}**${pair.detail}** -> ${pair.lead}`;
      }
      return raw;
    })
    .join('\n');
}

function mergeNestedBullets(text: string): string {
  const out: string[] = [];
  let insideNumbered = false;
  for (const raw of text.split('\n')) {
    const t = raw.trim();
    if (!t) {
      insideNumbered = false;
      out.push('');
      continue;
    }
    if (t.startsWith('#') || t.startsWith('>') || t.startsWith('|')) {
      insideNumbered = false;
      out.push(t);
    } else if (/^\d+[.)]\s+.+/.test(t)) {
      insideNumbered = true;
      out.push(t);
    } else if (insideNumbered && /^[-*•‣▪]\s+.+/.test(t)) {
      out.push(`  - ${t.slice(1).trim()}`);
    } else if (insideNumbered && raw.startsWith('  ')) {
      out.push(raw);
    } else if (insideNumbered && !t.includes('->')) {
      out.push(`  - ${t}`);
    } else {
      insideNumbered = false;
      out.push(t);
    }
  }
  return out.join('\n').trim();
}

function splitSemicolons(text: string): string {
  const out: string[] = [];
  for (const raw of text.split('\n')) {
    const t = raw.trim();
    if (t.includes(';') && !t.startsWith('|')) {
      const prefixM = /^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$/.exec(t);
      const prefix = prefixM ? prefixM[1] : '1. ';
      const body = prefixM ? prefixM[2] : t;
      const parts = body.split(';').map((s) => s.trim()).filter(Boolean);
      if (parts.length >= 2) {
        const firstSplit = splitDirectKeyValue(parts[0], 'AUTO_DETECT');
        if (firstSplit) {
          out.push(`${prefix}**${firstSplit.lead}** -> ${firstSplit.detail}`);
        } else {
          out.push(`${prefix}${parts[0]}`);
        }
        for (const sub of parts.slice(1)) {
          out.push(`  - ${sub}`);
        }
      } else {
        out.push(raw);
      }
    } else {
      out.push(raw);
    }
  }
  return out.join('\n').trim();
}

export function formatRichStudyHtml(raw: string): string {
  if (!raw.trim()) return '';
  const withLatex = LatexHelper.hasLatex(raw) ? LatexHelper.toRichTextString(raw) : raw;
  const tokens = RichTextHelper.tokenize(withLatex);
  return tokens
    .map((t) => {
      let html = RichTextHelper.escapeHtml(t.text).replace(/\n/g, '<br/>');
      if (t.code) html = `<code>${html}</code>`;
      if (t.bold) html = `<strong>${html}</strong>`;
      if (t.italic) html = `<em>${html}</em>`;
      if (t.underline) html = `<u>${html}</u>`;
      if (t.sub) html = `<sub>${html}</sub>`;
      if (t.sup) html = `<sup>${html}</sup>`;
      return html;
    })
    .join('');
}

export function detectStudyNoteSourceHint(rawText: string): string {
  const sample = rawText.slice(0, 800).toLowerCase();
  if (sample.includes('|') && sample.includes('---')) return 'Structured Matrix';
  if (/^\s{2,}[-*•\d]/m.test(rawText)) return 'Multi-Liner Hierarchy';
  if (/^\s*(?:\d+[.)]|[-*•])\s+/m.test(rawText)) return 'One-Liners / Bullets';
  if (rawText.includes('## ') || rawText.includes('**')) return 'Markdown Knowledge';
  return 'Knowledge Set';
}

export function applyStudyNoteTransform(rawText: string, action: KnowledgeTransformAction): string {
  switch (action) {
    case 'FIX_BACKWARDS_CHATGPT':
      return fixBackwardsChatGpt(rawText);
    case 'SWAP_LEAD_DETAIL':
      return swapLeadDetail(rawText);
    case 'MERGE_NESTED_BULLETS':
      return mergeNestedBullets(rawText);
    case 'STRIP_AI_CHATTER':
      return stripAiChatter(rawText);
    case 'SPLIT_SEMICOLONS':
      return splitSemicolons(rawText);
    default:
      return rawText;
  }
}

export function normalizeStudyNoteUnitSignature(block: StudyNoteBlock): string {
  const raw =
    block.kind === 'one_liner'
      ? block.leadTerm.trim() || block.detail
      : block.kind === 'multi_liner_card'
      ? block.title
      : '';
  return raw
    .toLowerCase()
    .replace(/^(?:q\s*\d+|\d+)\s*[:.)\-]\s*/i, '')
    .replace(/[^\p{L}\p{N}]+/gu, ' ')
    .trim();
}
