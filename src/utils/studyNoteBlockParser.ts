import {
  DEFAULT_KNOWLEDGE_RULE,
  type KnowledgeAppendPreview,
  type KnowledgeFormatRule,
  type StudyNoteBlock,
  type StudyNoteCardSection,
} from '../types/phase4';
import {
  appendSectionText,
  CALLOUT_TAG_REGEX,
  cleanMarkdownDecorators,
  collectDisplayMathBlock,
  countIndentLevel,
  extractColonHeadingOrLead,
  findNextNonEmptyLine,
  isDisplayMathStart,
  isQaBlockBoundary,
  isStructuralBoundary,
  leadingSpaces,
  looksLikeFormula,
  matchMarkdownHeading,
  matchStandaloneCallout,
  matchStandaloneCalloutLabelOnly,
  matchTagSubLine,
  normalizeDelimiters,
  normalizeStudyNoteUnitSignature,
  splitDirectKeyValue,
  splitLeadAndDetail,
} from './studyNoteTransformsAndHelpers';

export function parseStudyNoteBlocks(rawText: string, rule: KnowledgeFormatRule): StudyNoteBlock[] {
  const normalized = normalizeDelimiters(rawText).trim();
  if (!normalized) return [];

  const lines = normalized.split('\n');
  const blocks: StudyNoteBlock[] = [];
  let blockCounter = 0;
  let factSeq = 1;
  let i = 0;

  while (i < lines.length) {
    const rawLine = lines[i];
    const trimmed = rawLine.trim();
    if (!trimmed || trimmed === '---' || trimmed === '***' || trimmed.startsWith('```')) {
      i++;
      continue;
    }

    // 1. Markdown Headings (supports ##Heading without space while guarding #1 prose tokens)
    // [DEPRECATED 2026-11-30] Reason: Required whitespace after #, causing ##Governance to fall back to literal paragraph text. Restore if: strict CommonMark space-after-# headings are required.
    // const mdHead = /^(#{1,4})\s+(.+)$/.exec(trimmed);
    const mdHead = matchMarkdownHeading(trimmed);
    if (mdHead) {
      blocks.push({
        kind: 'heading',
        blockIndex: blockCounter++,
        level: mdHead.level,
        text: mdHead.text,
      });
      i++;
      continue;
    }

    // 2. Standalone Topic Headings
    if (
      /^(?:TOPIC|SECTION|UNIT|CHAPTER|PART|MODULE)\s*[\dIVXA-Z]*\s*[:-]\s*.+/i.test(trimmed) &&
      trimmed.length <= 120
    ) {
      blocks.push({
        kind: 'heading',
        blockIndex: blockCounter++,
        level: 2,
        text: cleanMarkdownDecorators(trimmed),
      });
      i++;
      continue;
    }

    // 3. Markdown Table
    if (
      trimmed.startsWith('|') &&
      trimmed.split('|').length >= 3 &&
      i + 1 < lines.length &&
      lines[i + 1].trim().includes('|')
    ) {
      const tableLines: string[] = [];
      let j = i;
      while (j < lines.length && lines[j].trim().includes('|')) {
        tableLines.push(lines[j].trim());
        j++;
      }
      const parsedRows = tableLines
        .filter((ln) => !/^\|?\s*[:-]+(\s*\|\s*[:-]+)+\s*\|?$/.test(ln))
        .map((row) =>
          row
            .replace(/^\|+|\|+$/g, '')
            .split('|')
            .map((c) => cleanMarkdownDecorators(c.trim()))
        )
        .filter((cells) => cells.some((c) => c.length > 0));

      if (parsedRows.length >= 2) {
        blocks.push({
          kind: 'table',
          blockIndex: blockCounter++,
          headers: parsedRows[0],
          rows: parsedRows.slice(1),
        });
        i = j;
        continue;
      }
    }

    // 4. Callout / Blockquote
    if (trimmed.startsWith('>')) {
      const calloutLines: string[] = [];
      let j = i;
      while (j < lines.length && lines[j].trim().startsWith('>')) {
        calloutLines.push(lines[j].trim().replace(/^>+/, '').trim());
        j++;
      }
      const joined = calloutLines.join('\n');
      const colonIdx = joined.indexOf(':');
      const prefixClean =
        colonIdx > 0 ? cleanMarkdownDecorators(joined.slice(0, colonIdx)) : '';
      const hasLabel = colonIdx > 0 && prefixClean.length > 0 && prefixClean.length <= 28;
      blocks.push({
        kind: 'callout',
        blockIndex: blockCounter++,
        label: hasLabel ? prefixClean : 'Key Insight',
        body: hasLabel
          ? joined.slice(colonIdx + 1).replace(/^\s*[*_]{1,3}\s*/, '').trim()
          : joined.trim(),
      });
      i = j;
      continue;
    }

    // 5. Q: / A: Pair (multi-paragraph, tables, callouts, formulas, colon hierarchy)
    const qMatch = /^(?:Q(?:\d+)?|Question)\s*[:.-]\s*(.+)$/i.exec(trimmed);
    if (qMatch) {
      const qText = cleanMarkdownDecorators(qMatch[1]);
      const paragraphs: string[] = [];
      const nested: { level: number; text: string }[] = [];
      const richSections: StudyNoteCardSection[] = [];
      let formula = '';
      let keyTakeaway = '';
      let inDashGroup = false;
      let j = i + 1;

      while (j < lines.length) {
        const nextRaw = lines[j];
        const nextTrim = nextRaw.trim();
        if (!nextTrim) {
          const nxt = findNextNonEmptyLine(lines, j + 1);
          if (nxt === -1) break;
          if (isQaBlockBoundary(lines[nxt].trim(), leadingSpaces(lines[nxt]), rule.layerOrder)) break;
          j = nxt;
          continue;
        }
        if (isQaBlockBoundary(nextTrim, leadingSpaces(nextRaw), rule.layerOrder)) break;

        // Embedded Markdown Table inside Q&A answer
        if (
          nextTrim.startsWith('|') &&
          nextTrim.split('|').length >= 3 &&
          j + 1 < lines.length &&
          lines[j + 1].trim().includes('|')
        ) {
          const tableLines: string[] = [];
          let tj = j;
          while (tj < lines.length && lines[tj].trim().includes('|')) {
            tableLines.push(lines[tj].trim());
            tj++;
          }
          const parsedRows = tableLines
            .filter((ln) => !/^\|?\s*[:-]+(\s*\|\s*[:-]+)+\s*\|?$/.test(ln))
            .map((row) =>
              row
                .replace(/^\|+|\|+$/g, '')
                .split('|')
                .map((c) => cleanMarkdownDecorators(c.trim()))
            )
            .filter((cells) => cells.some((c) => c.length > 0));
          if (parsedRows.length >= 2) {
            richSections.push({ kind: 'table', headers: parsedRows[0], rows: parsedRows.slice(1) });
            inDashGroup = false;
            j = tj;
            continue;
          }
        }

        // Embedded Callout / Exam Tip (> ...) inside Q&A answer
        if (nextTrim.startsWith('>')) {
          const calloutLines: string[] = [];
          let cj = j;
          while (cj < lines.length && lines[cj].trim().startsWith('>')) {
            calloutLines.push(lines[cj].trim().replace(/^>+/, '').trim());
            cj++;
          }
          const joined = calloutLines.join('\n');
          const colonIdx = joined.indexOf(':');
          const prefixClean = colonIdx > 0 ? cleanMarkdownDecorators(joined.slice(0, colonIdx)) : '';
          const hasLabel = colonIdx > 0 && prefixClean.length > 0 && prefixClean.length <= 28;
          richSections.push({
            kind: 'callout',
            label: hasLabel ? prefixClean : 'Key Insight',
            body: hasLabel
              ? joined.slice(colonIdx + 1).replace(/^\s*[*_]{1,3}\s*/, '').trim()
              : joined.trim(),
          });
          inDashGroup = false;
          j = cj;
          continue;
        }

        if (isDisplayMathStart(nextTrim)) {
          const { block, nextIdx } = collectDisplayMathBlock(lines, j);
          if (!formula) formula = block;
          else paragraphs.push(block);
          richSections.push({ kind: 'formula', text: block });
          inDashGroup = false;
          j = nextIdx;
          continue;
        }

        const aMatch = /^(?:A(?:ns(?:wer)?)?|Explanation|Detail)\s*[:.-]\s*(.+)$/i.exec(nextTrim);
        const qaBullet = /^([-*•‣▪])\s+(.+)$/.exec(nextTrim);
        if (aMatch) {
          const ansText = aMatch[1].trim();
          const ansCallout = rule.includeCallouts ? matchStandaloneCallout(ansText) : null;
          if (ansCallout) {
            richSections.push({ kind: 'callout', label: ansCallout.label, body: ansCallout.body });
          } else {
            paragraphs.push(ansText);
            richSections.push({ kind: 'paragraph', text: ansText });
          }
          inDashGroup = false;
        } else if (qaBullet) {
          const marker = qaBullet[1];
          const bBody = qaBullet[2].trim();
          const fBullet = /^(?:\*\*|__)?(?:Formula|Equation)(?:\*\*|__)?\s*[:-]\s*(.+)$/i.exec(bBody);
          if (fBullet && !formula) {
            const cleanF = cleanMarkdownDecorators(fBullet[1]);
            formula = cleanF;
            richSections.push({ kind: 'formula', text: cleanF });
          } else {
            const rawIndent = leadingSpaces(nextRaw);
            let bulletLevel: number;
            if (marker === '-' && bBody.endsWith(':')) {
              inDashGroup = true;
              bulletLevel = 1;
            } else if (marker === '*' && inDashGroup && rawIndent === 0) {
              bulletLevel = 2;
            } else {
              if (marker === '-') inDashGroup = false;
              bulletLevel = countIndentLevel(nextRaw);
            }
            nested.push({ level: bulletLevel, text: bBody });
            richSections.push({ kind: 'bullet', level: bulletLevel, text: bBody });
          }
        } else {
          inDashGroup = false;
          const standaloneCallout = rule.includeCallouts ? matchStandaloneCallout(nextTrim) : null;
          const standaloneHeaderOnly =
            rule.includeCallouts && !standaloneCallout ? matchStandaloneCalloutLabelOnly(nextTrim) : null;

          const keyTakeawayMatch = /^(?:\*\*|__)?(?:Key Takeaway|Takeaway)(?:\*\*|__)?\s*[:-]\s*(.+)$/i.exec(
            nextTrim
          );
          if (standaloneCallout) {
            richSections.push({ kind: 'callout', label: standaloneCallout.label, body: standaloneCallout.body });
          } else if (keyTakeawayMatch) {
            keyTakeaway = appendSectionText(keyTakeaway, keyTakeawayMatch[1].trim());
          } else if (
            standaloneHeaderOnly &&
            j + 1 < lines.length &&
            lines[j + 1].trim().length > 0 &&
            !isQaBlockBoundary(lines[j + 1].trim(), leadingSpaces(lines[j + 1]), rule.layerOrder)
          ) {
            richSections.push({
              kind: 'callout',
              label: standaloneHeaderOnly,
              body: lines[j + 1].trim(),
            });
            j += 2;
            continue;
          } else {
            const colonSplit = extractColonHeadingOrLead(nextTrim, true);
            const isNumberedLine = /^\d{1,4}[.)]\s+/.test(nextTrim);
            if (colonSplit && colonSplit.isStandaloneHeading && !isNumberedLine) {
              richSections.push({ kind: 'subheading', text: colonSplit.label });
            } else if (looksLikeFormula(nextTrim) && !formula) {
              formula = nextTrim;
              richSections.push({ kind: 'formula', text: nextTrim });
            } else {
              paragraphs.push(nextTrim);
              richSections.push({ kind: 'paragraph', text: nextTrim });
            }
          }
        }
        j++;
      }

      if (paragraphs.length > 0 || nested.length > 0 || formula || keyTakeaway || richSections.length > 0) {
        blocks.push({
          kind: 'multi_liner_card',
          blockIndex: blockCounter++,
          displayIndex: String(factSeq++),
          title: qText,
          badge: rule.collectionType === 'LONG_ANSWER' ? 'Long Q&A' : 'Q & A',
          paragraphs,
          nestedBullets: nested,
          formula,
          isReversed: false,
          isQuestionCard: false,
          questionType: rule.collectionType === 'LONG_ANSWER' ? 'Long-Form Q&A' : 'Q & A',
          statusTag: '',
          candidateAnswer: '',
          optionsList: [],
          correctAnswer: '',
          keyTakeaway,
          richSections,
        });
        i = j;
        continue;
      }
    }

    // 6. Numbered or top-level bullet item
    const listMatch = /^(?:(\d{1,4})[.)]|[-*•‣▪])\s+(.+)$/.exec(trimmed);
    if (listMatch) {
      const baseIndent = leadingSpaces(rawLine);
      const displayIdx = listMatch[1] || String(factSeq);
      factSeq++;
      const content = listMatch[2].trim();

      const nestedBullets: { level: number; text: string }[] = [];
      const extraParagraphs: string[] = [];
      const richSectionsCollector: StudyNoteCardSection[] = [];
      let formula = '';
      let parsedQuestionType = '';
      let parsedStatusTag = '';
      let parsedCandidateAnswer = '';
      const parsedOptions: { label: string; text: string }[] = [];
      let parsedCorrectAnswer = '';
      let parsedKeyTakeaway = '';
      let j = i + 1;

      if (rule.preserveNestedBullets || rule.collectionType === 'LONG_ANSWER') {
        while (j < lines.length) {
          const subRaw = lines[j];
          const subTrim = subRaw.trim();
          if (!subTrim) {
            const nxt = findNextNonEmptyLine(lines, j + 1);
            if (nxt === -1) break;
            const lookRaw = lines[nxt];
            const lookTrim = lookRaw.trim();
            const lookIndent = leadingSpaces(lookRaw);
            if (isStructuralBoundary(lookTrim)) break;
            const isSiblingList = lookIndent <= baseIndent && /^(?:\d{1,4}[.)]|[-*•‣▪])\s+/.test(lookTrim);
            const isNextKV =
              lookIndent <= baseIndent &&
              splitDirectKeyValue(lookTrim, rule.layerOrder) !== null &&
              extractColonHeadingOrLead(lookTrim, true) === null &&
              matchStandaloneCallout(lookTrim) === null;
            if (isSiblingList || isNextKV) break;
            const isLongCont =
              lookIndent > baseIndent ||
              isDisplayMathStart(lookTrim) ||
              matchTagSubLine(lookTrim) !== null ||
              matchStandaloneCallout(lookTrim) !== null ||
              extractColonHeadingOrLead(lookTrim, true) !== null ||
              rule.collectionType === 'LONG_ANSWER' ||
              rule.collectionType === 'CONCEPT_CODEX';
            if (!isLongCont) break;
            j = nxt;
            continue;
          }
          if (isStructuralBoundary(subTrim)) break;

          if (isDisplayMathStart(subTrim)) {
            const { block, nextIdx } = collectDisplayMathBlock(lines, j);
            if (!formula) formula = block;
            else extraParagraphs.push(block);
            richSectionsCollector.push({ kind: 'formula', text: block });
            j = nextIdx;
            continue;
          }

          const subIndent = leadingSpaces(subRaw);
          const subBullet = /^(?:[-*•‣▪◦]|\d+[.)]|[a-zA-Z][.)])\s+(.+)$/.exec(subTrim);
          const isIndentedMore = subIndent > baseIndent;
          const isTagSubLine = matchTagSubLine(subTrim);
          const standaloneCallout =
            rule.includeCallouts && !subBullet ? matchStandaloneCallout(subTrim) : null;

          if (standaloneCallout) {
            richSectionsCollector.push({
              kind: 'callout',
              label: standaloneCallout.label,
              body: standaloneCallout.body,
            });
            j++;
          } else if (isIndentedMore && subBullet) {
            const level = Math.max(1, Math.min(3, Math.floor((subIndent - baseIndent) / 2)));
            const bulletRaw = subBullet[1].trim();
            const bulletClean = cleanMarkdownDecorators(bulletRaw);
            const optMatch = /^\(([A-Ea-e])\)\s+(.+)$/.exec(bulletClean);
            const qMeta = /^(Question Type|Type|Status|Correct Answer|Key Takeaway|Explanation|Solution|Formula|Equation)\s*:\s*(.+)$/i.exec(
              bulletClean
            );

            if (optMatch && level === 1) {
              parsedOptions.push({ label: optMatch[1].toUpperCase(), text: optMatch[2].trim() });
            } else if (qMeta) {
              const key = qMeta[1].trim().toLowerCase();
              const cleanVal = qMeta[2].trim();
              const rawBody = bulletRaw.slice(bulletRaw.indexOf(':') + 1).trim();
              if (key === 'type' || key === 'question type') parsedQuestionType = cleanVal;
              else if (key === 'status') {
                parsedStatusTag = cleanVal;
                const mk = /Marked\s+([A-Ea-e0-9-]+)/i.exec(cleanVal);
                if (mk) parsedCandidateAnswer = mk[1].toUpperCase();
              } else if (key === 'correct answer') parsedCorrectAnswer = cleanVal;
              else if (key === 'key takeaway' || key === 'explanation' || key === 'solution') {
                parsedKeyTakeaway = appendSectionText(parsedKeyTakeaway, rawBody);
              } else if (key === 'formula' || key === 'equation') {
                formula = cleanVal;
                richSectionsCollector.push({ kind: 'formula', text: cleanVal });
              }
            } else if (looksLikeFormula(bulletClean) && !formula) {
              formula = bulletClean;
              richSectionsCollector.push({ kind: 'formula', text: bulletClean });
            } else {
              nestedBullets.push({ level, text: bulletRaw });
              richSectionsCollector.push({ kind: 'bullet', level, text: bulletRaw });
            }
            j++;
          } else if (isTagSubLine) {
            const tag = cleanMarkdownDecorators(subTrim.split(':')[0].split('-')[0]);
            const body = isTagSubLine[1].trim();
            const tLow = tag.toLowerCase();
            if (tLow === 'formula' || tLow === 'equation') {
              formula = cleanMarkdownDecorators(body);
              richSectionsCollector.push({ kind: 'formula', text: formula });
            } else if (tLow === 'type' || tLow === 'question type') parsedQuestionType = cleanMarkdownDecorators(body);
            else if (tLow === 'status') parsedStatusTag = cleanMarkdownDecorators(body);
            else if (tLow === 'correct answer' || tLow === 'answer') parsedCorrectAnswer = cleanMarkdownDecorators(body);
            else if (tLow === 'key takeaway' || tLow === 'explanation' || tLow === 'solution') {
              parsedKeyTakeaway = appendSectionText(parsedKeyTakeaway, body);
            } else if (CALLOUT_TAG_REGEX.test(tag) && rule.includeCallouts) {
              nestedBullets.push({ level: 1, text: `**${tag}:** ${body}` });
              richSectionsCollector.push({ kind: 'callout', label: tag, body });
            } else {
              const formatted = `**${tag}:** ${body}`;
              nestedBullets.push({ level: 1, text: formatted });
              richSectionsCollector.push({ kind: 'bullet', level: 1, text: formatted });
            }
            j++;
          } else if (
            isIndentedMore ||
            ((rule.collectionType === 'LONG_ANSWER' || rule.collectionType === 'CONCEPT_CODEX') &&
              !/^(?:\d{1,4}[.)]|[-*•‣▪])\s+/.test(subTrim) &&
              (splitDirectKeyValue(subTrim, rule.layerOrder) === null ||
                extractColonHeadingOrLead(subTrim, true) !== null))
          ) {
            const colonSplit = extractColonHeadingOrLead(subTrim, true);
            if (colonSplit && colonSplit.isStandaloneHeading) {
              richSectionsCollector.push({ kind: 'subheading', text: colonSplit.label });
            } else if (looksLikeFormula(subTrim) && !formula) {
              formula = subTrim;
              richSectionsCollector.push({ kind: 'formula', text: subTrim });
            } else {
              extraParagraphs.push(subTrim);
              richSectionsCollector.push({ kind: 'paragraph', text: subTrim });
            }
            j++;
          } else {
            break;
          }
        }
      }

      const cleanedFull = cleanMarkdownDecorators(content);
      const qPrefixMatch = /^(Q\d+)\s*[:.]\s*(.+)$/i.exec(cleanedFull);
      const isQuestionCard =
        qPrefixMatch !== null ||
        Boolean(parsedStatusTag) ||
        Boolean(parsedCorrectAnswer) ||
        parsedOptions.length > 0 ||
        (Boolean(parsedKeyTakeaway) && rule.collectionType !== 'LONG_ANSWER');

      if (isQuestionCard) {
        const badge = qPrefixMatch ? qPrefixMatch[1].toUpperCase() : `Q${displayIdx}`;
        const stem = qPrefixMatch ? qPrefixMatch[2].trim() : cleanedFull;
        const qType = parsedQuestionType || (parsedOptions.length > 0 ? 'MCQ Review' : 'Remediation');
        blocks.push({
          kind: 'multi_liner_card',
          blockIndex: blockCounter++,
          displayIndex: badge,
          title: stem,
          badge: qType,
          paragraphs: Array.from(new Set(extraParagraphs)),
          nestedBullets,
          formula,
          isReversed: false,
          isQuestionCard: true,
          questionType: qType,
          statusTag: parsedStatusTag,
          candidateAnswer: parsedCandidateAnswer,
          optionsList: parsedOptions,
          correctAnswer: parsedCorrectAnswer,
          keyTakeaway: parsedKeyTakeaway,
        });
        i = j;
        continue;
      }

      const split = splitLeadAndDetail(content, rule.layerOrder);
      const useMulti =
        nestedBullets.length > 0 ||
        extraParagraphs.length > 0 ||
        richSectionsCollector.length > 0 ||
        Boolean(formula) ||
        split.detail.length > 155 ||
        rule.collectionType === 'MULTI_LINER' ||
        rule.collectionType === 'CONCEPT_CODEX' ||
        rule.collectionType === 'LONG_ANSWER';

      if (useMulti) {
        const cardTitle =
          split.lead ||
          (split.detail.length > 88 ? `${split.detail.slice(0, 88)}…` : split.detail);
        let leadDetailPara: string | null = null;
        if (split.lead && split.detail) leadDetailPara = split.detail;
        else if (
          !split.lead &&
          split.detail &&
          (split.detail.length > 88 ||
            (extraParagraphs.length === 0 && nestedBullets.length === 0 && richSectionsCollector.length === 0))
        ) {
          leadDetailPara = split.detail;
        }
        const cardParagraphs: string[] = [];
        if (leadDetailPara) cardParagraphs.push(leadDetailPara);
        cardParagraphs.push(...extraParagraphs);

        const finalRichSections: StudyNoteCardSection[] = [];
        if (leadDetailPara) finalRichSections.push({ kind: 'paragraph', text: leadDetailPara });
        finalRichSections.push(...richSectionsCollector);

        const resolvedType =
          parsedQuestionType ||
          (rule.collectionType === 'LONG_ANSWER'
            ? 'Long-Form Q&A'
            : rule.collectionType === 'FLASHCARDS'
            ? 'Flashcard'
            : formula
            ? 'Formula & Concept'
            : rule.collectionType === 'FORMULA_SHEET'
            ? 'Formula'
            : 'Concept Card');

        blocks.push({
          kind: 'multi_liner_card',
          blockIndex: blockCounter++,
          displayIndex: displayIdx,
          title: cardTitle,
          badge: split.isReversed ? 'REVERSED' : '',
          paragraphs: Array.from(new Set(cardParagraphs)),
          nestedBullets,
          formula,
          isReversed: split.isReversed,
          isQuestionCard: false,
          questionType: resolvedType,
          statusTag: '',
          candidateAnswer: '',
          optionsList: [],
          correctAnswer: '',
          keyTakeaway: parsedKeyTakeaway,
          richSections: finalRichSections,
        });
      } else {
        blocks.push({
          kind: 'one_liner',
          blockIndex: blockCounter++,
          displayIndex: displayIdx,
          leadTerm: split.lead,
          detail: split.detail,
          hasRecallTarget: split.hasRecallTarget,
        });
      }

      i = j;
      continue;
    }

    // 6b. Top-level standalone Callout without > (e.g., Exam Tip:, Exam Trap:, Mnemonic:)
    const topCallout = rule.includeCallouts ? matchStandaloneCallout(trimmed) : null;
    if (topCallout) {
      blocks.push({
        kind: 'callout',
        blockIndex: blockCounter++,
        label: topCallout.label,
        body: topCallout.body,
      });
      i++;
      continue;
    }

    // 7. Standalone Direct Key -> Value Line (unnumbered)
    const directPair = splitDirectKeyValue(trimmed, rule.layerOrder);
    if (directPair) {
      blocks.push({
        kind: 'one_liner',
        blockIndex: blockCounter++,
        displayIndex: String(factSeq++),
        leadTerm: directPair.lead,
        detail: directPair.detail,
        hasRecallTarget: true,
      });
      i++;
      continue;
    }

    // 8. Standalone Display Math Block
    if (isDisplayMathStart(trimmed)) {
      const { block, nextIdx } = collectDisplayMathBlock(lines, i);
      blocks.push({
        kind: 'paragraph',
        blockIndex: blockCounter++,
        text: block,
      });
      i = nextIdx;
      continue;
    }

    // 9. Plain Paragraph
    blocks.push({
      kind: 'paragraph',
      blockIndex: blockCounter++,
      text: trimmed,
    });
    i++;
  }

  return blocks;
}

