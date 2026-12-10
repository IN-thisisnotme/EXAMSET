import React, { useEffect, useState } from 'react';
import { AlertTriangle, Eye, EyeOff, Lock, RefreshCw, ShieldAlert, X } from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import { type StudyDocRenderDiagnostic } from '../../utils/pageRenderCache';

interface PdfStudioPageDiagnosticCardProps {
  diagnostic: StudyDocRenderDiagnostic;
  pageTagSuffix: string;
  onRetryRender?: () => void;
  onUnlockDocument?: () => void;
  onBackToLibrary?: () => void;
  compact?: boolean;
}

export const PdfStudioPageDiagnosticCard: React.FC<PdfStudioPageDiagnosticCardProps> = ({
  diagnostic,
  pageTagSuffix,
  onRetryRender,
  onUnlockDocument,
  onBackToLibrary,
  compact = false,
}) => {
  const { colors, tokens } = useTheme();
  const isAuthIssue =
    diagnostic.kind === 'PASSWORD_REQUIRED' ||
    diagnostic.kind === 'BAD_PASSWORD' ||
    diagnostic.kind === 'UNSUPPORTED_ENCRYPTION';
  const accentColor = isAuthIssue ? colors.amber : colors.red;

  return (
    <div
      data-testid={`pdf-diagnostic-card-${pageTagSuffix}`}
      className={`w-full ${compact ? 'max-w-sm p-3.5' : 'max-w-md my-4 p-5'} border text-center space-y-2.5 shadow-md mx-auto`}
      style={{
        backgroundColor: colors.surface,
        borderColor: accentColor,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <div className="flex justify-center">
        <span
          className="inline-flex items-center gap-1.5 px-2.5 py-1 text-[10.5px] font-black uppercase tracking-wide border"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: accentColor,
            color: accentColor,
            borderRadius: `${tokens.pillRadiusPx}px`,
          }}
        >
          {diagnostic.isUnlockable ? (
            <Lock className="w-3.5 h-3.5" />
          ) : isAuthIssue ? (
            <AlertTriangle className="w-3.5 h-3.5" />
          ) : (
            <ShieldAlert className="w-3.5 h-3.5" />
          )}
          <span>
            {diagnostic.badgeLabel}
            {typeof diagnostic.pageNumber === 'number' ? ` • Page ${diagnostic.pageNumber + 1}` : ''}
          </span>
        </span>
      </div>

      <div className="text-sm font-black" style={{ color: colors.inkBold }}>
        {diagnostic.title}
      </div>

      <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
        {diagnostic.message}
      </p>

      <div
        className="px-3 py-2 text-[11px] border"
        style={{
          backgroundColor: colors.surfaceVariant,
          borderColor: colors.border,
          color: colors.inkMuted,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        {diagnostic.platformHint}
      </div>

      <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
        {diagnostic.isUnlockable && onUnlockDocument && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-unlock-btn-${pageTagSuffix}`}
            onClick={onUnlockDocument}
            className="min-h-[44px] px-4 py-2 text-xs font-extrabold inline-flex items-center gap-1.5"
            style={{
              backgroundColor: colors.amber,
              color: '#0F172A',
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Lock className="w-3.5 h-3.5" />
            <span>Unlock PDF</span>
          </button>
        )}

        {diagnostic.canRetry && onRetryRender && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-retry-btn-${pageTagSuffix}`}
            onClick={onRetryRender}
            className="min-h-[44px] px-4 py-2 text-xs font-extrabold border inline-flex items-center gap-1.5"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.teal,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <RefreshCw className="w-3.5 h-3.5" style={{ color: colors.teal }} />
            <span>Retry Page Render</span>
          </button>
        )}

        {onBackToLibrary && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-back-btn-${pageTagSuffix}`}
            onClick={onBackToLibrary}
            className="min-h-[44px] px-4 py-2 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkMuted,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Back to Studio Library
          </button>
        )}
      </div>
    </div>
  );
};

interface PdfStudioPasswordModalProps {
  isOpen: boolean;
  title: string;
  documentName: string;
  message: string;
  isBadPassword: boolean;
  attemptNonce: number;
  confirmLabel?: string;
  busy?: boolean;
  tagPrefix: string;
  onSubmitPassword: (password: string) => void | Promise<void>;
  onDismiss: () => void;
}

export const PdfStudioPasswordModal: React.FC<PdfStudioPasswordModalProps> = ({
  isOpen,
  title,
  documentName,
  message,
  isBadPassword,
  attemptNonce,
  confirmLabel = 'Unlock',
  busy = false,
  tagPrefix,
  onSubmitPassword,
  onDismiss,
}) => {
  const { colors, tokens } = useTheme();
  const [draft, setDraft] = useState('');
  const [revealPassword, setRevealPassword] = useState(false);

  // Immediately clear ephemeral password draft on open, document switch, or new retry attempt (wrong password)
  useEffect(() => {
    setDraft('');
    setRevealPassword(false);
  }, [isOpen, attemptNonce, documentName]);

  useEffect(() => {
    if (!isOpen || typeof window === 'undefined') return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        setDraft('');
        setRevealPassword(false);
        onDismiss();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onDismiss]);

  if (!isOpen) return null;

  const submitAndClear = () => {
    const candidate = draft;
    setDraft('');
    setRevealPassword(false);
    if (!candidate) return;
    void onSubmitPassword(candidate);
  };

  const cancelAndClear = () => {
    setDraft('');
    setRevealPassword(false);
    onDismiss();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.64)' }}
      onClick={cancelAndClear}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid={`${tagPrefix}-dialog`}
        className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: isBadPassword ? colors.red : colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Lock className="w-4 h-4" style={{ color: colors.amber }} />
            <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
              {title}
            </h3>
          </div>
          <button
            type="button"
            data-testid={`${tagPrefix}-close-btn`}
            onClick={cancelAndClear}
            className="min-w-[40px] min-h-[40px] flex items-center justify-center"
            aria-label="Cancel password unlock"
          >
            <X className="w-4 h-4" style={{ color: colors.muted }} />
          </button>
        </div>

        <div className="text-xs font-extrabold truncate" style={{ color: colors.inkBold }}>
          {documentName}
        </div>

        <div
          className={`p-2.5 border text-xs font-semibold`}
          style={{
            backgroundColor: isBadPassword ? colors.redLight : colors.surfaceVariant,
            borderColor: isBadPassword ? colors.red : colors.border,
            color: isBadPassword ? colors.red : colors.ink,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          {message}
        </div>

        <div className="relative">
          <input
            type={revealPassword ? 'text' : 'password'}
            autoFocus
            autoComplete="off"
            data-testid={`${tagPrefix}-input`}
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault();
                submitAndClear();
              }
            }}
            placeholder="Enter PDF password…"
            className="w-full min-h-[44px] pl-3 pr-11 py-2 text-xs border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: isBadPassword ? colors.red : colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
          <button
            type="button"
            data-testid={`${tagPrefix}-reveal-btn`}
            onClick={() => setRevealPassword((v) => !v)}
            className="absolute right-1 top-1 min-w-[36px] min-h-[36px] flex items-center justify-center"
            aria-label={revealPassword ? 'Hide password' : 'Show password'}
          >
            {revealPassword ? (
              <EyeOff className="w-4 h-4" style={{ color: colors.muted }} />
            ) : (
              <Eye className="w-4 h-4" style={{ color: colors.muted }} />
            )}
          </button>
        </div>

        <p className="text-[11px]" style={{ color: colors.muted }}>
          Kept in process memory for this active session only — never saved to storage or logs.
        </p>

        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            data-testid={`${tagPrefix}-cancel-btn`}
            onClick={cancelAndClear}
            className="min-h-[44px] px-3.5 py-2 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Cancel
          </button>
          <button
            type="button"
            data-testid={`${tagPrefix}-submit-btn`}
            disabled={!draft || busy}
            onClick={submitAndClear}
            className="min-h-[44px] px-4 py-2 text-xs font-extrabold disabled:opacity-50"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            {busy ? 'Unlocking…' : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};
