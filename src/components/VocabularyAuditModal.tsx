import React, { useMemo, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  ClipboardCopy,
  ShieldCheck,
  Sparkles,
  Wrench,
  X,
} from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';
import {
  VocabularyAuditFinding,
  VocabularyAuditStatus,
  VocabularyDeck,
} from '../types/phase4';
import { VocabularyEngine } from '../utils/vocabularyEngine';

interface VocabularyAuditModalProps {
  isOpen: boolean;
  deck: VocabularyDeck | null;
  allDecks: VocabularyDeck[];
  englishVariant?: string;
  onUpdateDeck: (updated: VocabularyDeck) => void;
  onClose: () => void;
}

type AuditScopeMode = 'FULL_LEXICON' | 'WORDS_ONLY';
type AuditSourceMode = 'OFFLINE' | 'AI_JSON';

function hasActionableFindingChanges(f: VocabularyAuditFinding): boolean {
  if (f.status === 'VERIFIED') return false;
  return Boolean(
    (f.suggestedWord && f.suggestedWord.trim() !== f.currentEntry.word.trim()) ||
      f.suggestedPartOfSpeech ||
      f.suggestedLevelCode ||
      f.suggestedMeaning ||
      f.suggestedTranslation ||
      f.suggestedUsageNote ||
      (f.suggestedExamples && f.suggestedExamples.length > 0)
  );
}