export function countStudyNoteItems(rawText: string, rule: KnowledgeFormatRule): number {
  return parseStudyNoteBlocks(rawText, rule).filter(
    (b) => b.kind === 'one_liner' || b.kind === 'multi_liner_card'
  ).length;
}

export function prepareAppendedStudyNoteContent(
  existingRaw: string,
  newRaw: string,
  rule: KnowledgeFormatRule = DEFAULT_KNOWLEDGE_RULE,
  skipDuplicates: boolean = true
): KnowledgeAppendPreview {
  const trimmedExisting = (existingRaw || '').trimEnd();
  const trimmedNew = normalizeDelimiters(newRaw || '').trim();
  const existingBlocks = parseStudyNoteBlocks(trimmedExisting, rule);
  const existingUnits = existingBlocks.filter(
    (b) => b.kind === 'one_liner' || b.kind === 'multi_liner_card'
  );

  if (!trimmedNew) {
    return {
      combinedContent: existingRaw,
      appendSegment: '',
      existingUnitCount: existingUnits.length,
      parsedNewUnitCount: 0,
      addedUnitCount: 0,
      skippedDuplicatesCount: 0,
      structuralBlocksCount: 0,
    };
  }

  const existingKeys = new Set(
    existingUnits.map((u) => normalizeStudyNoteUnitSignature(u)).filter(Boolean)
  );
  const candidateBlocks = parseStudyNoteBlocks(trimmedNew, rule);
  const candidateUnits = candidateBlocks.filter(
    (b) => b.kind === 'one_liner' || b.kind === 'multi_liner_card'
  );
  const structuralBlocksCount = candidateBlocks.filter(
    (b) =>
      b.kind === 'heading' ||
      b.kind === 'table' ||
      b.kind === 'callout' ||
      b.kind === 'paragraph'
  ).length;

  let addedUnitCount = 0;
  let skippedDuplicatesCount = 0;
  let keptText = '';

  if (!skipDuplicates || existingKeys.size === 0 || candidateUnits.length === 0) {
    for (const u of candidateUnits) {
      const sig = normalizeStudyNoteUnitSignature(u);
      if (sig) existingKeys.add(sig);
    }
    addedUnitCount = candidateUnits.length;
    keptText = trimmedNew;
  } else {
    const lines = trimmedNew.split('\n');
    const keptChunks: string[] = [];
    let currentChunk: string[] = [];

    const flushChunk = () => {
      if (currentChunk.length === 0) return;
      const chunkText = currentChunk.join('\n').trim();
      currentChunk = [];
      if (!chunkText) return;
      const chunkBlocks = parseStudyNoteBlocks(chunkText, rule);
      const chunkUnits = chunkBlocks.filter(
        (b) => b.kind === 'one_liner' || b.kind === 'multi_liner_card'
      );
      if (chunkUnits.length === 0) {
        keptChunks.push(chunkText);
        return;
      }
      const sig = normalizeStudyNoteUnitSignature(chunkUnits[0]);
      if (sig && existingKeys.has(sig)) {
        skippedDuplicatesCount++;
      } else {
        if (sig) existingKeys.add(sig);
        addedUnitCount += chunkUnits.length;
        keptChunks.push(chunkText);
      }
    };

    for (const rawLine of lines) {
      const t = rawLine.trim();
      const indent = leadingSpaces(rawLine);
      const startsNewTopLevelItem =
        indent <= 1 &&
        // [DEPRECATED 2026-11-30] Reason: Strict whitespace-after-# regex missed headings like ##Governance. Restore if: strict CommonMark spacing is required.
        // (/^#{1,4}\s+/.test(t) ||
        (matchMarkdownHeading(t) !== null ||
          /^(?:Q\d*|Question)\s*[:.\-]\s+/i.test(t) ||
          /^(?:\d{1,4}[.)]|[-*•‣▪])\s+/.test(t) ||
          splitDirectKeyValue(t, rule.layerOrder) !== null);
      if (startsNewTopLevelItem && currentChunk.length > 0) {
        flushChunk();
      }
      currentChunk.push(rawLine);
    }
    flushChunk();
    keptText = keptChunks.join('\n\n').trim();
  }

  let nextNumber = existingUnits.length + 1;
  const finalAppendSegment = !keptText
    ? ''
    : keptText
        .split('\n')
        .map((line) => {
          const indent = leadingSpaces(line);
          if (indent <= 1) {
            const qMatch = /^(\s*)Q(\d+)(\s*[:.\-]\s+.+)$/i.exec(line);
            if (qMatch) {
              const n = nextNumber++;
              return `${qMatch[1]}Q${n}${qMatch[3]}`;
            }
            const numMatch = /^(\s*)(\d{1,4})([.)]\s+.+)$/.exec(line);
            if (numMatch) {
              const n = nextNumber++;
              return `${numMatch[1]}${n}${numMatch[3]}`;
            }
          }
          return line;
        })
        .join('\n');

  const combinedContent = !finalAppendSegment
    ? existingRaw
    : !trimmedExisting
    ? finalAppendSegment
    : `${trimmedExisting}\n\n${finalAppendSegment}`;

  return {
    combinedContent,
    appendSegment: finalAppendSegment,
    existingUnitCount: existingUnits.length,
    parsedNewUnitCount: candidateUnits.length,
    addedUnitCount,
    skippedDuplicatesCount,
    structuralBlocksCount,
  };
}
