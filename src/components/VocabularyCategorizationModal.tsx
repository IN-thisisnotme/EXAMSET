import React, { useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  CheckCircle2,
  ClipboardPaste,
  Copy,
  Edit3,
  Folder,
  Hash,
  Layers,
  Lock,
  ShieldCheck,
  Sparkles,
  Unlock,
  X,
} from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';
import type {
  FlashcardSrsState,
  VocabularyCategorizationExclusion,
  VocabularyDeck,
  VocabularyEntryFolderLink,
  VocabularyFolder,
} from '../types/phase4';
import { normalizeWordKey } from '../utils/vocabularyKeyUtils';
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
  }) => Promise<CategorizationApplyOutcome | null> | CategorizationApplyOutcome | null;
  onRemoveExclusion: (exclusionId: string) => void;
  onClearAllLanguageExclusions: () => void;
  onConsolidateMicroFolders?: () => Promise<unknown> | void;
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
  onConsolidateMicroFolders,
}) => {
  const { colors, tokens } = useTheme();
  const isSubcategorizeMode = Boolean(subcategorizeParentFolderId);

  const [activeTab, setActiveTab] = useState<'ORGANIZER' | 'DISCARDED'>(
    isSubcategorizeMode ? 'ORGANIZER' : initialTab
  );
  const [wizardStep, setWizardStep] = useState<'PROMPT' | 'REVIEW' | 'DONE'>('PROMPT');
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

  // Explicit confirmation states
  const [selectedExclusionIds, setSelectedExclusionIds] = useState<Record<string, boolean>>({});
  const [showRecheckPermissionGate, setShowRecheckPermissionGate] = useState<boolean>(false);
  const [showClearAllConfirm, setShowClearAllConfirm] = useState<boolean>(false);
  const [pendingUnlockExclusion, setPendingUnlockExclusion] =
    useState<VocabularyCategorizationExclusion | null>(null);
  const [showConsolidateConfirm, setShowConsolidateConfirm] = useState<boolean>(false);
  const [isApplying, setIsApplying] = useState<boolean>(false);
  const isApplyingRef = useRef<boolean>(false);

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

  const consolidationPreview = useMemo(
    () =>
      VocabularyCategorizationEngine.previewMicroFolderConsolidation(
        language,
        languageDecks,
        folders,
        links
      ),
    [language, languageDecks, folders, links]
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

  const clearReviewState = () => {
    setRawJsonInput('');
    setParsePreview(null);
    setAcceptedCatMap({});
    setEditedPathMap({});
    setMoveFromParentMap({});
    setAcceptedDiscardMap({});
    setRescuePathMap({});
    setEditingEntryId(null);
  };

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

  const handleConfirmApply = async () => {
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
            tags: [],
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

    if (isApplyingRef.current) return;
    isApplyingRef.current = true;
    setIsApplying(true);
    try {
      const outcome = await Promise.resolve(
        onApplyPlan({
          language,
          acceptedAssignments: finalAssignments,
          acceptedDiscards: finalDiscards,
          subcategorizeParentFolderId: subcategorizeParentFolderId || null,
        })
      );
      if (outcome) {
        setLastOutcome(outcome);
        clearReviewState();
        setPromptCopied(false);
        setWizardStep('DONE');
      }
    } finally {
      isApplyingRef.current = false;
      setIsApplying(false);
    }
  };

  const batchSizeOptions = Array.from(
    new Set([20, DEFAULT_CATEGORIZATION_BATCH_SIZE, ...ALLOWED_CATEGORIZATION_BATCH_SIZES])
  ).sort((a, b) => a - b);

  const selectedAssignedCount = parsePreview
    ? parsePreview.categorizedItems.filter((item) => acceptedCatMap[item.entry.id]).length
    : 0;
  const selectedDiscardCount = parsePreview
    ? parsePreview.discardedItems.filter((item) => {
        const rescueVal = (rescuePathMap[item.entry.id] || '').trim();
        return Boolean(rescueVal || acceptedDiscardMap[item.entry.id]);
      }).length
    : 0;

  const totalUniqueWords = generalBatch?.stats.totalUniqueWords ?? 0;
  const categorizedWords = generalBatch?.stats.categorizedWords ?? 0;
  const remainingEligibleWords = isSubcategorizeMode ? 0 : (generalBatch?.stats.remainingEligibleWords ?? 0);
  const progressPct = totalUniqueWords > 0 ? Math.min(100, Math.round((categorizedWords / totalUniqueWords) * 100)) : 0;
  const allEligibleDone = !isSubcategorizeMode && batchEntries.length === 0 && totalUniqueWords > 0;

  return (
    <div className="fixed inset-0 z-50 bg-black/55 flex items-center justify-center p-2 sm:p-4">
      <div
        className="w-full max-w-3xl max-h-[92dvh] border flex flex-col overflow-hidden shadow-2xl"
        style={{
          backgroundColor: colors.bg,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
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
              className="p-2 border min-w-[44px] min-h-[44px] flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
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
                  : `${categorizedWords}/${totalUniqueWords} categorized • ${remainingEligibleWords} queued`}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="p-2 border min-w-[44px] min-h-[44px] flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
            aria-label="Close organizer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Mode Tabs */}
        {!isSubcategorizeMode && (
          <div
            className="px-4 py-2 border-b es-adaptive-cols-2"
            style={{ backgroundColor: colors.surface, borderColor: colors.borderLight }}
          >
            <button
              type="button"
              onClick={() => setActiveTab('ORGANIZER')}
              className="py-2 px-3 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.controlRadiusPx}px`,
                ...(activeTab === 'ORGANIZER'
                  ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                  : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }),
              }}
            >
              AI Organizer
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('DISCARDED')}
              className="py-2 px-3 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.controlRadiusPx}px`,
                ...(activeTab === 'DISCARDED'
                  ? { backgroundColor: colors.badgeWarningBg, borderColor: colors.amber, color: colors.badgeWarningText }
                  : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }),
              }}
            >
              Discarded ({languageExclusions.length})
            </button>
          </div>
        )}

        {/* Modal Body */}
        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          {activeTab === 'DISCARDED' && !isSubcategorizeMode ? (
            <div className="space-y-4">
              {/* [DEPRECATED 2026-12-01] Reason: Replaced amberLight/amber banner colors with high-contrast badgeWarningBg/badgeWarningText. Restore if: theme token mapping reverts. */}
              <div
                className="p-3.5 rounded-xl border space-y-1.5"
                style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber }}
              >
                <div className="flex items-center gap-2 text-xs font-black" style={{ color: colors.inkBold }}>
                  <Lock className="w-4 h-4" style={{ color: colors.badgeWarningText }} />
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
                        className="px-3 py-1.5 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          backgroundColor: colors.surface,
                          borderColor: colors.border,
                          color: colors.tealDark,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        {languageExclusions.every((ex) => selectedExclusionIds[ex.id])
                          ? 'Deselect All'
                          : `Select All (${languageExclusions.length})`}
                      </button>
                      <button
                        type="button"
                        onClick={() => setShowClearAllConfirm(true)}
                        className="px-3 py-1.5 border text-xs font-bold min-h-[44px] focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          backgroundColor: colors.badgeDangerBg,
                          borderColor: colors.red,
                          color: colors.badgeDangerText,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        Unlock All
                      </button>
                    </div>

                    <button
                      type="button"
                      disabled={selectedRecheckEntryIds.size === 0}
                      onClick={() => setShowRecheckPermissionGate(true)}
                      className="flex items-center gap-1.5 px-3.5 py-2 border text-xs font-bold min-h-[44px] disabled:opacity-45 focus-visible:outline-none focus-visible:ring-2"
                      style={{
                        backgroundColor: colors.badgeWarningBg,
                        borderColor: colors.amber,
                        color: colors.badgeWarningText,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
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
                          className="p-3 border flex items-center justify-between gap-3"
                          style={{
                            ...resolveCardSurfaceCss(colors, tokens, {
                              selected: checked,
                              highlightColor: colors.amber,
                            }),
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
                                    className="px-1.5 py-0.5 text-[0.625rem] font-bold"
                                    style={{
                                      backgroundColor: colors.surfaceVariant,
                                      color: colors.muted,
                                      borderRadius: `${tokens.pillRadiusPx}px`,
                                    }}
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
                            onClick={() => setPendingUnlockExclusion(ex)}
                            className="min-w-[44px] min-h-[44px] flex items-center justify-center border"
                            style={{
                              backgroundColor: colors.surface,
                              borderColor: colors.border,
                              color: colors.tealDark,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                            }}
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
              {/* 3-Step Guided Wizard Stepper (wraps cleanly across viewport widths & font sizes) */}
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    { key: 'PROMPT', label: '1. Prompt' },
                    { key: 'REVIEW', label: '2. Review Diff' },
                    // [DEPRECATED 2026-12-01] Reason: Showing "3. Applied ✓" before applying suggested premature completion. Restore if: static label is desired.
                    // { key: 'DONE', label: '3. Applied ✓' },
                    { key: 'DONE', label: lastOutcome ? '3. Applied ✓' : '3. Summary' },
                  ] as const
                ).map((step) => {
                  const active = wizardStep === step.key;
                  const completed =
                    (step.key === 'PROMPT' && (wizardStep === 'REVIEW' || wizardStep === 'DONE')) ||
                    (step.key === 'REVIEW' && wizardStep === 'DONE') ||
                    (step.key === 'DONE' && Boolean(lastOutcome));
                  const disabled = step.key === 'DONE' && !lastOutcome;
                  return (
                    <button
                      key={step.key}
                      type="button"
                      disabled={disabled}
                      onClick={() => {
                        if (!disabled) setWizardStep(step.key);
                      }}
                      className="flex-1 min-w-[116px] min-h-[44px] py-2 px-3 border text-xs font-bold disabled:opacity-50"
                      style={{
                        borderRadius: `${tokens.controlRadiusPx}px`,
                        ...(active && step.key === 'DONE'
                          ? { backgroundColor: colors.badgeSuccessBg, borderColor: colors.green, color: colors.badgeSuccessText }
                          : active
                            ? { backgroundColor: colors.primaryButtonBg, borderColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                            : completed
                              ? { backgroundColor: colors.badgeSuccessBg, borderColor: colors.green, color: colors.badgeSuccessText }
                              : { backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }),
                      }}
                    >
                      {step.label}
                    </button>
                  );
                })}
              </div>

              {wizardStep === 'PROMPT' && (
                <div className="space-y-3">
                  {!isSubcategorizeMode && generalBatch && (
                    <div
                      className="border space-y-2"
                      style={{
                        ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                        backgroundColor: allEligibleDone ? colors.badgeSuccessBg : colors.surface,
                        borderColor: allEligibleDone ? colors.green : colors.border,
                      }}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-black" style={{ color: colors.inkBold }}>
                          Broad Topic Progress ({language})
                        </span>
                        <span
                          className="px-2 py-0.5 text-[0.6875rem] font-black"
                          style={{
                            borderRadius: `${tokens.pillRadiusPx}px`,
                            ...(allEligibleDone
                              ? { backgroundColor: colors.surface, color: colors.badgeSuccessText }
                              : { backgroundColor: colors.tealLight, color: colors.tealDark }),
                          }}
                        >
                          {allEligibleDone ? '100% Categorized ✓' : `${progressPct}% (${categorizedWords}/${totalUniqueWords})`}
                        </span>
                      </div>
                      <div className="w-full h-2 rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
                        <div
                          className="h-full transition-all"
                          style={{
                            width: `${progressPct}%`,
                            backgroundColor: allEligibleDone ? colors.green : colors.teal,
                            transitionDuration: `${tokens.motionMs(240)}ms`,
                          }}
                        />
                      </div>
                      <p className="text-[0.6875rem]" style={{ color: allEligibleDone ? colors.badgeSuccessText : colors.muted }}>
                        2-level broad semantic topics (≥10 words per sub-folder) + multi-label #tags.
                      </p>
                    </div>
                  )}

                  <div
                    className="border space-y-3"
                    style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
                  >
                    <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
                      Batch Size
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {batchSizeOptions.map((sz) => (
                        <button
                          key={sz}
                          type="button"
                          onClick={() => setBatchSize(sz)}
                          className="px-3 py-2 min-h-[44px] border text-xs font-bold"
                          style={{
                            borderRadius: `${tokens.pillRadiusPx}px`,
                            ...(batchSize === sz
                              ? { backgroundColor: colors.primaryButtonBg, borderColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                              : { backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }),
                          }}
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
                          {/* [DEPRECATED 2026-12-01] Reason: Replaced raw amber text with high-contrast badgeWarningText. Restore if: theme token mapping reverts. */}
                          {subcatBatch?.autoExpandedSubtree && (
                            <div className="text-[0.6875rem] font-semibold" style={{ color: colors.badgeWarningText }}>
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
                        style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber, color: colors.badgeWarningText }}
                      >
                        Single-use permission active: {generalBatch!.approvedRecheckUsedIds.size} previously discarded word(s) included first in this batch.
                      </div>
                    )}
                  </div>

                  {batchEntries.length === 0 ? (
                    <div
                      className="p-5 rounded-xl border space-y-3"
                      style={{ backgroundColor: colors.surface, borderColor: colors.green }}
                    >
                      <div className="flex items-center gap-2 text-sm font-black" style={{ color: colors.inkBold }}>
                        <CheckCircle2 className="w-5 h-5" style={{ color: colors.green }} />
                        <span>All Eligible Words Organized</span>
                      </div>
                      <p className="text-xs leading-relaxed" style={{ color: colors.muted }}>
                        {(generalBatch?.skippedExcludedCount ?? 0) > 0
                          ? `All eligible ${language} words are categorized! ${generalBatch!.skippedExcludedCount} word(s) remain locked in Discarded Words.`
                          : `No uncategorized ${language} words queued for this batch.`}
                      </p>
                      {onConsolidateMicroFolders && consolidationPreview.totalFoldersToConsolidate > 0 && (
                        <button
                          type="button"
                          disabled={isApplying}
                          onClick={() => setShowConsolidateConfirm(true)}
                          className={`w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl border text-xs font-bold ${isApplying ? 'opacity-60 cursor-not-allowed' : ''}`}
                          style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber, color: colors.badgeWarningText }}
                        >
                          <Layers className="w-4 h-4" />
                          {isApplying
                            ? 'Consolidating…'
                            : `Consolidate ${consolidationPreview.totalFoldersToConsolidate} Micro-Folders (<10w) to #Tags`}
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={onClose}
                        className="w-full py-2.5 px-4 rounded-xl text-xs font-bold"
                        style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                      >
                        Done
                      </button>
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
                          style={{ backgroundColor: colors.badgeSuccessBg, borderColor: colors.green, color: colors.badgeSuccessText }}
                        >
                          <Check className="w-4 h-4 flex-shrink-0" />
                          <span>Prompt copied! Paste it into your AI assistant, then proceed to Step 2 and paste the JSON response.</span>
                        </div>
                      )}

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={handleCopyPrompt}
                          className="flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl text-xs font-bold min-h-[46px] focus-visible:outline-none focus-visible:ring-2"
                          style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                        >
                          <Copy className="w-4 h-4" />
                          Copy Prompt ({batchEntries.length} Words)
                        </button>
                        <button
                          type="button"
                          onClick={() => setWizardStep('REVIEW')}
                          className="py-2.5 px-4 rounded-xl border text-xs font-bold min-h-[46px] focus-visible:outline-none focus-visible:ring-2"
                          style={{ backgroundColor: colors.surface, borderColor: colors.teal, color: colors.tealDark }}
                        >
                          Next: Paste AI JSON →
                        </button>
                      </div>
                    </>
                  )}
                </div>
              )}

              {wizardStep === 'REVIEW' && (
                <div className="space-y-3">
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
                          style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber, color: colors.badgeWarningText }}
                        >
                          <AlertTriangle className="w-4 h-4 flex-shrink-0 mt-0.5" />
                          <div className="space-y-0.5">
                            {parsePreview.warnings.map((w, i) => (
                              <div key={i}>{w}</div>
                            ))}
                          </div>
                        </div>
                      )}

                      {parsePreview.categorizedItems.length > 0 && (
                        <div className="space-y-2">
                          <div className="flex items-center justify-between gap-2 flex-wrap">
                            <span className="text-[0.6875rem] font-black uppercase tracking-wider" style={{ color: colors.muted }}>
                              Assignments ({selectedAssignedCount}/{parsePreview.categorizedItems.length})
                            </span>
                            <div className="flex flex-wrap gap-1.5">
                              <button
                                type="button"
                                onClick={() => {
                                  const next: Record<string, boolean> = {};
                                  for (const item of parsePreview.categorizedItems) next[item.entry.id] = true;
                                  setAcceptedCatMap(next);
                                }}
                                className="px-2.5 py-1 rounded-lg border text-[0.6875rem] font-bold"
                                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }}
                              >
                                Select All
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  const next: Record<string, boolean> = {};
                                  for (const item of parsePreview.categorizedItems) next[item.entry.id] = false;
                                  setAcceptedCatMap(next);
                                }}
                                className="px-2.5 py-1 rounded-lg border text-[0.6875rem] font-bold"
                                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.muted }}
                              >
                                Deselect All
                              </button>
                            </div>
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
                                      <div className="flex flex-wrap gap-1.5 mt-1.5">
                                        {item.resolvedPaths.map((rp, idx) => (
                                          <span
                                            key={idx}
                                            className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                                            style={
                                              rp.willCreateNew
                                                ? { backgroundColor: colors.tealLight, color: colors.tealDark }
                                                : { backgroundColor: colors.badgeSuccessBg, color: colors.badgeSuccessText }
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
                                        {item.tags.map((tag) => (
                                          <span
                                            key={tag}
                                            className="inline-flex items-center gap-0.5 px-1.5 py-0.5 rounded border text-[0.625rem] font-bold"
                                            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }}
                                          >
                                            <Hash className="w-2.5 h-2.5" />
                                            <span>{tag}</span>
                                          </span>
                                        ))}
                                      </div>
                                    </div>
                                  </label>

                                  <button
                                    type="button"
                                    onClick={() =>
                                      setEditingEntryId((cur) => (cur === item.entry.id ? null : item.entry.id))
                                    }
                                    className="p-2 rounded-lg border min-w-[40px] min-h-[40px] flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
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
                          {/* [DEPRECATED 2026-12-01] Reason: Replaced amber/amberLight with high-contrast badgeWarningText/badgeWarningBg. Restore if: theme token mapping reverts. */}
                          <div className="text-[0.6875rem] font-black uppercase tracking-wider" style={{ color: colors.badgeWarningText }}>
                            Uncategorizable / Discard Lock ({parsePreview.discardedItems.length})
                          </div>
                          {parsePreview.discardedItems.map((item) => {
                            const rescueVal = rescuePathMap[item.entry.id] || '';
                            const lockChecked = Boolean(acceptedDiscardMap[item.entry.id]) && !rescueVal.trim();
                            return (
                              <div
                                key={item.entry.id}
                                className="p-3 rounded-xl border space-y-2"
                                style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber }}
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
                          disabled={isApplying}
                          onClick={() => void handleConfirmApply()}
                          className={`w-full flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-black min-h-[48px] ${isApplying ? 'opacity-60 cursor-not-allowed' : ''}`}
                          style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                        >
                          <Check className="w-4 h-4" />
                          {isApplying
                            ? 'Applying Plan…'
                            : `Confirm & Apply (${selectedAssignedCount} Assigned • ${selectedDiscardCount} Discarded)`}
                        </button>
                      )}
                    </div>
                  )}
                </div>
              )}

              {wizardStep === 'DONE' && (
                <div className="space-y-3">
                  <div
                    className="p-4 rounded-xl border space-y-3"
                    style={{ backgroundColor: colors.badgeSuccessBg, borderColor: colors.green }}
                  >
                    <div className="flex items-start gap-2.5">
                      <CheckCircle2 className="w-5 h-5 flex-shrink-0 mt-0.5" style={{ color: colors.badgeSuccessText }} />
                      <div>
                        <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                          Categorization Applied!
                        </div>
                        <p className="text-xs mt-0.5" style={{ color: colors.ink }}>
                          {remainingEligibleWords === 0 && !isSubcategorizeMode
                            ? `All eligible ${language} words are now organized.`
                            : `${language} topic hierarchy and #tags updated cleanly.`}
                        </p>
                      </div>
                    </div>

                    {lastOutcome && (
                      <div className="flex flex-wrap gap-2 text-xs font-bold">
                        <span className="px-2.5 py-1 rounded-lg" style={{ backgroundColor: colors.surface, color: colors.badgeSuccessText }}>
                          {lastOutcome.categorizedWordsCount} Organized
                        </span>
                        <span className="px-2.5 py-1 rounded-lg" style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}>
                          {lastOutcome.foldersCreatedCount} New Folders
                        </span>
                        <span className="px-2.5 py-1 rounded-lg" style={{ backgroundColor: colors.surface, color: colors.inkBold }}>
                          {lastOutcome.tagsAttachedCount} #Tags Attached
                        </span>
                        {lastOutcome.discardedWordsCount > 0 && (
                          <span className="px-2.5 py-1 rounded-lg" style={{ backgroundColor: colors.badgeWarningBg, color: colors.badgeWarningText }}>
                            {lastOutcome.discardedWordsCount} Discarded
                          </span>
                        )}
                        {lastOutcome.movedFromParentCount > 0 && (
                          <span className="px-2.5 py-1 rounded-lg" style={{ backgroundColor: colors.surface, color: colors.tealDark }}>
                            {lastOutcome.movedFromParentCount} Moved
                          </span>
                        )}
                      </div>
                    )}

                    {!isSubcategorizeMode && generalBatch && (
                      <div className="space-y-1.5 pt-1">
                        <div className="flex items-center justify-between text-[0.6875rem] font-bold">
                          <span style={{ color: colors.inkBold }}>
                            {categorizedWords} / {totalUniqueWords} categorized
                          </span>
                          <span style={{ color: remainingEligibleWords === 0 ? colors.badgeSuccessText : colors.tealDark }}>
                            {remainingEligibleWords === 0 ? '100% Complete ✓' : `${progressPct}%`}
                          </span>
                        </div>
                        <div className="w-full h-2 rounded-full overflow-hidden" style={{ backgroundColor: colors.surface }}>
                          <div
                            className="h-full transition-all"
                            style={{
                              width: `${progressPct}%`,
                              backgroundColor: remainingEligibleWords === 0 ? colors.green : colors.teal,
                            }}
                          />
                        </div>
                      </div>
                    )}
                  </div>

                  {onConsolidateMicroFolders && consolidationPreview.totalFoldersToConsolidate > 0 && (
                    <div
                      className="p-4 rounded-xl border space-y-2.5"
                      style={{ backgroundColor: colors.badgeWarningBg, borderColor: colors.amber }}
                    >
                      <div className="text-xs font-black" style={{ color: colors.inkBold }}>
                        {consolidationPreview.totalFoldersToConsolidate} Small Sub-Folder(s) Found (&lt;10 words)
                      </div>
                      <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
                        Merge sub-folders with fewer than {consolidationPreview.minWordsThreshold} words into their parent topic folder and keep their folder names as #tags on {consolidationPreview.totalWordsToRetag} word(s).
                      </p>
                      <button
                        type="button"
                        disabled={isApplying}
                        onClick={() => setShowConsolidateConfirm(true)}
                        className={`w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl border text-xs font-bold ${isApplying ? 'opacity-60 cursor-not-allowed' : ''}`}
                        style={{ backgroundColor: colors.surface, borderColor: colors.amber, color: colors.badgeWarningText }}
                      >
                        <Layers className="w-4 h-4" />
                        {isApplying ? 'Consolidating…' : 'Consolidate Micro-Folders (<10w)'}
                      </button>
                    </div>
                  )}

                  <div className="space-y-2">
                    {remainingEligibleWords > 0 && (
                      <button
                        type="button"
                        onClick={() => {
                          clearReviewState();
                          setLastOutcome(null);
                          setPromptCopied(false);
                          setWizardStep('PROMPT');
                        }}
                        className="w-full flex items-center justify-center gap-2 py-3 rounded-xl text-xs font-bold min-h-[48px]"
                        style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
                      >
                        <Sparkles className="w-4 h-4" />
                        Continue Next Batch ({remainingEligibleWords} remaining)
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={onClose}
                      className="w-full py-2.5 px-4 rounded-xl border text-xs font-bold min-h-[46px]"
                      style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
                    >
                      {remainingEligibleWords > 0 ? 'Finish for Now' : 'Done'}
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>

      {/* Explicit Single Exclusion Unlock Confirmation */}
      {pendingUnlockExclusion && (
        <div className="fixed inset-0 z-[60] bg-black/60 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md border p-5 space-y-4 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Unlock “{pendingUnlockExclusion.word}”?
            </h4>
            <p className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`} style={{ color: colors.ink }}>
              Removing the discard lock allows “{pendingUnlockExclusion.word}” to return to the regular {language} categorization queue.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingUnlockExclusion(null)}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Keep Locked
              </button>
              <button
                type="button"
                onClick={() => {
                  onRemoveExclusion(pendingUnlockExclusion.id);
                  setPendingUnlockExclusion(null);
                }}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.badgeWarningBg,
                  borderColor: colors.amber,
                  color: colors.badgeWarningText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Unlock Word
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Explicit Micro-Folder Consolidation Confirmation */}
      {showConsolidateConfirm && onConsolidateMicroFolders && (
        <div className="fixed inset-0 z-[60] bg-black/60 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md border p-5 space-y-4 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.amber,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Consolidate {consolidationPreview.totalFoldersToConsolidate} Small Sub-Folders?
            </h4>
            <p className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`} style={{ color: colors.ink }}>
              Sub-folders with fewer than {consolidationPreview.minWordsThreshold} words will merge into their parent Topic folder and convert their folder names into <strong>#tags</strong> on {consolidationPreview.totalWordsToRetag} word(s).
            </p>
            <p className="text-[0.6875rem] leading-relaxed" style={{ color: colors.muted }}>
              Preview:{' '}
              {consolidationPreview.items
                .slice(0, 4)
                .map((it) => `${it.folderName} (${it.wordCount}w → #${it.tagName})`)
                .join(', ')}
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                disabled={isApplying}
                onClick={() => setShowConsolidateConfirm(false)}
                className={`px-4 py-2 min-h-[44px] border text-xs font-bold ${isApplying ? 'opacity-60 cursor-not-allowed' : ''}`}
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={isApplying}
                onClick={() => {
                  if (isApplyingRef.current) return;
                  isApplyingRef.current = true;
                  setIsApplying(true);
                  void Promise.resolve(onConsolidateMicroFolders())
                    .finally(() => {
                      isApplyingRef.current = false;
                      setIsApplying(false);
                      setShowConsolidateConfirm(false);
                    });
                }}
                className={`px-4 py-2 min-h-[44px] text-xs font-bold ${isApplying ? 'opacity-60 cursor-not-allowed' : ''}`}
                style={{
                  backgroundColor: colors.primaryButtonBg,
                  color: colors.primaryButtonText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                {isApplying ? 'Consolidating…' : 'Consolidate to #Tags'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Explicit 2-Step Recheck Permission Dialog */}
      {showRecheckPermissionGate && (
        <div className="fixed inset-0 z-[60] bg-black/60 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md border p-5 space-y-4 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.amber,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Explicit Recheck Permission Required
            </h4>
            <p className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`} style={{ color: colors.ink }}>
              You previously locked <strong>{selectedRecheckEntryIds.size}</strong> discarded word(s) so AI categorization prompts would skip them.
            </p>
            <p className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`} style={{ color: colors.muted }}>
              Do you explicitly grant one-time permission to include these words in the next AI categorization prompt? Once processed, they will either join a topic folder or re-lock automatically.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowRecheckPermissionGate(false)}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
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
                  clearReviewState();
                  setLastOutcome(null);
                }}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.badgeWarningBg,
                  borderColor: colors.amber,
                  color: colors.badgeWarningText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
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
            className="w-full max-w-md border p-5 space-y-4 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Unlock All Discarded {language} Words?
            </h4>
            <p className={`text-xs ${tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}`} style={{ color: colors.ink }}>
              All {languageExclusions.length} discard lock(s) for {language} will be removed so those words re-enter the standard categorization queue.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowClearAllConfirm(false)}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowClearAllConfirm(false);
                  onClearAllLanguageExclusions();
                }}
                className="px-4 py-2 min-h-[44px] border text-xs font-bold"
                style={{
                  backgroundColor: colors.badgeDangerBg,
                  borderColor: colors.red,
                  color: colors.badgeDangerText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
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
