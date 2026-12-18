import React, { useEffect, useState } from 'react';
import { AlertTriangle, Eye, EyeOff, Lock, RefreshCw, ShieldAlert, X } from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import {
  PDF_READER_CHARCOAL_TOKENS,
  resolvePdfAnnotationUiTokens,
} from '../../theme/pdfReaderTheme';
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
  const { isDark, colors } = useTheme();
  const isLightIos = !isDark && colors.bg !== PDF_READER_CHARCOAL_TOKENS.background;
  const uiTokens = resolvePdfAnnotationUiTokens(isLightIos);
  const isAuthIssue =
    diagnostic.kind === 'PASSWORD_REQUIRED' ||
    diagnostic.kind === 'BAD_PASSWORD' ||
    diagnostic.kind === 'UNSUPPORTED_ENCRYPTION';
  const accentColor = isAuthIssue ? uiTokens.amberAccent : uiTokens.danger;

  return (
    <div
      data-testid={`pdf-diagnostic-card-${pageTagSuffix}`}
      className={`w-full ${compact ? 'max-w-sm p-4' : 'max-w-md my-4 p-5'} text-center space-y-3 mx-auto shadow-lg`}
      style={{
        backgroundColor: uiTokens.sheetSurface,
        border: `1px solid ${accentColor}`,
        borderRadius: '18px',
        color: uiTokens.textPrimary,
      }}
    >
      <div className="flex justify-center">
        <span
          className="inline-flex items-center gap-1.5 px-3 py-1 text-[11px] font-semibold uppercase tracking-wide rounded-full"
          style={{
            backgroundColor: isAuthIssue ? uiTokens.amberMutedContainer : `${uiTokens.danger}1F`,
            border: `1px solid ${accentColor}`,
            color: accentColor,
          }}
        >
          {diagnostic.isUnlockable ? (
            <Lock className="w-3.5 h-3.5" aria-hidden="true" />
          ) : isAuthIssue ? (
            <AlertTriangle className="w-3.5 h-3.5" aria-hidden="true" />
          ) : (
            <ShieldAlert className="w-3.5 h-3.5" aria-hidden="true" />
          )}
          <span>
            {diagnostic.badgeLabel}
            {typeof diagnostic.pageNumber === 'number' ? ` · P${diagnostic.pageNumber + 1}` : ''}
          </span>
        </span>
      </div>

      <div className="text-[15px] font-semibold" style={{ color: uiTokens.textPrimary }}>
        {diagnostic.title}
      </div>

      <p className="text-xs leading-relaxed" style={{ color: uiTokens.textSecondary }}>
        {diagnostic.message}
      </p>

      <div
        className="px-3 py-2 text-[11px] rounded-xl"
        style={{
          backgroundColor: uiTokens.tileSurface,
          border: `1px solid ${uiTokens.divider}`,
          color: uiTokens.textSecondary,
        }}
      >
        {diagnostic.platformHint}
      </div>

      <div className="flex flex-wrap items-center justify-center gap-2.5 pt-1">
        {diagnostic.isUnlockable && onUnlockDocument && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-unlock-btn-${pageTagSuffix}`}
            onClick={onUnlockDocument}
            className="min-h-[44px] px-4 py-2 text-xs font-semibold rounded-xl inline-flex items-center gap-1.5 transition-opacity active:opacity-80"
            style={{
              backgroundColor: uiTokens.amberAccent,
              color: '#14161A',
            }}
          >
            <Lock className="w-3.5 h-3.5" aria-hidden="true" />
            <span>Unlock PDF</span>
          </button>
        )}

        {diagnostic.canRetry && onRetryRender && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-retry-btn-${pageTagSuffix}`}
            onClick={onRetryRender}
            className="min-h-[44px] px-4 py-2 text-xs font-semibold rounded-xl inline-flex items-center gap-1.5 transition-opacity active:opacity-80"
            style={{
              backgroundColor: uiTokens.tileSurface,
              border: `1px solid ${uiTokens.border}`,
              color: uiTokens.textPrimary,
            }}
          >
            <RefreshCw className="w-3.5 h-3.5" style={{ color: uiTokens.amberAccent }} aria-hidden="true" />
            <span>Retry</span>
          </button>
        )}

        {onBackToLibrary && (
          <button
            type="button"
            data-testid={`pdf-diagnostic-back-btn-${pageTagSuffix}`}
            onClick={onBackToLibrary}
            className="min-h-[44px] px-4 py-2 text-xs font-medium rounded-xl transition-opacity active:opacity-80"
            style={{
              backgroundColor: uiTokens.tileSurface,
              border: `1px solid ${uiTokens.divider}`,
              color: uiTokens.textSecondary,
            }}
          >
            Library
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
  const { isDark, colors } = useTheme();
  const isLightIos = !isDark && colors.bg !== PDF_READER_CHARCOAL_TOKENS.background;
  const uiTokens = resolvePdfAnnotationUiTokens(isLightIos);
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

  const canSubmit = Boolean(draft) && !busy;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.56)' }}
      onClick={cancelAndClear}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid={`${tagPrefix}-dialog`}
        className="w-full max-w-[460px] rounded-t-[28px] sm:rounded-[26px] overflow-hidden shadow-2xl"
        style={{
          backgroundColor: uiTokens.sheetSurface,
          border: `1px solid ${isBadPassword ? uiTokens.danger : uiTokens.border}`,
          color: uiTokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* iOS Sheet Grabber + Centered Title + Circular Close Pill */}
        <div
          className="flex flex-col items-center"
          style={{ borderBottom: `1px solid ${uiTokens.divider}` }}
        >
          <div
            className="mt-2 h-[5px] w-9 rounded-full"
            style={{ backgroundColor: `${uiTokens.textSecondary}60` }}
            aria-hidden="true"
          />
          <div className="relative w-full flex items-center justify-center px-3 py-1.5 min-h-[48px]">
            <h3
              className="text-[16px] font-semibold truncate px-12 text-center"
              style={{ color: uiTokens.textPrimary }}
            >
              {title}
            </h3>
            <button
              type="button"
              data-testid={`${tagPrefix}-close-btn`}
              onClick={cancelAndClear}
              className="absolute right-2 top-1/2 -translate-y-1/2 min-w-[44px] min-h-[44px] flex items-center justify-center"
              aria-label="Cancel password unlock"
            >
              <span
                className="w-8 h-8 rounded-full flex items-center justify-center"
                style={{ backgroundColor: uiTokens.tileSurface }}
              >
                <X className="w-4 h-4" style={{ color: uiTokens.textSecondary }} aria-hidden="true" />
              </span>
            </button>
          </div>
        </div>

        {/* Grouped Body */}
        <div className="px-4 py-3.5 space-y-3">
          <div
            className="rounded-[14px] overflow-hidden"
            style={{
              backgroundColor: uiTokens.tileSurface,
              border: `1px solid ${isBadPassword ? uiTokens.danger : uiTokens.divider}`,
            }}
          >
            <div
              className="flex items-center gap-2.5 px-3.5 py-2.5"
              style={{ borderBottom: `1px solid ${uiTokens.divider}` }}
            >
              <span
                className="w-[30px] h-[30px] rounded-full flex items-center justify-center shrink-0"
                style={{ backgroundColor: uiTokens.amberMutedContainer }}
              >
                <Lock className="w-4 h-4" style={{ color: uiTokens.amberAccent }} aria-hidden="true" />
              </span>
              <span
                className="text-[13.5px] font-semibold truncate"
                style={{ color: uiTokens.textPrimary }}
              >
                {documentName}
              </span>
            </div>
            <div
              className="px-3.5 py-2.5 text-xs"
              style={{
                color: isBadPassword ? uiTokens.danger : uiTokens.textSecondary,
                fontWeight: isBadPassword ? 500 : 400,
              }}
            >
              {message}
            </div>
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
              placeholder="Document password…"
              className="w-full min-h-[46px] pl-3.5 pr-12 py-2.5 text-[13.5px] rounded-xl outline-none"
              style={{
                backgroundColor: uiTokens.tileSurface,
                border: `1px solid ${isBadPassword ? uiTokens.danger : uiTokens.divider}`,
                color: uiTokens.textPrimary,
              }}
            />
            <button
              type="button"
              data-testid={`${tagPrefix}-reveal-btn`}
              onClick={() => setRevealPassword((v) => !v)}
              className="absolute right-0.5 top-1/2 -translate-y-1/2 min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg"
              aria-label={revealPassword ? 'Hide password' : 'Show password'}
            >
              {revealPassword ? (
                <EyeOff className="w-4 h-4" style={{ color: uiTokens.textSecondary }} aria-hidden="true" />
              ) : (
                <Eye className="w-4 h-4" style={{ color: uiTokens.textSecondary }} aria-hidden="true" />
              )}
            </button>
          </div>

          <p className="text-[11px] px-1" style={{ color: uiTokens.textSecondary }}>
            Kept in memory for this active session only — never saved to storage or logs.
          </p>

          <div className="flex items-center justify-end gap-2.5 pt-0.5">
            <button
              type="button"
              data-testid={`${tagPrefix}-cancel-btn`}
              onClick={cancelAndClear}
              className="min-h-[44px] px-4 py-2 text-[13.5px] font-medium rounded-xl transition-opacity active:opacity-75"
              style={{
                backgroundColor: 'transparent',
                color: uiTokens.textSecondary,
              }}
            >
              Cancel
            </button>
            <button
              type="button"
              data-testid={`${tagPrefix}-submit-btn`}
              disabled={!canSubmit}
              onClick={submitAndClear}
              className="min-h-[44px] px-5 py-2 text-[13.5px] font-semibold rounded-xl transition-opacity active:opacity-80 disabled:opacity-45"
              style={{
                backgroundColor: canSubmit ? uiTokens.amberAccent : uiTokens.tileSurface,
                color: canSubmit ? '#14161A' : uiTokens.textSecondary,
              }}
            >
              {busy ? 'Unlocking…' : confirmLabel}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
