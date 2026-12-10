import React, { useEffect, useState } from 'react';
import {
  ChevronDown,
  ChevronUp,
  FileText,
  Lock,
  Pin,
  Plus,
  RotateCcw,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import {
  stripDocumentExtension,
  type DocumentSession,
  type StudyDocumentRecord,
} from '../../types/studyDocs';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { StudyDocsIdbStore } from '../../data/studyDocsIdbStore';
import {
  renderStudyDocumentPage,
  type PageRenderLruCache,
} from '../../utils/pdfRendererAdapter';
import { PDF_READER_CHARCOAL_TOKENS } from '../../theme/pdfReaderTheme';

export interface PdfStudioTabSwitcherSheetProps {
  isOpen: boolean;
  openSessions: DocumentSession[];
  activeSessionId: string | null;
  documentsById: Map<string, StudyDocumentRecord>;
  closedSessionsCount: number;
  isTabBarHidden: boolean;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
  onToggleHideTabBar: () => void;
  onActivateTab: (sessionId: string) => void;
  onCloseTab: (sessionId: string) => void;
  onCloseOtherTabs: (sessionId: string) => void;
  onCloseAllTabs: () => void;
  onReopenLastClosed: () => void;
  onAddFromLibrary: () => void;
  onOpenFullTabManager: () => void;
  onDismiss: () => void;
}

const SwitcherCoverThumbnail: React.FC<{
  doc?: StudyDocumentRecord;
  title: string;
  isActive: boolean;
  thumbCache: PageRenderLruCache<HTMLCanvasElement>;
}> = ({ doc, title, isActive, thumbCache }) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;
  const [dataUrl, setDataUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!doc) {
      setDataUrl(null);
      return;
    }
    let cancelled = false;
    const controller = new AbortController();
    const loadCover = async () => {
      try {
        const stored = await StudyDocsIdbStore.getDocumentBlob(doc.storageRef);
        if (cancelled || !stored?.bytes) return;
        const rendered = await renderStudyDocumentPage({
          docId: doc.id,
          bytes: stored.bytes,
          mimeType: doc.mimeType,
          pageNumber: 0,
          targetWidthPx: 96,
          cache: thumbCache,
          signal: controller.signal,
        });
        if (cancelled || !rendered?.canvas) return;
        setDataUrl(rendered.canvas.toDataURL('image/png'));
      } catch {
        // Fallback icon stays visible if cover rendering is skipped or cancelled
      }
    };
    void loadCover();
    return () => {
      cancelled = true;
      controller.abort();
    };
  }, [doc, thumbCache]);

  return (
    <div
      className="w-[42px] h-[54px] rounded-md overflow-hidden flex items-center justify-center shrink-0 border"
      style={{
        backgroundColor: tokens.background,
        borderColor: isActive ? tokens.accentAmber : tokens.border,
      }}
    >
      {dataUrl ? (
        <img
          src={dataUrl}
          alt={`Cover of ${title}`}
          className="w-full h-full object-cover"
        />
      ) : (
        <FileText
          className="w-5 h-5"
          style={{ color: isActive ? tokens.accentAmber : tokens.textSecondary }}
        />
      )}
    </div>
  );
};

