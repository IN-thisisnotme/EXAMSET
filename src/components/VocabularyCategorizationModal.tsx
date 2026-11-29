import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  CheckCircle2,
  ClipboardPaste,
  Copy,
  Edit3,
  Folder,
  Lock,
  ShieldCheck,
  Sparkles,
  Unlock,
  X,
} from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import type {
  FlashcardSrsState,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { normalizeWordKey } from '../utils/vocabularyEngine';
import { compileVocabularyFolderTree } from '../utils/vocabularyFolderTree';
import {
  ALLOWED_CATEGORIZATION_BATCH_SIZES,
  DEFAULT_CATEGORIZATION_BATCH_SIZE,
  VocabularyCategorizationEngine,
  type CategorizationApplyOutcome,
  type CategorizationParsePreview,
  type CategorizedAssignmentPreview,
  type UncategorizableDecisionPreview,
} from '../utils/vocabularyCategorizationEngine';

interface VocabularyCategorizationModalProps {
  language: string;
  decks: VocabularyDeck[];
  folders: VocabularyFolder[];
  links: VocabularyEntryFolderLink[];
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  exclusions: VocabularyCategorizationExclusion[];
  approvedRecheckEntryIds: Set<string>;
  subcategorizeParentFolderId?: string | null;
  initialTab?: 'ORGANIZER' | 'DISCARDED';
  onClose: () => void;
  onUnlockRecheck: (entryIds: Set<string>) => void;
  onApplyPlan: (params: {
    language: string;
    acceptedAssignments: CategorizedAssignmentPreview[];
    acceptedDiscards: UncategorizableDecisionPreview[];
    subcategorizeParentFolderId?: string | null;
  }) => CategorizationApplyOutcome;
  onRemoveExclusion: (exclusionId: string) => void;
  onClearAllLanguageExclusions: () => void;
}

export const VocabularyCategorizationModal: React.FC<VocabularyCategorizationModalProps> = ({
  language,
  decks,
  folders,
  links,
  srsByDeck,
  exclusions,
  approvedRecheckEntryIds,
  subcategorizeParentFolderId = null,
  initialTab = 'ORGANIZER',
  onClose,
  onUnlockRecheck,
  onApplyPlan,
  onRemoveExclusion,
  onClearAllLanguageExclusions,
}) => {
  const { colors } = useTheme();
  const isSubcategorizeMode = Boolean(subcategorizeParentFolderId);

  const [activeTab, setActiveTab] = useState<'ORGANIZER' | 'DISCARDED'>(
    isSubcategorizeMode ? 'ORGANIZER' : initialTab
  );
  const [wizardStep, setWizardStep] = useState<'PROMPT' | 'REVIEW'>('PROMPT');
  const [batchSize, setBatchSize] = useState<number>(DEFAULT_CATEGORIZATION_BATCH_SIZE);
  const [includeChildWords, setIncludeChildWords] = useState<boolean>(false);
  const [promptCopied, setPromptCopied] = useState<boolean>(false);
  const [rawJsonInput, setRawJsonInput] = useState<string>('');
  const [parsePreview, setParsePreview] = useState<CategorizationParsePreview | null>(null);
  const [lastOutcome, setLastOutcome] = useState<CategorizationApplyOutcome | null>(null);

  const [acceptedCatMap, setAcceptedCatMap] = useState<Record<string, boolean>>({});
  const [editedPathMap, setEditedPathMap] = useState<Record<string, string>>({});
  const [moveFromParentMap, setMoveFromParentMap] = useState<Record<string, boolean>>({});
  const [acceptedDiscardMap, setAcceptedDiscardMap] = useState<Record<string, boolean>>({});
  const [rescuePathMap, setRescuePathMap] = useState<Record<string, string>>({});
  const [editingEntryId, setEditingEntryId] = useState<string | null>(null);

  // Discarded tab state
  const [selectedExclusionIds, setSelectedExclusionIds] = useState<Record<string, boolean>>({});
  const [showRecheckPermissionGate, setShowRecheckPermissionGate] = useState<boolean>(false);
  const [showClearAllConfirm, setShowClearAllConfirm] = useState<boolean>(false);

  const folderTree = useMemo(
    () => compileVocabularyFolderTree(language, decks, folders, links, srsByDeck),
    [language, decks, folders, links, srsByDeck]
  );

  const languageDecks = useMemo(
    () =>
      decks.filter(
        (d) => (d.language.trim() || 'English').toLowerCase() === (language.trim() || 'English').toLowerCase()
      ),
    [decks, language]
  );

  const languageExclusions = useMemo(
    () =>
      exclusions.filter(
        (ex) => (ex.language.trim() || 'English').toLowerCase() === (language.trim() || 'English').toLowerCase()
      ),
    [exclusions, language]
  );

  const subcatBatch = useMemo(() => {
    if (!subcategorizeParentFolderId) return null;
    return VocabularyCategorizationEngine.buildSubcategorizationBatch(
      language,
      subcategorizeParentFolderId,
      decks,
      folders,
      links,
      batchSize,
      includeChildWords
    );
  }, [subcategorizeParentFolderId, language, decks, folders, links, batchSize, includeChildWords]);

  const generalBatch = useMemo(() => {
    if (subcategorizeParentFolderId) return null;
    return VocabularyCategorizationEngine.buildCategorizationBatch(
      language,
      decks,
      folders,
      links,
      exclusions,
      batchSize,
      approvedRecheckEntryIds
    );
  }, [subcategorizeParentFolderId, language, decks, folders, links, exclusions, batchSize, approvedRecheckEntryIds]);

  const batchEntries = subcatBatch ? subcatBatch.batchEntries : generalBatch?.batchEntries || [];

  const compiledPrompt = useMemo(() => {
    if (subcatBatch) {
      return VocabularyCategorizationEngine.buildSubcategorizationPrompt(
        language,
        subcatBatch.parentNode,
        subcatBatch.existingChildFolders,
        subcatBatch.batchEntries
      );
    }
    return VocabularyCategorizationEngine.buildCategorizationPrompt(
      language,
      batchEntries,
      folderTree.allNodesOrdered
    );
  }, [subcatBatch, language, batchEntries, folderTree.allNodesOrdered]);

  const entryIdByWordKey = useMemo(() => {
    const m = new Map<string, string>();
    for (const d of languageDecks) {
      for (const e of d.entries) {
        const wk = normalizeWordKey(e.word);
        if (wk && !m.has(wk)) m.set(wk, e.id);
      }
    }
    return m;
  }, [languageDecks]);

  const selectedRecheckEntryIds = useMemo(() => {
    const out = new Set<string>();
    for (const ex of languageExclusions) {
      if (!selectedExclusionIds[ex.id]) continue;
      const resolvedId = ex.entryId || entryIdByWordKey.get(ex.wordKey.trim().toLowerCase()) || '';
      if (resolvedId) out.add(resolvedId);
    }
    return out;
  }, [languageExclusions, selectedExclusionIds, entryIdByWordKey]);

  const handleCopyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(compiledPrompt);
      setPromptCopied(true);
    } catch {
      setPromptCopied(true);
    }
  };

  const runParse = (jsonText: string) => {
    const preview = VocabularyCategorizationEngine.parseCategorizationResponse(
      jsonText,
      batchEntries,
      language,
      folders,
      exclusions,
      subcatBatch?.parentNode || null
    );
    setParsePreview(preview);
    setLastOutcome(null);
    const nextCat: Record<string, boolean> = {};
    const nextEdited: Record<string, string> = {};
    const nextMove: Record<string, boolean> = {};
    for (const item of preview.categorizedItems) {
      nextCat[item.entry.id] = true;
      nextEdited[item.entry.id] = item.resolvedPaths.map((p) => p.displayPath).join('; ');
      nextMove[item.entry.id] = item.moveFromParent;
    }
    const nextDisc: Record<string, boolean> = {};
    const nextRescue: Record<string, string> = {};
    for (const item of preview.discardedItems) {
      nextDisc[item.entry.id] = true;
      nextRescue[item.entry.id] = '';
    }
    setAcceptedCatMap(nextCat);
    setEditedPathMap(nextEdited);
    setMoveFromParentMap(nextMove);
    setAcceptedDiscardMap(nextDisc);
    setRescuePathMap(nextRescue);
    setEditingEntryId(null);
  };

  const handlePasteClipboard = async () => {
    try {
      const txt = await navigator.clipboard.readText();
      if (txt.trim()) {
        setRawJsonInput(txt);
        runParse(txt);
      }
    } catch {
      // Clipboard read denied by browser; user can paste directly into textarea.
    }
  };

  const handleConfirmApply = () => {
    if (!parsePreview) return;
    const finalAssignments: CategorizedAssignmentPreview[] = [];

    for (const item of parsePreview.categorizedItems) {
      if (!acceptedCatMap[item.entry.id]) continue;
      const rawEdited = (editedPathMap[item.entry.id] || '').trim();
      const splitPaths = rawEdited
        .split(';')
        .map((s) => s.trim())
        .filter(Boolean);
      const resolved =
        splitPaths.length === 0
          ? item.resolvedPaths
          : VocabularyCategorizationEngine.resolveFolderPathsPreview(
              splitPaths,
              language,
              folders,
              subcatBatch?.parentNode || null
            );
      if (resolved.length > 0) {
        finalAssignments.push({
          ...item,
          resolvedPaths: resolved,
          moveFromParent: moveFromParentMap[item.entry.id] ?? item.moveFromParent,
        });
      }
    }

    const finalDiscards: UncategorizableDecisionPreview[] = [];
    for (const item of parsePreview.discardedItems) {
      const rescuePath = (rescuePathMap[item.entry.id] || '').trim();
      if (rescuePath) {
        const resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
          [rescuePath],
          language,
          folders,
          subcatBatch?.parentNode || null
        );
        if (resolved.length > 0) {
          finalAssignments.push({
            entry: item.entry,
            resolvedPaths: resolved,
            categoryLabel: '',
            domain: '',
            reason: '',
            moveFromParent: isSubcategorizeMode,
            matchSource: 'manual-rescue',
          });
          continue;
        }
      }
      if (acceptedDiscardMap[item.entry.id]) {
        finalDiscards.push(item);
      }
    }

    const outcome = onApplyPlan({
      language,
      acceptedAssignments: finalAssignments,
      acceptedDiscards: finalDiscards,
      subcategorizeParentFolderId: subcategorizeParentFolderId || null,
    });
    setLastOutcome(outcome);
  };

  const batchSizeOptions = Array.from(
    new Set([20, DEFAULT_CATEGORIZATION_BATCH_SIZE, ...ALLOWED_CATEGORIZATION_BATCH_SIZES])
  ).sort((a, b) => a - b);

  return (
    <div className="fixed inset-0 z-50 bg-black/55 flex items-center justify-center p-2 sm:p-4">
      <div
        className="w-full max-w-3xl max-h-[92dvh] rounded-2xl border flex flex-col overflow-hidden shadow-2xl"
        style={{ backgroundColor: colors.bg, borderColor: colors.border }}
      >
        {/* Header */}
        <div
          className="px-4 py-3 border-b flex items-center justify-between gap-3"
          style={{ backgroundColor: colors.surface, borderColor: colors.border }}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <button
              type="button"
              onClick={() => {
                if (wizardStep === 'REVIEW' && activeTab === 'ORGANIZER') setWizardStep('PROMPT');
                else onClose();
              }}
              className="p-2 rounded-lg border min-w-[40px] min-h-[40px] flex items-center justify-center"
              style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
              aria-label="Back"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div className="min-w-0">
              <h3 className="text-sm sm:text-base font-black truncate" style={{ color: colors.inkBold }}>
                {subcatBatch
                  ? `AI Sub-categorize • ${subcatBatch.parentNode.folder.name}`
                  : `${language} • AI Topic Organizer`}
              </h3>
              <p className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                {subcatBatch
                  ? `Parent: ${subcatBatch.parentNode.breadcrumbDisplay} • ${subcatBatch.totalCandidateWords} candidate(s)`
                  : `${generalBatch?.stats.categorizedWords ?? 0}/${generalBatch?.stats.totalUniqueWords ?? 0} categorized • ${generalBatch?.stats.remainingEligibleWords ?? 0} queued`}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="p-2 rounded-lg border min-w-[40px] min-h-[40px] flex items-center justify-center"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
            aria-label="Close organizer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Mode Tabs */}
        {!isSubcategorizeMode && (
          <div
            className="px-4 py-2 border-b grid grid-cols-2 gap-2"
            style={{ backgroundColor: colors.surface, borderColor: colors.borderLight }}
          >
            <button
              type="button"
              onClick={() => setActiveTab('ORGANIZER')}
              className="py-2 px-3 rounded-lg border text-xs font-bold"
              style={
                activeTab === 'ORGANIZER'
                  ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                  : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }
              }
            >
              AI Organizer
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('DISCARDED')}
              className="py-2 px-3 rounded-lg border text-xs font-bold"
              style={
                activeTab === 'DISCARDED'
                  ? { backgroundColor: colors.amberLight, borderColor: colors.amber, color: colors.amber }
                  : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }
              }
            >
              Discarded ({languageExclusions.length})
            </button>
          </div>
        )}

        {/* Modal Body */}
        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          {activeTab === 'DISCARDED' && !isSubcategorizeMode ? (
            <div className="space-y-4">
              <div
                className="p-3.5 rounded-xl border space-y-1.5"
                style={{ backgroundColor: colors.amberLight, borderColor: colors.amber }}
              >
                <div className="flex items-center gap-2 text-xs font-black" style={{ color: colors.inkBold }}>
                  <Lock className="w-4 h-4" style={{ color: colors.amber }} />
                  <span>Discard Exclusion Lock ({languageExclusions.length})</span>
                </div>
                <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
                  These {language} words were marked uncategorizable and are automatically skipped by future AI categorization prompts.
                  Your A1–C2 proficiency decks, SM-2 SRS history, and UTC Word of the Day remain completely untouched. To recheck any word,
                  you must grant explicit session permission below.
                </p>
                {approvedRecheckEntryIds.size > 0 && (
                  <p className="text-xs font-bold" style={{ color: colors.tealDark }}>
                    Session unlock active for {approvedRecheckEntryIds.size} word(s) — included in the next AI Organizer batch.
                  </p>
                )}
              </div>

              {languageExclusions.length === 0 ? (
                <div
                  className="p-8 rounded-xl border text-center text-xs"
                  style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.muted }}
                >
                  No discarded {language} words are locked.
                </div>
              ) : (
                <>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          const allSelected = languageExclusions.every((ex) => selectedExclusionIds[ex.id]);
                          const next: Record<string, boolean> = {};
                          for (const ex of languageExclusions) next[ex.id] = !allSelected;
                          setSelectedExclusionIds(next);
                        }}
                        className="px-3 py-1.5 rounded-lg border text-xs font-bold"
                        style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }}
                      >
                        {languageExclusions.every((ex) => selectedExclusionIds[ex.id])
                          ? 'Deselect All'
                          : `Select All (${languageExclusions.length})`}
                      </button>
                      <button
                        type="button"
                        onClick={() => setShowClearAllConfirm(true)}
                        className="px-3 py-1.5 rounded-lg border text-xs font-bold"
                        style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.red }}
                      >
                        Unlock All
                      </button>
                    </div>

                    <button
                      type="button"
                      disabled={selectedRecheckEntryIds.size === 0}
                      onClick={() => setShowRecheckPermissionGate(true)}
                      className="flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-bold text-white disabled:opacity-45"
                      style={{ backgroundColor: colors.amber }}
                    >
                      <ShieldCheck className="w-4 h-4" />
                      Recheck Selected ({selectedRecheckEntryIds.size})
                    </button>
                  </div>

                  <div className="space-y-2">
                    {languageExclusions.map((ex) => {
                      const checked = Boolean(selectedExclusionIds[ex.id]);
                      return (
                        <div
                          key={ex.id}
                          className="p-3 rounded-xl border flex items-center justify-between gap-3"
                          style={{
                            backgroundColor: checked ? colors.amberLight : colors.surface,
                            borderColor: checked ? colors.amber : colors.borderLight,
                          }}
                        >
                          <label className="flex items-start gap-2.5 flex-1 min-w-0 cursor-pointer">
                            <input
                              type="checkbox"
                              checked={checked}
                              onChange={(e) =>
                                setSelectedExclusionIds((prev) => ({
                                  ...prev,
                                  [ex.id]: e.target.checked,
                                }))
                              }
                              className="mt-1"
                            />
                            <div className="min-w-0 flex-1">
                              <div className="flex items-center gap-2 flex-wrap">
                                <span className="text-sm font-bold" style={{ color: colors.inkBold }}>
                                  {ex.word}
                                </span>
                                {ex.recheckCount > 0 && (
                                  <span
                                    className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                    style={{ backgroundColor: colors.surfaceVariant, color: colors.muted }}
                                  >
                                    Rechecked {ex.recheckCount}x
                                  </span>
                                )}
                              </div>
                              {ex.reason && (
                                <p className="text-xs mt-0.5" style={{ color: colors.muted }}>
                                  {ex.reason}
                                </p>
                              )}
                            </div>
                          </label>
                          <button
                            type="button"
                            onClick={() => onRemoveExclusion(ex.id)}
                            className="p-2 rounded-lg border"
                            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }}
                            title={`Unlock ${ex.word}`}
                            aria-label={`Unlock ${ex.word}`}
                          >
                            <Unlock className="w-4 h-4" />
                          </button>
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </div>
          ) : (
            <>
              {/* Wizard Stepper */}
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => setWizardStep('PROMPT')}
                  className="py-2 px-3 rounded-lg border text-xs font-bold"
                  style={
                    wizardStep === 'PROMPT'
                      ? { backgroundColor: colors.primaryButtonBg, borderColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                      : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }
                  }
                >
                  1. Batch &amp; Copy Prompt
                </button>
                <button
                  type="button"
                  onClick={() => setWizardStep('REVIEW')}
                  className="py-2 px-3 rounded-lg border text-xs font-bold"
                  style={
                    wizardStep === 'REVIEW'
                      ? { backgroundColor: colors.primaryButtonBg, borderColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                      : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }
                  }
                >
                  2. Paste &amp; Review Diff
                </button>
              </div>

              {wizardStep === 'PROMPT' ? (
                <div className="space-y-3">
                  <div
                    className="p-4 rounded-xl border space-y-3"
                    style={{ backgroundColor: colors.surface, borderColor: colors.border }}
                  >
                    <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      Batch Size
                    </div>
                    <div className="es-scroll-row min-w-0 max-w-full gap-2">
                      {batchSizeOptions.map((sz) => (
                        <button
                          key={sz}
                          type="button"
                          onClick={() => setBatchSize(sz)}
                          className="px-3 py-2 rounded-lg border text-xs font-bold"
                          style={
                            batchSize === sz
                              ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                              : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }
                          }
                        >
                          {sz === DEFAULT_CATEGORIZATION_BATCH_SIZE ? `${sz} (Default)` : `${sz} words`}
                        </button>
                      ))}
                    </div>

                    {isSubcategorizeMode ? (
                      <label className="flex items-center justify-between gap-3 pt-1 cursor-pointer">
                        <div>
                          <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                            Include existing child sub-folder words
                          </div>
                          {subcatBatch?.autoExpandedSubtree && (
                            <div className="text-[0.6875rem]" style={{ color: colors.amber }}>
                              No direct words here — automatically sampling subtree words.
                            </div>
                          )}
                        </div>
                        <input
                          type="checkbox"
                          checked={includeChildWords || Boolean(subcatBatch?.autoExpandedSubtree)}
                          onChange={(e) => setIncludeChildWords(e.target.checked)}
                        />
                      </label>
                    ) : (
                      generalBatch && (
                        <p className="text-xs" style={{ color: colors.muted }}>
                          Queue: {batchEntries.length} in this batch • {generalBatch.stats.remainingEligibleWords} eligible remaining • {generalBatch.skippedExcludedCount} locked discarded skipped
                        </p>
                      )
                    )}

                    {(generalBatch?.approvedRecheckUsedIds.size ?? 0) > 0 && (
                      <div
                        className="p-2.5 rounded-lg border text-xs font-bold"
                        style={{ backgroundColor: colors.amberLight, borderColor: colors.amber, color: colors.inkBold }}
                      >
                        Single-use permission active: {generalBatch!.approvedRecheckUsedIds.size} previously discarded word(s) included first in this batch.
                      </div>
                    )}
                  </div>

                  {batchEntries.length === 0 ? (
                    <div
                      className="p-6 rounded-xl border text-center text-xs"
                      style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.muted }}
                    >
                      {(generalBatch?.skippedExcludedCount ?? 0) > 0
                        ? `All eligible ${language} words are categorized! ${generalBatch!.skippedExcludedCount} word(s) remain locked in Discarded Words.`
                        : `No uncategorized ${language} words queued for this batch.`}
                    </div>
                  ) : (
                    <>
                      <div
                        className="p-4 rounded-xl border space-y-2"
                        style={{ backgroundColor: colors.surface, borderColor: colors.border }}
                      >
                        <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                          Batch Preview ({batchEntries.length} words •{' '}
                          {subcatBatch
                            ? `${subcatBatch.existingChildFolders.length} child folders`
                            : `${folderTree.allNodesOrdered.length} existing folders`}{' '}
                          injected)
                        </div>
                        <p className="text-xs leading-relaxed" style={{ color: colors.muted }}>
                          {batchEntries.map((e) => e.word).join(', ')}
                        </p>
                      </div>

                      {promptCopied && (
                        <div
                          className="p-3 rounded-xl border flex items-center gap-2 text-xs font-bold"
                          style={{ backgroundColor: colors.greenLight, borderColor: colors.green, color: colors.greenDark }}
                        >
                          <Check className="w-4 h-4 flex-shrink-0" />
                          <span>Prompt copied! Paste it into your AI assistant, then proceed to Step 2 and paste the JSON response.</span>
                        </div>
                      )}

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={handleCopyPrompt}
                          className="flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl text-xs font-bold min-h-[46px]"
                          style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                        >
                          <Copy className="w-4 h-4" />
                          Copy Prompt ({batchEntries.length} Words)
                        </button>
                        <button
                          type="button"
                          onClick={() => setWizardStep('REVIEW')}
                          className="py-2.5 px-4 rounded-xl border text-xs font-bold min-h-[46px]"
                          style={{ backgroundColor: colors.surface, borderColor: colors.teal, color: colors.tealDark }}
                        >
                          Next: Paste AI JSON →
                        </button>
                      </div>
                    </>
                  )}
                </div>
              ) : (
                <div className="space-y-3">
                  {lastOutcome && (
                    <div
                      className="p-3.5 rounded-xl border space-y-2"
                      style={{ backgroundColor: colors.greenLight, borderColor: colors.green }}
                    >
                      <div className="flex items-center gap-2 text-sm font-black" style={{ color: colors.inkBold }}>
                        <CheckCircle2 className="w-4 h-4" style={{ color: colors.greenDark }} />
                        <span>Categorization Applied!</span>
                      </div>
                      <p className="text-xs" style={{ color: colors.ink }}>
                        {lastOutcome.categorizedWordsCount} word(s) organized • {lastOutcome.foldersCreatedCount} new folder(s) • {lastOutcome.discardedWordsCount} locked as discarded
                        {lastOutcome.movedFromParentCount > 0 ? ` • ${lastOutcome.movedFromParentCount} moved to child branch` : ''}
                      </p>
                      {(generalBatch?.stats.remainingEligibleWords ?? 0) > 0 && (
                        <button
                          type="button"
                          onClick={() => {
                            setRawJsonInput('');
                            setParsePreview(null);
                            setLastOutcome(null);
                            setPromptCopied(false);
                            setWizardStep('PROMPT');
                          }}
                          className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-bold"
                          style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                        >
                          <Sparkles className="w-3.5 h-3.5" />
                          Continue Next Batch ({generalBatch!.stats.remainingEligibleWords} remaining)
                        </button>
                      )}
                    </div>
                  )}

                  <div
                    className="p-3.5 rounded-xl border space-y-2"
                    style={{ backgroundColor: colors.surface, borderColor: colors.border }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold" style={{ color: colors.inkBold }}>
                        Paste AI JSON Response
                      </span>
                      <button
                        type="button"
                        onClick={handlePasteClipboard}
                        className="flex items-center gap-1 px-2.5 py-1 rounded-lg border text-xs font-bold"
                        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.tealDark }}
                      >
                        <ClipboardPaste className="w-3.5 h-3.5" />
                        Paste Clipboard
                      </button>
                    </div>
                    <textarea
                      value={rawJsonInput}
                      onChange={(e) => setRawJsonInput(e.target.value)}
                      rows={5}
                      placeholder="Paste the JSON output returned by your AI assistant..."
                      className="w-full p-2.5 rounded-xl border text-xs font-mono"
                      style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
                    />
                    <button
                      type="button"
                      disabled={!rawJsonInput.trim()}
                      onClick={() => runParse(rawJsonInput)}
                      className="w-full py-2.5 rounded-xl text-xs font-bold disabled:opacity-45"
                      style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                    >
                      Parse &amp; Preview Diff
                    </button>
                  </div>

                  {parsePreview && (
                    <div className="space-y-3">
                      {parsePreview.warnings.length > 0 && (
                        <div
                          className="p-3 rounded-xl border flex items-start gap-2 text-xs"
                          style={{ backgroundColor: colors.amberLight, borderColor: colors.amber, color: colors.inkBold }}
                        >
                          <AlertTriangle className="w-4 h-4 flex-shrink-0 mt-0.5" style={{ color: colors.amber }} />
                          <div className="space-y-0.5">
                            {parsePreview.warnings.map((w, i) => (
                              <div key={i}>{w}</div>
                            ))}
                          </div>
                        </div>
                      )}

                      {parsePreview.categorizedItems.length > 0 && (
                        <div className="space-y-2">
                          <div className="text-[0.6875rem] font-black uppercase tracking-wider" style={{ color: colors.muted }}>
                            Categorized Assignments ({parsePreview.categorizedItems.length})
                          </div>
                          {parsePreview.categorizedItems.map((item) => {
                            const checked = Boolean(acceptedCatMap[item.entry.id]);
                            const isEditing = editingEntryId === item.entry.id;
                            const moveFromParent = moveFromParentMap[item.entry.id] ?? item.moveFromParent;
                            return (
                              <div
                                key={item.entry.id}
                                className="p-3 rounded-xl border space-y-2"
                                style={{
                                  backgroundColor: colors.surface,
                                  borderColor: checked ? colors.teal : colors.borderLight,
                                }}
                              >
                                <div className="flex items-start justify-between gap-2">
                                  <label className="flex items-start gap-2.5 flex-1 min-w-0 cursor-pointer">
                                    <input
                                      type="checkbox"
                                      checked={checked}
                                      onChange={(e) =>
                                        setAcceptedCatMap((prev) => ({
                                          ...prev,
                                          [item.entry.id]: e.target.checked,
                                        }))
                                      }
                                      className="mt-1"
                                    />
                                    <div className="min-w-0 flex-1">
                                      <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                                        {item.entry.word}
                                      </div>
                                      <div className="flex items-center gap-1.5 text-xs font-semibold flex-wrap" style={{ color: colors.tealDark }}>
                                        <Folder className="w-3.5 h-3.5 flex-shrink-0" />
                                        <span>{editedPathMap[item.entry.id] || ''}</span>
                                      </div>
                                      <div className="flex items-center gap-1.5 flex-wrap mt-1">
                                        {item.resolvedPaths.map((rp, idx) => (
                                          <span
                                            key={idx}
                                            className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                            style={
                                              rp.willCreateNew
                                                ? { backgroundColor: colors.tealLight, color: colors.tealDark }
                                                : { backgroundColor: colors.greenLight, color: colors.greenDark }
                                            }
                                          >
                                            {rp.willCreateNew ? 'NEW BRANCH' : 'EXISTING'}
                                          </span>
                                        ))}
                                        {item.categoryLabel && (
                                          <span
                                            className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                            style={{ backgroundColor: colors.surfaceVariant, color: colors.inkBold }}
                                          >
                                            {item.categoryLabel}
                                          </span>
                                        )}
                                      </div>
                                    </div>
                                  </label>

                                  <button
                                    type="button"
                                    onClick={() =>
                                      setEditingEntryId((cur) => (cur === item.entry.id ? null : item.entry.id))
                                    }
                                    className="p-2 rounded-lg border"
                                    style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.ink }}
                                    title="Edit folder path"
                                    aria-label={`Edit folder path for ${item.entry.word}`}
                                  >
                                    <Edit3 className="w-3.5 h-3.5" />
                                  </button>
                                </div>

                                {isEditing && (
                                  <input
                                    type="text"
                                    value={editedPathMap[item.entry.id] || ''}
                                    onChange={(e) =>
                                      setEditedPathMap((prev) => ({
                                        ...prev,
                                        [item.entry.id]: e.target.value,
                                      }))
                                    }
                                    placeholder="Folder path(s), separate multiple with ';'"
                                    className="w-full px-3 py-1.5 rounded-lg border text-xs"
                                    style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
                                  />
                                )}

                                {isSubcategorizeMode && subcatBatch && (
                                  <label className="flex items-center gap-2 text-xs cursor-pointer" style={{ color: colors.muted }}>
                                    <input
                                      type="checkbox"
                                      checked={moveFromParent}
                                      onChange={(e) =>
                                        setMoveFromParentMap((prev) => ({
                                          ...prev,
                                          [item.entry.id]: e.target.checked,
                                        }))
                                      }
                                    />
                                    <span>
                                      Move out of direct “{subcatBatch.parentNode.folder.name}” folder (keeps parent cumulative total)
                                    </span>
                                  </label>
                                )}
                              </div>
                            );
                          })}
                        </div>
                      )}

                      {parsePreview.discardedItems.length > 0 && (
                        <div className="space-y-2">
                          <div className="text-[0.6875rem] font-black uppercase tracking-wider" style={{ color: colors.amber }}>
                            Uncategorizable / Discard Lock ({parsePreview.discardedItems.length})
                          </div>
                          {parsePreview.discardedItems.map((item) => {
                            const rescueVal = rescuePathMap[item.entry.id] || '';
                            const lockChecked = Boolean(acceptedDiscardMap[item.entry.id]) && !rescueVal.trim();
                            return (
                              <div
                                key={item.entry.id}
                                className="p-3 rounded-xl border space-y-2"
                                style={{ backgroundColor: colors.amberLight, borderColor: colors.amber }}
                              >
                                <label className="flex items-start gap-2.5 cursor-pointer">
                                  <input
                                    type="checkbox"
                                    checked={lockChecked}
                                    onChange={(e) =>
                                      setAcceptedDiscardMap((prev) => ({
                                        ...prev,
                                        [item.entry.id]: e.target.checked,
                                      }))
                                    }
                                    className="mt-1"
                                  />
                                  <div className="flex-1 min-w-0">
                                    <div className="text-sm font-bold" style={{ color: colors.inkBold }}>
                                      {item.entry.word}
                                    </div>
                                    <p className="text-xs" style={{ color: colors.ink }}>
                                      {item.reason}
                                    </p>
                                  </div>
                                </label>
                                <input
                                  type="text"
                                  value={rescueVal}
                                  onChange={(e) =>
                                    setRescuePathMap((prev) => ({
                                      ...prev,
                                      [item.entry.id]: e.target.value,
                                    }))
                                  }
                                  placeholder="Optional: override & assign folder path instead of discarding"
                                  className="w-full px-3 py-1.5 rounded-lg border text-xs"
                                  style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
                                />
                              </div>
                            );
                          })}
                        </div>
                      )}

                      {(parsePreview.categorizedItems.length > 0 || parsePreview.discardedItems.length > 0) && (
                        <button
                          type="button"
                          onClick={handleConfirmApply}
                          className="w-full flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-black min-h-[48px]"
                          style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                        >
                          <Check className="w-4 h-4" />
                          Confirm &amp; Apply Topic Organization
                        </button>
                      )}
                    </div>
                  )}
                </div>
              )}
            </>
          )}
        </div>
      </div>

      {/* Explicit 2-Step Recheck Permission Dialog */}
      {showRecheckPermissionGate && (
        <div className="fixed inset-0 z-[60] bg-black/60 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.amber }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Explicit Recheck Permission Required
            </h4>
            <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
              You previously locked <strong>{selectedRecheckEntryIds.size}</strong> discarded word(s) so AI categorization prompts would skip them.
            </p>
            <p className="text-xs leading-relaxed" style={{ color: colors.muted }}>
              Do you explicitly grant one-time permission to include these words in the next AI categorization prompt? Once processed, they will either join a topic folder or re-lock automatically.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowRecheckPermissionGate(false)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
              >
                Keep Locked
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowRecheckPermissionGate(false);
                  onUnlockRecheck(selectedRecheckEntryIds);
                  setActiveTab('ORGANIZER');
                  setWizardStep('PROMPT');
                  setPromptCopied(false);
                  setParsePreview(null);
                  setLastOutcome(null);
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold text-white"
                style={{ backgroundColor: colors.amber }}
              >
                Grant Recheck Permission
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Unlock All Confirmation */}
      {showClearAllConfirm && (
        <div className="fixed inset-0 z-[60] bg-black/60 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Unlock All Discarded {language} Words?
            </h4>
            <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
              All {languageExclusions.length} discard lock(s) for {language} will be removed so those words re-enter the standard categorization queue.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowClearAllConfirm(false)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowClearAllConfirm(false);
                  onClearAllLanguageExclusions();
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold text-white"
                style={{ backgroundColor: colors.red }}
              >
                Unlock All
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
