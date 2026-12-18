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
import {
  PDF_READER_CHARCOAL_TOKENS,
  resolvePdfAnnotationUiTokens,
} from '../../theme/pdfReaderTheme';

const IOS_SWITCH_GREEN = '#34C759';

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
  const uiTokens = resolvePdfAnnotationUiTokens(false);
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
      className="w-[40px] h-[52px] rounded-md overflow-hidden flex items-center justify-center shrink-0"
      style={{
        backgroundColor: uiTokens.sheetSurface,
        border: isActive ? `1.5px solid ${uiTokens.amberAccent}` : 'none',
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
          className="w-[18px] h-[18px]"
          style={{ color: isActive ? uiTokens.amberAccent : uiTokens.textSecondary }}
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
  const uiTokens = resolvePdfAnnotationUiTokens(false);

  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onDismiss();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onDismiss]);

  if (!isOpen) return null;

  const activeTargetId = activeSessionId ?? openSessions[0]?.sessionId ?? null;
  const canCloseOthers = openSessions.length > 1 && Boolean(activeTargetId);
  const canCloseAll = openSessions.length > 0;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4 backdrop-blur-[2px]"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.56)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Open document tabs"
        data-testid="pdf-tab-switcher-sheet"
        className="w-full max-w-[560px] max-h-[88dvh] flex flex-col overflow-hidden rounded-t-[28px] sm:rounded-[26px] shadow-2xl"
        style={{
          backgroundColor: uiTokens.sheetSurface,
          border: `1px solid ${uiTokens.border}`,
          color: uiTokens.textPrimary,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* iOS Grabber + Centered Title + Circular Close Pill */}
        <div className="shrink-0">
          <div className="flex justify-center pt-2">
            <div
              className="h-[5px] w-9 rounded-full"
              style={{ backgroundColor: uiTokens.textSecondary, opacity: 0.38 }}
            />
          </div>
          <div className="relative flex items-center justify-center px-3 py-1.5 min-h-[48px]">
            <h3
              className="text-[16px] font-semibold"
              style={{ color: uiTokens.textPrimary }}
            >
              Tabs ({openSessions.length})
            </h3>
            <button
              type="button"
              data-testid="pdf-tab-switcher-close-btn"
              onClick={onDismiss}
              aria-label="Close tab switcher"
              className="absolute right-2 min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl transition hover:opacity-80"
            >
              <span
                className="w-8 h-8 rounded-full flex items-center justify-center"
                style={{
                  backgroundColor: uiTokens.tileSurface,
                  color: uiTokens.textSecondary,
                }}
              >
                <X className="w-4 h-4" />
              </span>
            </button>
          </div>
          <div
            className="w-full"
            style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }}
          />
        </div>

        {/* Sheet Body */}
        <div className="flex-1 overflow-y-auto px-4 py-3 space-y-3">
          {/* Inset Grouped Controls Card */}
          <div
            className="overflow-hidden rounded-[14px]"
            style={{
              backgroundColor: uiTokens.tileSurface,
              border: '1px solid rgba(255,255,255,0.06)',
            }}
          >
            {/* `^ Hide Tab Bar` iOS Switch Row */}
            <button
              type="button"
              role="switch"
              aria-checked={isTabBarHidden}
              data-testid="pdf-hide-tab-bar-toggle"
              onClick={onToggleHideTabBar}
              className="w-full min-h-[48px] px-3.5 py-2 flex items-center justify-between gap-3 text-left transition hover:bg-white/[0.03]"
            >
              <span className="flex items-center gap-2.5 min-w-0">
                {isTabBarHidden ? (
                  <ChevronDown className="w-[18px] h-[18px] shrink-0" style={{ color: uiTokens.amberAccent }} />
                ) : (
                  <ChevronUp className="w-[18px] h-[18px] shrink-0" style={{ color: uiTokens.textSecondary }} />
                )}
                <span className="text-[13.5px] font-medium" style={{ color: uiTokens.textPrimary }}>
                  {isTabBarHidden ? 'Show Tab Bar' : 'Hide Tab Bar'}
                </span>
              </span>
              <span
                className="relative inline-flex h-[28px] w-[48px] shrink-0 items-center rounded-full p-[2px] transition-colors duration-200"
                style={{
                  backgroundColor: isTabBarHidden ? IOS_SWITCH_GREEN : uiTokens.trackInactive,
                }}
              >
                <span
                  className="inline-block h-[24px] w-[24px] rounded-full bg-white shadow transition-transform duration-200"
                  style={{
                    transform: isTabBarHidden ? 'translateX(20px)' : 'translateX(0px)',
                  }}
                />
              </span>
            </button>

            <div style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }} />

            {/* Quick Workspace Strip: Open | Reopen | Organize */}
            <div className="px-2.5 py-1.5 flex items-center gap-1.5">
              <button
                type="button"
                data-testid="pdf-switcher-add-btn"
                onClick={() => {
                  onDismiss();
                  onAddFromLibrary();
                }}
                className="flex-1 min-h-[44px] px-2 rounded-[10px] flex items-center justify-center gap-1.5 text-xs font-medium transition hover:opacity-85"
                style={{
                  backgroundColor: uiTokens.sheetSurface,
                  color: uiTokens.amberAccent,
                }}
              >
                <Plus className="w-4 h-4 shrink-0" />
                <span>Open</span>
              </button>

              {closedSessionsCount > 0 && (
                <button
                  type="button"
                  data-testid="pdf-switcher-reopen-btn"
                  onClick={onReopenLastClosed}
                  className="flex-1 min-h-[44px] px-2 rounded-[10px] flex items-center justify-center gap-1.5 text-xs font-medium transition hover:opacity-85"
                  style={{
                    backgroundColor: uiTokens.sheetSurface,
                    color: uiTokens.textPrimary,
                  }}
                >
                  <RotateCcw className="w-3.5 h-3.5 shrink-0" />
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
                className="flex-1 min-h-[44px] px-2 rounded-[10px] flex items-center justify-center gap-1.5 text-xs font-medium transition hover:opacity-85"
                style={{
                  backgroundColor: uiTokens.sheetSurface,
                  color: uiTokens.textSecondary,
                }}
              >
                <SlidersHorizontal className="w-3.5 h-3.5 shrink-0" />
                <span>Organize</span>
              </button>
            </div>

            <div style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }} />

            {/* Bulk Close Strip */}
            <div className="px-2.5 py-1.5 grid grid-cols-2 gap-2">
              <button
                type="button"
                data-testid="pdf-switcher-close-others-btn"
                disabled={!canCloseOthers}
                onClick={() => {
                  if (activeTargetId) onCloseOtherTabs(activeTargetId);
                }}
                className="min-h-[44px] px-2 rounded-[10px] text-xs font-medium disabled:opacity-40 transition hover:opacity-85 truncate"
                style={{
                  backgroundColor: uiTokens.sheetSurface,
                  color: uiTokens.textPrimary,
                }}
              >
                Close Other Tabs
              </button>

              <button
                type="button"
                data-testid="pdf-switcher-close-all-btn"
                disabled={!canCloseAll}
                onClick={onCloseAllTabs}
                className="min-h-[44px] px-2 rounded-[10px] text-xs font-semibold disabled:opacity-40 transition hover:opacity-85 truncate"
                style={{
                  backgroundColor: uiTokens.sheetSurface,
                  color: uiTokens.danger,
                }}
              >
                Close all tabs
              </button>
            </div>
          </div>

          {/* Open Tabs Inset Grouped List */}
          {openSessions.length === 0 ? (
            <div
              className="rounded-[14px] py-6 text-center text-[13px]"
              style={{
                backgroundColor: uiTokens.tileSurface,
                color: uiTokens.textSecondary,
              }}
            >
              No open tabs
            </div>
          ) : (
            <div
              className="max-h-[42dvh] overflow-y-auto rounded-[14px]"
              style={{
                backgroundColor: uiTokens.tileSurface,
                border: '1px solid rgba(255,255,255,0.06)',
              }}
            >
              {openSessions.map((session, idx) => {
                const doc = documentsById.get(session.documentId);
                const isActive = session.sessionId === activeSessionId;
                const displayTitle = stripDocumentExtension(
                  resolveTabDisplayTitle(session, doc)
                );
                const pageCount = Math.max(1, doc?.pageCount || 1);

                return (
                  <React.Fragment key={session.sessionId}>
                    {idx > 0 && (
                      <div style={{ height: '1px', backgroundColor: uiTokens.divider, opacity: 0.45 }} />
                    )}
                    <div
                      data-testid={`pdf-switcher-row-${session.sessionId}`}
                      className="flex items-center gap-2.5 pl-3 pr-1.5 py-2 transition"
                      style={{
                        backgroundColor: isActive ? uiTokens.amberMutedContainer : 'transparent',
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
                                style={{ color: uiTokens.amberAccent }}
                              />
                            )}
                            {session.isLocked && (
                              <Lock
                                className="w-3.5 h-3.5 shrink-0"
                                style={{ color: uiTokens.textSecondary }}
                              />
                            )}
                            <span
                              data-testid={`pdf-switcher-title-${session.sessionId}`}
                              className="text-[13.5px] truncate"
                              style={{
                                color: isActive ? uiTokens.amberAccent : uiTokens.textPrimary,
                                fontWeight: isActive ? 600 : 500,
                              }}
                            >
                              {displayTitle}
                            </span>
                          </div>
                          <div
                            className="text-[11.5px] tabular-nums"
                            style={{
                              color: isActive ? uiTokens.amberAccent : uiTokens.textSecondary,
                            }}
                          >
                            p. {session.currentPage + 1} / {pageCount}
                            {isActive ? ' · Active' : ''}
                          </div>
                        </div>
                      </button>

                      <button
                        type="button"
                        data-testid={`pdf-switcher-close-${session.sessionId}`}
                        onClick={() => onCloseTab(session.sessionId)}
                        aria-label={`Close ${displayTitle}`}
                        className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl shrink-0 transition hover:opacity-80"
                      >
                        <span
                          className="w-7 h-7 rounded-full flex items-center justify-center"
                          style={{
                            backgroundColor: uiTokens.sheetSurface,
                            color: uiTokens.textSecondary,
                          }}
                        >
                          <X className="w-3.5 h-3.5" />
                        </span>
                      </button>
                    </div>
                  </React.Fragment>
                );
              })}
            </div>
          )}

          {/* Sticky Amber Done Footer */}
          <button
            type="button"
            onClick={onDismiss}
            className="w-full min-h-[48px] rounded-[14px] text-sm font-semibold transition hover:opacity-90"
            style={{
              backgroundColor: tokens.accentAmber,
              color: tokens.onAccent,
            }}
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