export const VocabularyAuditModal: React.FC<VocabularyAuditModalProps> = ({
  isOpen,
  deck,
  allDecks,
  englishVariant = 'UK',
  onUpdateDeck,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [auditScope, setAuditScope] = useState<AuditScopeMode>('FULL_LEXICON');
  const [sourceMode, setSourceMode] = useState<AuditSourceMode>('OFFLINE');
  const [statusFilter, setStatusFilter] = useState<
    VocabularyAuditStatus | 'ALL' | 'ISSUES_ONLY'
  >('ISSUES_ONLY');
  const [aiJsonInput, setAiJsonInput] = useState<string>('');
  const [aiFindings, setAiFindings] = useState<VocabularyAuditFinding[] | null>(null);
  const [aiParseError, setAiParseError] = useState<string>('');
  const [copiedPrompt, setCopiedPrompt] = useState<boolean>(false);
  const [selectedIds, setSelectedIds] = useState<Record<string, boolean>>({});
  const [collisionNotice, setCollisionNotice] = useState<string>('');

  const offlineFindings = useMemo<VocabularyAuditFinding[]>(() => {
    if (!deck) return [];
    return auditScope === 'WORDS_ONLY'
      ? VocabularyEngine.runLocalWordFormAudit(deck)
      : VocabularyEngine.runLocalLexiconAudit(deck, allDecks);
  }, [deck, allDecks, auditScope]);

  const activeFindings = useMemo<VocabularyAuditFinding[]>(() => {
    if (sourceMode === 'AI_JSON') {
      return aiFindings || [];
    }
    return offlineFindings;
  }, [sourceMode, aiFindings, offlineFindings]);

  const filtered = useMemo(() => {
    if (statusFilter === 'ALL') return activeFindings;
    if (statusFilter === 'ISSUES_ONLY') {
      return activeFindings.filter((f) => f.status !== 'VERIFIED');
    }
    return activeFindings.filter((f) => f.status === statusFilter);
  }, [activeFindings, statusFilter]);

  const auditPrompt = useMemo(() => {
    if (!deck) return '';
    return auditScope === 'WORDS_ONLY'
      ? VocabularyEngine.buildVocabularyWordsOnlyAuditPrompt(deck, englishVariant)
      : VocabularyEngine.buildVocabularyAuditPrompt(deck, englishVariant);
  }, [deck, englishVariant, auditScope]);

  if (!isOpen || !deck) return null;

  const issueCount = activeFindings.filter((f) => f.status !== 'VERIFIED').length;
  const actionableFindings = activeFindings.filter(hasActionableFindingChanges);
  const selectedFindings = actionableFindings.filter((f) =>
    f.entryId in selectedIds ? selectedIds[f.entryId] : true
  );

  const handleCopyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(auditPrompt);
      setCopiedPrompt(true);
      setTimeout(() => setCopiedPrompt(false), 2000);
    } catch {
      // Clipboard API may fail in non-secure context; textarea remains selectable
    }
  };

  const handleParseAiJson = () => {
    const parsed = VocabularyEngine.parseVocabularyAuditReport(aiJsonInput, deck);
    if (parsed.findings.length === 0) {
      setAiParseError(
        'No matching words found in pasted JSON. Ensure exact headwords or IDs from the prompt are present.'
      );
      setAiFindings(null);
      return;
    }
    setAiParseError('');
    setCollisionNotice('');
    setAiFindings(parsed.findings);
    const initialSelected: Record<string, boolean> = {};
    for (const f of parsed.findings) {
      if (hasActionableFindingChanges(f)) {
        initialSelected[f.entryId] = true;
      }
    }
    setSelectedIds(initialSelected);
  };

  const handleApplyFix = (finding: VocabularyAuditFinding) => {
    const res = VocabularyEngine.applyVocabularyAuditFindings(deck, [finding]);
    if (res.skippedCollisions > 0) {
      setCollisionNotice(
        `Skipped renaming "${finding.currentEntry.word}" because "${finding.suggestedWord}" already exists in this set.`
      );
    } else {
      setCollisionNotice('');
    }
    onUpdateDeck(res.updatedDeck);
  };

  const handleApplySelectedBatch = () => {
    if (selectedFindings.length === 0) return;
    const res = VocabularyEngine.applyVocabularyAuditFindings(deck, selectedFindings);
    if (res.skippedCollisions > 0) {
      setCollisionNotice(
        `Applied ${res.appliedCount} fix(es); ${res.skippedCollisions} duplicate headword rename(s) were skipped to keep entries unique.`
      );
    } else {
      setCollisionNotice('');
    }
    onUpdateDeck(res.updatedDeck);
    if (sourceMode === 'AI_JSON') {
      setAiFindings(null);
      setAiJsonInput('');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 overflow-y-auto">
      <div
        className="w-full max-w-3xl border shadow-2xl overflow-hidden flex flex-col max-h-[90vh]"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
      >
        {/* Header */}
        <div
          className="px-5 py-4 border-b flex items-center justify-between gap-3"
          style={{ backgroundColor: colors.navyBanner, borderColor: colors.border }}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <ShieldCheck className="w-5 h-5 flex-shrink-0" style={{ color: colors.badgeSuccessText }} />
            <div className="min-w-0">
              <h3 className="text-base font-black truncate" style={{ color: colors.navyBannerText }}>
                Vocabulary Audit — {deck.title}
              </h3>
              <p className="text-[0.6875rem] opacity-80 truncate" style={{ color: colors.navyBannerText }}>
                {auditScope === 'WORDS_ONLY'
                  ? 'Words Only · Spelling, hyphenation & closed compounds'
                  : 'Full Lexicon · Headwords, POS, CEFR, meanings & examples'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close audit modal"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center bg-white/10 hover:bg-white/20 text-white flex-shrink-0"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 overflow-y-auto space-y-4 text-xs flex-1">
          {/* Scope & Source Selectors (wrapped cleanly so nothing ever clips) */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-1.5">
              {(
                [
                  { id: 'FULL_LEXICON', label: 'Full Lexicon' },
                  { id: 'WORDS_ONLY', label: 'Words Only (Spelling)' },
                ] as const
              ).map((opt) => {
                const active = auditScope === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => {
                      setAuditScope(opt.id);
                      setAiFindings(null);
                      setAiParseError('');
                    }}
                    className="px-3 py-2 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      borderRadius: `${tokens.controlRadiusPx}px`,
                      ...(active
                        ? {
                            backgroundColor: colors.teal,
                            color: colors.onAccentText,
                            borderColor: colors.teal,
                          }
                        : {
                            backgroundColor: colors.surfaceVariant,
                            color: colors.inkBold,
                            borderColor: colors.border,
                          }),
                    }}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>

            <div className="flex flex-wrap items-center gap-1.5">
              {(
                [
                  { id: 'OFFLINE', label: 'Offline Check' },
                  { id: 'AI_JSON', label: 'AI Prompt & JSON' },
                ] as const
              ).map((tab) => {
                const active = sourceMode === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setSourceMode(tab.id)}
                    className="px-3 py-2 min-h-[44px] border font-bold flex items-center gap-1.5 focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      borderRadius: `${tokens.controlRadiusPx}px`,
                      ...(active
                        ? {
                            backgroundColor: colors.tealLight,
                            color: colors.tealDark,
                            borderColor: colors.teal,
                          }
                        : {
                            backgroundColor: colors.surface,
                            color: colors.ink,
                            borderColor: colors.border,
                          }),
                    }}
                  >
                    {tab.id === 'AI_JSON' && <Sparkles className="w-3.5 h-3.5" />}
                    {tab.label}
                  </button>
                );
              })}
            </div>
          </div>

          {sourceMode === 'AI_JSON' && (
            <div
              className="border p-3.5 space-y-3"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-bold uppercase tracking-wider text-[0.6875rem]" style={{ color: colors.tealDark }}>
                  1. Copy {auditScope === 'WORDS_ONLY' ? 'Words-Only' : 'Full Lexicon'} Audit Prompt
                </span>
                <button
                  type="button"
                  onClick={handleCopyPrompt}
                  className="px-3 py-1.5 min-h-[44px] border font-bold flex items-center gap-1.5 focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.navyBanner,
                    color: colors.navyBannerText,
                    borderColor: colors.navyBanner,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <ClipboardCopy className="w-3.5 h-3.5" />
                  {copiedPrompt ? 'Copied Prompt' : 'Copy Audit Prompt'}
                </button>
              </div>
              <pre
                className="p-2.5 border max-h-36 overflow-auto text-[0.6875rem] whitespace-pre-wrap break-words"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.borderLight,
                  color: colors.ink,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                {auditPrompt}
              </pre>
              <div className="space-y-2">
                <label className="block font-bold uppercase tracking-wider text-[0.6875rem]" style={{ color: colors.tealDark }}>
                  2. Paste AI JSON Audit Report
                </label>
                <textarea
                  value={aiJsonInput}
                  onChange={(e) => {
                    setAiJsonInput(e.target.value);
                    setAiParseError('');
                  }}
                  rows={4}
                  placeholder="Paste JSON array returned by AI..."
                  className="w-full p-2.5 border text-xs"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                {aiParseError && (
                  <p className="text-xs font-semibold" style={{ color: colors.red }}>
                    {aiParseError}
                  </p>
                )}
                <button
                  type="button"
                  onClick={handleParseAiJson}
                  className="px-4 py-2 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  Parse Audit Findings
                </button>
              </div>
            </div>
          )}

          {collisionNotice && (
            <div
              className="p-3 border text-xs font-semibold"
              style={{
                backgroundColor: colors.badgeWarningBg,
                borderColor: colors.amber,
                color: colors.badgeWarningText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {collisionNotice}
            </div>
          )}

          {/* Status Filter Chips (flex-wrap avoids horizontal clipping) */}
          {activeFindings.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5">
              {(
                [
                  { id: 'ISSUES_ONLY', label: `Issues (${issueCount})` },
                  { id: 'ALL', label: `All (${activeFindings.length})` },
                  { id: 'VERIFIED', label: `Verified (${activeFindings.length - issueCount})` },
                ] as const
              ).map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setStatusFilter(tab.id)}
                  className="px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
                  style={{
                    borderRadius: `${tokens.pillRadiusPx}px`,
                    ...(statusFilter === tab.id
                      ? {
                          backgroundColor: colors.primaryButtonBg,
                          color: colors.primaryButtonText,
                          borderColor: colors.primaryButtonBg,
                        }
                      : {
                          backgroundColor: colors.surfaceVariant,
                          color: colors.ink,
                          borderColor: colors.border,
                        }),
                  }}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          )}

          {sourceMode === 'AI_JSON' && aiFindings === null ? (
            <div
              className="p-6 border text-center"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.borderLight,
                borderRadius: `${tokens.cardRadiusPx}px`,
                color: colors.inkMuted,
              }}
            >
              Copy the {auditScope === 'WORDS_ONLY' ? 'Words-Only' : 'Full Lexicon'} prompt above, paste the AI JSON response, and click Parse Audit Findings.
            </div>
          ) : filtered.length === 0 ? (
            <div
              className="p-8 border text-center space-y-2"
              style={{
                backgroundColor: colors.greenLight,
                borderColor: colors.green,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              <CheckCircle2 className="w-8 h-8 mx-auto" style={{ color: colors.greenDark }} />
              <p className="font-bold" style={{ color: colors.greenDark }}>
                All lexicon checks passed with zero issues in this filter!
              </p>
            </div>
          ) : (
            <div className="flex flex-col" style={{ gap: `${tokens.spacingSmPx}px` }}>
              {filtered.map((f) => {
                const isOk = f.status === 'VERIFIED';
                const canAutoFix = hasActionableFindingChanges(f);
                const checked = f.entryId in selectedIds ? selectedIds[f.entryId] : true;
                return (
                  <div
                    key={f.entryId}
                    className="border flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
                    style={{
                      ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                      backgroundColor: colors.surfaceVariant,
                    }}
                  >
                    <div className="space-y-1 min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        {canAutoFix && (
                          <input
                            type="checkbox"
                            checked={checked}
                            onChange={(e) =>
                              setSelectedIds((prev) => ({
                                ...prev,
                                [f.entryId]: e.target.checked,
                              }))
                            }
                            aria-label={`Select fix for ${f.currentEntry.word}`}
                            className="w-4 h-4 accent-current"
                          />
                        )}
                        {isOk ? (
                          <CheckCircle2 className="w-4 h-4 flex-shrink-0" style={{ color: colors.green }} />
                        ) : (
                          <AlertCircle className="w-4 h-4 flex-shrink-0" style={{ color: colors.amber }} />
                        )}
                        <span className="font-black text-sm break-words" style={{ color: colors.inkBold }}>
                          {f.currentEntry.word}
                        </span>
                        <span
                          className="px-2 py-0.5 text-[0.625rem] font-bold border"
                          style={{
                            backgroundColor: isOk ? colors.badgeSuccessBg : colors.badgeWarningBg,
                            color: isOk ? colors.badgeSuccessText : colors.badgeWarningText,
                            borderColor: isOk ? colors.green : colors.amber,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {f.status.replace(/_/g, ' ')}
                        </span>
                      </div>
                      <p
                        className={tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}
                        style={{ color: colors.ink }}
                      >
                        {f.issueSummary}
                      </p>
                      {f.suggestedWord && f.suggestedWord.trim() !== f.currentEntry.word.trim() && (
                        <p className="font-bold" style={{ color: colors.tealDark }}>
                          Word: {f.currentEntry.word} → {f.suggestedWord}
                        </p>
                      )}
                      {f.suggestedPartOfSpeech && (
                        <p className="font-semibold" style={{ color: colors.tealDark }}>
                          POS: {f.currentEntry.partOfSpeech || '—'} → {f.suggestedPartOfSpeech}
                        </p>
                      )}
                      {f.suggestedLevelCode && (
                        <p className="font-semibold" style={{ color: colors.tealDark }}>
                          Level: {f.currentEntry.levelCode} → {f.suggestedLevelCode}
                        </p>
                      )}
                    </div>

                    {canAutoFix && (
                      <button
                        type="button"
                        onClick={() => handleApplyFix(f)}
                        className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] font-bold self-start sm:self-center flex-shrink-0 focus-visible:outline-none focus-visible:ring-2"
                        style={{
                          backgroundColor: colors.teal,
                          color: colors.onAccentText,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <Wrench className="w-3.5 h-3.5" />
                        Apply Fix
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <div
          className="px-5 py-3 border-t flex flex-wrap items-center justify-end gap-2"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
        >
          {selectedFindings.length > 0 && (
            <button
              type="button"
              onClick={handleApplySelectedBatch}
              className="px-4 py-2 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Apply {selectedFindings.length} Selected Fix(es)
            </button>
          )}
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

export default VocabularyAuditModal;