export const PdfStudioTabSwitcherSheet: React.FC<PdfStudioTabSwitcherSheetProps> = ({
  isOpen,
  openSessions,
  activeSessionId,
  documentsById,
  closedSessionsCount,
  isTabBarHidden,
  thumbCache,
  onToggleHideTabBar,
  onActivateTab,
  onCloseTab,
  onCloseOtherTabs,
  onCloseAllTabs,
  onReopenLastClosed,
  onAddFromLibrary,
  onOpenFullTabManager,
  onDismiss,
}) => {
  const tokens = PDF_READER_CHARCOAL_TOKENS;

  if (!isOpen) return null;

  const activeTargetId = activeSessionId ?? openSessions[0]?.sessionId ?? null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center p-3 sm:p-5 overflow-y-auto"
      style={{ backgroundColor: 'rgba(10, 12, 16, 0.7)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Open document tabs"
        data-testid="pdf-tab-switcher-sheet"
        className="w-full max-w-lg rounded-2xl border p-4 shadow-2xl space-y-3 mt-4"
        style={{
          backgroundColor: tokens.surfaceElevated,
          borderColor: tokens.border,
          color: tokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header + ^ Hide Tab Bar toggle */}
        <div className="flex items-center justify-between gap-2">
          <h3 className="text-base font-extrabold" style={{ color: tokens.textPrimary }}>
            Tabs ({openSessions.length})
          </h3>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              data-testid="pdf-hide-tab-bar-toggle"
              onClick={onToggleHideTabBar}
              className="min-h-[42px] px-3 rounded-xl border flex items-center gap-1.5 text-xs font-bold transition"
              style={{
                backgroundColor: isTabBarHidden
                  ? tokens.accentMutedContainer
                  : tokens.surfaceSubtle,
                borderColor: isTabBarHidden ? tokens.accentAmber : tokens.border,
                color: isTabBarHidden ? tokens.accentWarmYellow : tokens.textPrimary,
              }}
            >
              {isTabBarHidden ? (
                <ChevronDown className="w-4 h-4" style={{ color: tokens.accentAmber }} />
              ) : (
                <ChevronUp className="w-4 h-4" />
              )}
              <span>{isTabBarHidden ? 'Show Tab Bar' : 'Hide Tab Bar'}</span>
            </button>

            <button
              type="button"
              data-testid="pdf-tab-switcher-close-btn"
              onClick={onDismiss}
              aria-label="Close tab switcher"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl hover:bg-white/5"
              style={{ color: tokens.textPrimary }}
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Bulk Close & Quick Workspace Actions */}
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            data-testid="pdf-switcher-close-others-btn"
            disabled={openSessions.length <= 1 || !activeTargetId}
            onClick={() => {
              if (activeTargetId) onCloseOtherTabs(activeTargetId);
            }}
            className="min-h-[44px] px-3 rounded-xl border text-xs font-bold disabled:opacity-40 hover:bg-white/5 transition"
            style={{
              backgroundColor: tokens.surfaceSubtle,
              borderColor: tokens.border,
              color: tokens.textPrimary,
            }}
          >
            Close Other Tabs
          </button>

          <button
            type="button"
            data-testid="pdf-switcher-close-all-btn"
            disabled={openSessions.length === 0}
            onClick={onCloseAllTabs}
            className="min-h-[44px] px-3 rounded-xl border text-xs font-bold disabled:opacity-40 hover:bg-white/5 transition"
            style={{
              backgroundColor: tokens.surfaceSubtle,
              borderColor: 'rgba(248, 113, 113, 0.6)',
              color: tokens.danger,
            }}
          >
            Close all tabs
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            data-testid="pdf-switcher-add-btn"
            onClick={() => {
              onDismiss();
              onAddFromLibrary();
            }}
            className="min-h-[40px] px-3 rounded-xl border flex items-center gap-1.5 text-xs font-bold hover:bg-white/5"
            style={{
              backgroundColor: tokens.surfaceSubtle,
              borderColor: tokens.border,
              color: tokens.textPrimary,
            }}
          >
            <Plus className="w-4 h-4" style={{ color: tokens.accentAmber }} />
            <span>Open Doc</span>
          </button>

          {closedSessionsCount > 0 && (
            <button
              type="button"
              data-testid="pdf-switcher-reopen-btn"
              onClick={onReopenLastClosed}
              className="min-h-[40px] px-3 rounded-xl border flex items-center gap-1.5 text-xs font-bold hover:bg-white/5"
              style={{
                backgroundColor: tokens.surfaceSubtle,
                borderColor: tokens.border,
                color: tokens.textPrimary,
              }}
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Reopen</span>
            </button>
          )}

          <button
            type="button"
            data-testid="pdf-switcher-manage-btn"
            onClick={() => {
              onDismiss();
              onOpenFullTabManager();
            }}
            className="ml-auto min-h-[40px] px-3 rounded-xl border flex items-center gap-1.5 text-xs font-semibold hover:bg-white/5"
            style={{
              backgroundColor: tokens.surfaceSubtle,
              borderColor: tokens.border,
              color: tokens.textSecondary,
            }}
          >
            <SlidersHorizontal className="w-3.5 h-3.5" />
            <span>Organize</span>
          </button>
        </div>

        <div className="border-t pt-2" style={{ borderColor: tokens.borderSubtle }}>
          {openSessions.length === 0 ? (
            <div className="py-5 text-center text-xs" style={{ color: tokens.textSecondary }}>
              No open tabs right now.
            </div>
          ) : (
            <div className="max-h-[55dvh] overflow-y-auto space-y-2 pr-0.5">
              {openSessions.map((session) => {
                const doc = documentsById.get(session.documentId);
                const isActive = session.sessionId === activeSessionId;
                const displayTitle = stripDocumentExtension(
                  resolveTabDisplayTitle(session, doc)
                );
                const pageCount = Math.max(1, doc?.pageCount || 1);

                return (
                  <div
                    key={session.sessionId}
                    data-testid={`pdf-switcher-row-${session.sessionId}`}
                    className="flex items-center gap-2.5 p-2 rounded-xl border transition"
                    style={{
                      backgroundColor: isActive
                        ? tokens.accentMutedContainer
                        : tokens.surfaceSubtle,
                      borderColor: isActive ? tokens.accentAmber : tokens.border,
                    }}
                  >
                    <button
                      type="button"
                      onClick={() => {
                        onActivateTab(session.sessionId);
                        onDismiss();
                      }}
                      className="flex-1 min-w-0 flex items-center gap-2.5 text-left"
                    >
                      <SwitcherCoverThumbnail
                        doc={doc}
                        title={displayTitle}
                        isActive={isActive}
                        thumbCache={thumbCache}
                      />

                      <div className="min-w-0 flex-1 space-y-0.5">
                        <div className="flex items-center gap-1.5">
                          {session.isPinned && (
                            <Pin
                              className="w-3.5 h-3.5 shrink-0"
                              style={{ color: tokens.accentAmber }}
                            />
                          )}
                          {session.isLocked && (
                            <Lock
                              className="w-3.5 h-3.5 shrink-0"
                              style={{ color: tokens.textSecondary }}
                            />
                          )}
                          <span
                            data-testid={`pdf-switcher-title-${session.sessionId}`}
                            className="text-xs sm:text-[13px] truncate"
                            style={{
                              color: isActive
                                ? tokens.accentWarmYellow
                                : tokens.textPrimary,
                              fontWeight: isActive ? 800 : 600,
                            }}
                          >
                            {displayTitle}
                          </span>
                        </div>
                        <div
                          className="text-[11px] tabular-nums"
                          style={{
                            color: isActive ? tokens.accentAmber : tokens.textSecondary,
                          }}
                        >
                          Page {session.currentPage + 1} / {pageCount}
                          {isActive ? ' • Active' : ''}
                        </div>
                      </div>
                    </button>

                    <button
                      type="button"
                      data-testid={`pdf-switcher-close-${session.sessionId}`}
                      onClick={() => onCloseTab(session.sessionId)}
                      aria-label={`Close ${displayTitle}`}
                      className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg hover:bg-white/10 shrink-0"
                      style={{ color: tokens.textSecondary }}
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
