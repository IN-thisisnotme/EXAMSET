export type {
  CategorizationApplyOutcome,
  CategorizationBatchResult,
  CategorizationParsePreview,
  CategorizationQueueStats,
  CategorizedAssignmentPreview,
  MicroFolderConsolidationItem,
  MicroFolderConsolidationOutcome,
  MicroFolderConsolidationPreview,
  ResolvedFolderPathPreview,
  SubcategorizationBatchResult,
  UncategorizableDecisionPreview,
  UnmatchedCategorizationItem,
} from './vocabularyCategorizationTypes';

export {
  ALLOWED_CATEGORIZATION_BATCH_SIZES,
  CANONICAL_TOPIC_ROOTS,
  canonicalSpellingMatchKey,
  DEFAULT_CATEGORIZATION_BATCH_SIZE,
  isEntryExcluded,
} from './vocabularyCategorizationTypes';

export { salvageJsonObjects } from './vocabularyCategorizationPromptAndParse';

import {
  buildCategorizationBatch,
  buildCategorizationPrompt,
  buildSubcategorizationBatch,
  buildSubcategorizationPrompt,
  computeQueueStats,
  extractOverflowSubChildTags,
  formatExistingFolderTreeContext,
  parseCategorizationResponse,
  resolveFolderPathsPreview,
} from './vocabularyCategorizationPromptAndParse';
import {
  applyCategorizationPlan,
  consolidateMicroFoldersToTags,
  migrateSubChildFoldersToTags,
  previewMicroFolderConsolidation,
} from './vocabularyCategorizationApplyAndConsolidate';

export const VocabularyCategorizationEngine = {
  computeQueueStats,
  buildCategorizationBatch,
  buildSubcategorizationBatch,
  formatExistingFolderTreeContext,
  buildCategorizationPrompt,
  buildSubcategorizationPrompt,
  resolveFolderPathsPreview,
  extractOverflowSubChildTags,
  parseCategorizationResponse,
  applyCategorizationPlan,
  previewMicroFolderConsolidation,
  consolidateMicroFoldersToTags,
  migrateSubChildFoldersToTags,
};
