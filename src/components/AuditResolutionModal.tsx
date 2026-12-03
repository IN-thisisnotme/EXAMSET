import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Check,
  CheckCircle2,
  Copy,
  RotateCcw,
  ShieldCheck,
  Sparkles,
  Wrench,
  X,
} from 'lucide-react';
import { AuditPhase, AuditQuestionReport, QuestionPaper } from '../types/exam';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';
import { QuestionAuditHelper } from '../utils/questionAuditHelper';

interface AuditResolutionModalProps {
  isOpen: boolean;
  paper: QuestionPaper;
  onUpdatePaper: (updated: QuestionPaper) => void;
  onClose: () => void;
}

export const AuditResolutionModal: React.FC<AuditResolutionModalProps> = ({
  isOpen,
  paper,
  onUpdatePaper,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [phase, setPhase] = useState<AuditPhase>('PHASE_1_KEYS');
  const [reports, setReports] = useState<AuditQuestionReport[]>(() =>
    QuestionAuditHelper.runHeuristicPreAudit(paper)
  );
  const [rawJsonInput, setRawJsonInput] = useState<string>('');
  const [parseError, setParseError] = useState<string | null>(null);
  const [copiedPrompt, setCopiedPrompt] = useState<boolean>(false);
  const [undoStack, setUndoStack] = useState<QuestionPaper[]>([]);
  const [filterMode, setFilterMode] = useState<'issues' | 'all'>('issues');

  const metrics = useMemo(() => QuestionAuditHelper.computeMetrics(reports), [reports]);

  const activePrompt = useMemo(() => {
    if (phase === 'PHASE_1_KEYS') {
      return QuestionAuditHelper.generatePhase1Prompt(paper);
    }
    if (phase === 'PHASE_2_REPLACEMENTS') {
      const flawed = reports.filter(
        (r) => r.status === 'FLAWED_QUESTION' || r.status === 'VAGUE_OPTIONS' || r.status === 'MISSING_OPTIONS'
      );
      return QuestionAuditHelper.generatePhase2ReplacementPrompt(paper, flawed.length > 0 ? flawed : reports.slice(0, 3));
    }
    return QuestionAuditHelper.generatePhase3ExplanationPrompt(paper);
  }, [phase, paper, reports]);

  if (!isOpen) return null;

  const pushUndoAndApply = (nextPaper: QuestionPaper) => {
    setUndoStack((prev) => [paper, ...prev].slice(0, 15));
    onUpdatePaper(nextPaper);
  };

  const handleCopyPrompt = () => {
    navigator.clipboard.writeText(activePrompt);
    setCopiedPrompt(true);
    setTimeout(() => setCopiedPrompt(false), 2000);
  };

  const handleRunHeuristic = () => {
    setReports(QuestionAuditHelper.runHeuristicPreAudit(paper));
    setParseError(null);
  };

  const handleImportAiAudit = () => {
    setParseError(null);
    if (!rawJsonInput.trim()) {
      setParseError('Paste the JSON array returned by your AI auditor first.');
      return;
    }
    try {
      const parsed = QuestionAuditHelper.parseAuditReport(rawJsonInput, paper);
      setReports((prev) => QuestionAuditHelper.mergeAuditReports(prev, parsed, paper));
      setRawJsonInput('');
    } catch (err: any) {
      setParseError(`Audit JSON parse error: ${err.message}`);
    }
  };

  const handleApplyFix = (report: AuditQuestionReport) => {
    const nextPaper = QuestionAuditHelper.applyReportToPaper(paper, report);
    pushUndoAndApply(nextPaper);
    setReports((prev) =>
      prev.map((r) => (r.qNum === report.qNum ? { ...r, isResolved: true, isVerified: true } : r))
    );
  };

  const handleToggleNeutralize = (qNum: number) => {
    const nextPaper: QuestionPaper = {
      ...paper,
      questions: paper.questions.map((q) => (q.num === qNum ? { ...q, isNeutralized: !q.isNeutralized } : q)),
      metadata: { ...paper.metadata, updatedAt: Date.now() },
    };
    pushUndoAndApply(nextPaper);
    setReports((prev) =>
      prev.map((r) => (r.qNum === qNum ? { ...r, isNeutralized: !r.isNeutralized, isResolved: true } : r))
    );
  };

  const handleUndo = () => {
    if (undoStack.length === 0) return;
    const [prevPaper, ...rest] = undoStack;
    setUndoStack(rest);
    onUpdatePaper(prevPaper);
  };

  const visibleReports = filterMode === 'issues' ? reports.filter((r) => r.status !== 'CLEAN' || !r.isResolved) : reports;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.62)' }}
      onClick={onClose}
    >
      <div
        className="w-full max-w-4xl max-h-[92vh] shadow-2xl flex flex-col overflow-hidden"
        style={{
          backgroundColor: colors.surface,
          border: `1px solid ${colors.border}`,
          color: colors.ink,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          className="px-5 py-4 es-scroll-row min-w-0 max-w-full justify-between gap-2"
          style={{ borderBottom: `1px solid ${colors.border}` }}
        >
          <div className="flex items-center gap-2.5">
            <div
              className="w-9 h-9 flex items-center justify-center"
              style={{
                backgroundColor: colors.tealLight,
                color: colors.teal,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ShieldCheck className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-sm font-bold" style={{ color: colors.inkBold }}>
                3-Phase Quality Audit & Resolution Hub
              </h3>
              <p className="text-[0.6875rem]" style={{ color: colors.muted }}>
                Run local structural diagnostics, generate 3-phase AI audit prompts, & apply 1-tap fixes with rollback
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            {undoStack.length > 0 && (
              <button
                type="button"
                onClick={handleUndo}
                className="flex items-center gap-1 px-2.5 py-1.5 min-h-[44px] text-xs font-bold border"
                style={{
                  borderColor: colors.amber,
                  color: colors.amber,
                  backgroundColor: colors.amberLight,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Undo Last ({undoStack.length})
              </button>
            )}
            <button
              onClick={onClose}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center"
              style={{ color: colors.muted, borderRadius: `${tokens.controlRadiusPx}px` }}
              aria-label="Close Audit Hub"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-5 space-y-4">
          {/* Metrics Strip */}
          <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-center text-xs">
            {[
              { label: 'Clean', val: metrics.cleanCount, bg: colors.greenLight, fg: colors.green },
              { label: 'Wrong/Miss Key', val: metrics.wrongKeysCount + metrics.missingKeysCount, bg: colors.redLight, fg: colors.red },
              { label: 'Flawed/Opts', val: metrics.flawedQuestionsCount + metrics.missingOptionsCount, bg: colors.amberLight, fg: colors.amber },
              { label: 'Verified', val: metrics.verifiedCount, bg: colors.tealLight, fg: colors.tealDark },
              { label: 'Neutralized', val: metrics.neutralizedCount, bg: colors.purpleLight, fg: colors.purple },
            ].map((m) => (
              <div
                key={m.label}
                className="p-2.5 border"
                style={{
                  backgroundColor: m.bg,
                  borderColor: colors.borderLight,
                  borderRadius: `${tokens.cardRadiusPx}px`,
                }}
              >
                <div className="text-base font-black" style={{ color: m.fg }}>
                  {m.val}
                </div>
                <div className="text-[0.65625rem] font-bold" style={{ color: m.fg }}>
                  {m.label}
                </div>
              </div>
            ))}
          </div>

          {/* 3-Phase Stepper + Copy Prompt */}
          <div className="p-4 space-y-3" style={resolveCardSurfaceCss(colors, tokens)}>
            <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2">
              <div className="es-scroll-row min-w-0 gap-1.5">
                {([
                  { id: 'PHASE_1_KEYS', label: 'Phase 1: Keys & Stems' },
                  { id: 'PHASE_2_REPLACEMENTS', label: 'Phase 2: Replacements' },
                  { id: 'PHASE_3_EXPLANATIONS', label: 'Phase 3: Explanations' },
                ] as { id: AuditPhase; label: string }[]).map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => setPhase(p.id)}
                    className="px-3 py-1.5 min-h-[44px] text-xs font-bold transition"
                    style={{
                      backgroundColor: phase === p.id ? colors.teal : colors.surfaceVariant,
                      color: phase === p.id ? colors.onAccentText : colors.ink,
                      border: `1px solid ${phase === p.id ? colors.teal : colors.border}`,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                      transitionDuration: `${tokens.motionMs(150)}ms`,
                    }}
                  >
                    {p.label}
                  </button>
                ))}
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleRunHeuristic}
                  className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] text-xs font-bold border"
                  style={{
                    borderColor: colors.border,
                    backgroundColor: colors.surfaceVariant,
                    color: colors.ink,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Wrench className="w-3.5 h-3.5" style={{ color: colors.teal }} />
                  Re-scan Locally
                </button>
                <button
                  type="button"
                  onClick={handleCopyPrompt}
                  className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] text-xs font-bold"
                  style={{
                    backgroundColor: colors.primaryButtonBg,
                    color: colors.primaryButtonText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  {copiedPrompt ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                  {copiedPrompt ? 'Copied Audit Prompt' : 'Copy Audit Prompt'}
                </button>
              </div>
            </div>

            <div className="flex gap-2">
              <textarea
                value={rawJsonInput}
                onChange={(e) => setRawJsonInput(e.target.value)}
                rows={3}
                placeholder="Paste JSON audit response from Gemini, ChatGPT, or Claude..."
                className="flex-1 p-2.5 font-mono text-[0.6875rem] min-h-[4.75rem] resize-y focus:outline-none"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  border: `1px solid ${colors.border}`,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              <button
                type="button"
                onClick={handleImportAiAudit}
                className="px-4 py-2 min-h-[44px] text-xs font-bold self-stretch"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Sparkles className="w-3.5 h-3.5 inline mr-1" />
                Parse Report
              </button>
            </div>
            {parseError && (
              <div className="text-xs font-semibold" style={{ color: colors.red }}>
                {parseError}
              </div>
            )}
          </div>

          {/* Filter Bar */}
          <div className="es-scroll-row min-w-0 max-w-full justify-between text-xs gap-2">
            <span className="font-bold" style={{ color: colors.inkBold }}>
              Audit Queue ({visibleReports.length} shown)
            </span>
            <div className="flex gap-1.5">
              <button
                type="button"
                onClick={() => setFilterMode('issues')}
                className="px-3 py-1.5 min-h-[44px] font-semibold"
                style={{
                  backgroundColor: filterMode === 'issues' ? colors.tealLight : colors.surfaceVariant,
                  color: filterMode === 'issues' ? colors.tealDark : colors.muted,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                Actionable Issues
              </button>
              <button
                type="button"
                onClick={() => setFilterMode('all')}
                className="px-3 py-1.5 min-h-[44px] font-semibold"
                style={{
                  backgroundColor: filterMode === 'all' ? colors.tealLight : colors.surfaceVariant,
                  color: filterMode === 'all' ? colors.tealDark : colors.muted,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                All ({reports.length})
              </button>
            </div>
          </div>

          {/* Reports List */}
          <div className="space-y-2.5">
            {visibleReports.length === 0 ? (
              <div
                className="p-6 rounded-xl text-center text-xs space-y-1"
                style={{ backgroundColor: colors.greenLight, color: colors.green }}
              >
                <CheckCircle2 className="w-6 h-6 mx-auto" />
                <div className="font-bold">All audited questions look clean and resolved!</div>
              </div>
            ) : (
              visibleReports.map((rep) => {
                const q = paper.questions.find((x) => x.num === rep.qNum);
                const isIssue = rep.status !== 'CLEAN' && !rep.isResolved;
                return (
                  <div
                    key={rep.qNum}
                    className="p-3.5 space-y-2"
                    style={resolveCardSurfaceCss(colors, tokens, {
                      selected: isIssue,
                      highlightColor: colors.amber,
                    })}
                  >
                    <div className="es-scroll-row min-w-0 max-w-full justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <span
                          className="px-2 py-0.5 text-xs font-bold"
                          style={{
                            backgroundColor: colors.navyBanner,
                            color: colors.navyBannerText,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          Q{rep.qNum}
                        </span>
                        <span
                          className="px-2 py-0.5 text-[0.625rem] font-bold"
                          style={{
                            backgroundColor: rep.status === 'CLEAN' ? colors.greenLight : colors.amberLight,
                            color: rep.status === 'CLEAN' ? colors.green : colors.amber,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {rep.status}
                        </span>
                        {rep.isVerified && (
                          <span className="text-[0.625rem] font-bold" style={{ color: colors.green }}>
                            ✓ Sealed
                          </span>
                        )}
                        {q?.isNeutralized && (
                          <span className="text-[0.625rem] font-bold" style={{ color: colors.purple }}>
                            Neutralized
                          </span>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => handleToggleNeutralize(rep.qNum)}
                          className="px-2.5 py-1.5 min-h-[44px] text-[0.6875rem] font-semibold border"
                          style={{
                            borderColor: colors.border,
                            backgroundColor: q?.isNeutralized ? colors.purpleLight : colors.surfaceVariant,
                            color: q?.isNeutralized ? colors.purple : colors.ink,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                        >
                          {q?.isNeutralized ? 'Un-neutralize' : 'Neutralize (Full Marks)'}
                        </button>
                        {(rep.suggestedKey || rep.recheckedExplanation || rep.replacementQuestion) && (
                          <button
                            type="button"
                            onClick={() => handleApplyFix(rep)}
                            className="px-2.5 py-1.5 min-h-[44px] text-[0.6875rem] font-bold"
                            style={{
                              backgroundColor: colors.teal,
                              color: colors.onAccentText,
                              borderRadius: `${tokens.controlRadiusPx}px`,
                            }}
                          >
                            Apply Fix
                          </button>
                        )}
                      </div>
                    </div>

                    {q && (
                      <div className="text-xs line-clamp-2" style={{ color: colors.inkBold }}>
                        {q.question}
                      </div>
                    )}

                    {rep.flawReason && (
                      <div className="text-[0.6875rem] flex items-start gap-1.5" style={{ color: colors.amber }}>
                        <AlertTriangle className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
                        <span>{rep.flawReason}</span>
                      </div>
                    )}

                    {rep.suggestedKey && rep.suggestedKey !== rep.currentKey && (
                      <div className="text-[0.6875rem] font-bold" style={{ color: colors.green }}>
                        Suggested Key Change: {rep.currentKey || 'None'} → {rep.suggestedKey}
                      </div>
                    )}

                    {rep.replacementQuestion && (
                      <div
                        className="p-2 rounded-lg text-[0.6875rem]"
                        style={{ backgroundColor: colors.surface, border: `1px solid ${colors.teal}` }}
                      >
                        <strong style={{ color: colors.teal }}>Replacement Ready: </strong>
                        {rep.replacementQuestion.question} (Key: {rep.replacementQuestion.correctAnswer})
                      </div>
                    )}
                  </div>
                );
              })
            )}
          </div>
        </div>

        <div
          className="px-5 py-3 flex justify-end"
          style={{ borderTop: `1px solid ${colors.border}`, backgroundColor: colors.surfaceVariant }}
        >
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 min-h-[44px] text-xs font-bold"
            style={{
              backgroundColor: colors.primaryButtonBg,
              color: colors.primaryButtonText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Close Audit Hub
          </button>
        </div>
      </div>
    </div>
  );
};

export default AuditResolutionModal;
