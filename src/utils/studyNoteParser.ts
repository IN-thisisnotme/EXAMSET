import {
  applyStudyNoteTransform,
  countAnswerWords,
  detectStudyNoteSourceHint,
  extractColonHeadingOrLead,
  matchMarkdownHeading,
  matchStandaloneCallout,
  normalizeStudyNoteUnitSignature,
} from './studyNoteTransformsAndHelpers';
import {
  countStudyNoteItems,
  parseStudyNoteBlocks,
  prepareAppendedStudyNoteContent,
} from './studyNoteBlockParser';
import {
  compileFlashcardPrompt,
  compileKnowledgePrompt,
  compileWeakAreasFromPaper,
  createFlashcardDeckStatsLabel,
  generatePrintableStudyNoteHtml,
} from './studyNotePromptAndPrint';

export type { ColonHierarchySplit } from './studyNoteTransformsAndHelpers';
export {
  countAnswerWords,
  extractColonHeadingOrLead,
  matchMarkdownHeading,
} from './studyNoteTransformsAndHelpers';
export { createFlashcardDeckStatsLabel } from './studyNotePromptAndPrint';

export const StudyNoteParser = {
  extractColonHeadingOrLead,
  matchStandaloneCallout,
  detectSourceHint: detectStudyNoteSourceHint,
  applyTransform: applyStudyNoteTransform,
  countStudyItems: countStudyNoteItems,
  normalizeUnitSignature: normalizeStudyNoteUnitSignature,
  prepareAppendedContent: prepareAppendedStudyNoteContent,
  parseBlocks: parseStudyNoteBlocks,
  compileWeakAreasFromPaper,
  generatePrintableHtml: generatePrintableStudyNoteHtml,
  compileKnowledgePrompt,
  compileFlashcardPrompt,
  countAnswerWords,
};
