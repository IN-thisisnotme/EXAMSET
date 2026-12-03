import React, { useMemo, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  ShieldCheck,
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
  onUpdateDeck: (updated: VocabularyDeck) => void;
  onClose: () => void;
}

export const VocabularyAuditModal: React.FC<VocabularyAuditModalProps> = ({
  isOpen,
  deck,
  allDecks,
  onUpdateDeck,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [statusFilter, setStatusFilter] = useState<VocabularyAuditStatus | 'ALL' | 'ISSUES_ONLY'>('ISSUES_ONLY');

  const findings = useMemo<VocabularyAuditFinding[]>(() => {
    if (!deck) return [];
    return VocabularyEngine.runLocalLexiconAudit(deck, allDecks);
  }, [deck, allDecks]);

  const filtered = useMemo(() => {
    if (statusFilter === 'ALL') return findings;
    if (statusFilter === 'ISSUES_ONLY') return findings.filter((f) => f.status !== 'VERIFIED');
    return findings.filter((f) => f.status === statusFilter);
  }, [findings, statusFilter]);

  if (!isOpen || !deck) return null;

  const issueCount = findings.filter((f) => f.status !== 'VERIFIED').length;

  const handleApplyFix = (finding: VocabularyAuditFinding) => {
    const nextEntries = deck.entries.map((e) => {
      if (e.id !== finding.entryId) return e;
      return {
        ...e,
        partOfSpeech: finding.suggestedPartOfSpeech || e.partOfSpeech,
        examples: finding.suggestedExamples && e.examples.length === 0 ? finding.suggestedExamples : e.examples,
        meaning: finding.suggestedMeaning || e.meaning,
        usageNote: finding.suggestedUsageNote || e.usageNote,
        updatedAt: Date.now(),
      };
    });
    onUpdateDeck({ ...deck, entries: nextEntries, updatedAt: Date.now() });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 overflow-y-auto">
      <div
        className="w-full max-w-3xl border shadow-2xl overflow-hidden flex flex-col max-h-[88vh]"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
      >
        <div
          className="px-5 py-4 border-b flex items-center justify-between"
          style={{ backgroundColor: colors.navyBanner, borderColor: colors.border }}
        >
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="w-5 h-5" style={{ color: colors.badgeSuccessText }} />
            <div>
              <h3 className="text-base font-black" style={{ color: colors.navyBannerText }}>
                Offline Lexicon Audit — {deck.title}
              </h3>
              <p className="text-[0.6875rem] opacity-80" style={{ color: colors.navyBannerText }}>
                {findings.length} total entries • {issueCount} item(s) flagged for review
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close audit modal"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center bg-white/10 hover:bg-white/20 text-white"
            style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 overflow-y-auto space-y-4 text-xs flex-1">
          <div className="es-scroll-row min-w-0 max-w-full gap-1.5">
            {(
              [
                { id: 'ISSUES_ONLY', label: `Issues (${issueCount})` },
                { id: 'ALL', label: `All (${findings.length})` },
                { id: 'VERIFIED', label: `Verified (${findings.length - issueCount})` },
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
                    ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText, borderColor: colors.primaryButtonBg }
                    : { backgroundColor: colors.surfaceVariant, color: colors.ink, borderColor: colors.border }),
                }}
              >
                {tab.label}
              </button>
            ))}
          </div>

          {filtered.length === 0 ? (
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
            <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
              {filtered.map((f) => {
                const isOk = f.status === 'VERIFIED';
                const canAutoFix = Boolean(f.suggestedPartOfSpeech || f.suggestedExamples);
                return (
                  <div
                    key={f.entryId}
                    className="border flex flex-col sm:flex-row sm:items-center justify-between gap-2"
                    style={{
                      ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
                      backgroundColor: colors.surfaceVariant,
                    }}
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        {isOk ? (
                          <CheckCircle2 className="w-4 h-4" style={{ color: colors.green }} />
                        ) : (
                          <AlertCircle className="w-4 h-4" style={{ color: colors.amber }} />
                        )}
                        <span className="font-black text-sm" style={{ color: colors.inkBold }}>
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
                          {f.status.replace('_', ' ')}
                        </span>
                      </div>
                      <p
                        className={tokens.distractionFreeReading ? 'leading-[1.7]' : 'leading-relaxed'}
                        style={{ color: colors.ink }}
                      >
                        {f.issueSummary}
                      </p>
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
                        Apply Suggested Fix
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <div
          className="px-5 py-3 border-t flex justify-end"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
        >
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
