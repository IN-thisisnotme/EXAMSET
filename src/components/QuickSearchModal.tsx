import React, { useEffect, useMemo, useRef, useState } from 'react';
import { BookMarked, FileText, Search, StickyNote, X } from 'lucide-react';
import { QuestionPaper } from '../types/exam';
import { StudyNoteRecord } from '../types/phase4';
import { StudyDocumentRecord } from '../types/studyDocs';
import { useTheme } from '../theme/ThemeProvider';

interface QuickSearchModalProps {
  isOpen: boolean;
  papers: QuestionPaper[];
  studyDocuments: StudyDocumentRecord[];
  studyNotes: StudyNoteRecord[];
  onSelectPaper: (paper: QuestionPaper) => void;
  onOpenStudyDocument: (docId: string) => void;
  onOpenKnowledgeNote: (noteId: string) => void;
  onClose: () => void;
}

export const QuickSearchModal: React.FC<QuickSearchModalProps> = ({
  isOpen,
  papers,
  studyDocuments,
  studyNotes,
  onSelectPaper,
  onOpenStudyDocument,
  onOpenKnowledgeNote,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [query, setQuery] = useState<string>('');
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setQuery('');
    const timer = window.setTimeout(() => {
      inputRef.current?.focus();
    }, 30);
    return () => window.clearTimeout(timer);
  }, [isOpen]);

  const normalized = query.trim().toLowerCase();

  const matchedPapers = useMemo(() => {
    const list = !normalized
      ? papers.slice(0, 8)
      : papers.filter(
          (p) =>
            p.metadata.title.toLowerCase().includes(normalized) ||
            p.metadata.subject.toLowerCase().includes(normalized) ||
            p.metadata.topic.toLowerCase().includes(normalized)
        );
    return list.slice(0, 12);
  }, [papers, normalized]);

  const matchedDocs = useMemo(() => {
    const list = !normalized
      ? studyDocuments.slice(0, 6)
      : studyDocuments.filter(
          (d) =>
            d.title.toLowerCase().includes(normalized) ||
            (d.linkedSubject || '').toLowerCase().includes(normalized)
        );
    return list.slice(0, 10);
  }, [studyDocuments, normalized]);

  const matchedNotes = useMemo(() => {
    const list = !normalized
      ? studyNotes.slice(0, 6)
      : studyNotes.filter(
          (n) =>
            n.title.toLowerCase().includes(normalized) ||
            n.subject.toLowerCase().includes(normalized) ||
            (n.course || '').toLowerCase().includes(normalized) ||
            (n.customLabel || '').toLowerCase().includes(normalized)
        );
    return list.slice(0, 10);
  }, [studyNotes, normalized]);

  if (!isOpen) return null;

  const hasAny = matchedPapers.length > 0 || matchedDocs.length > 0 || matchedNotes.length > 0;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Search sets, documents, and notes"
      data-testid="quick-search-modal"
      className="fixed inset-0 z-[75] flex items-start justify-center p-3 sm:p-6 pt-[max(1.5rem,env(safe-area-inset-top))] bg-slate-950/55 backdrop-blur-sm es-modal-fade-in"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg border shadow-2xl overflow-hidden flex flex-col max-h-[82dvh]"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
          color: colors.ink,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          className="flex items-center gap-2 px-3 py-2.5 border-b"
          style={{ borderColor: colors.border }}
        >
          <Search className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search question sets, PDFs, or study notes..."
            className="flex-1 min-h-[44px] bg-transparent text-sm font-medium focus:outline-none"
            style={{ color: colors.inkBold }}
            aria-label="Search query"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg"
              style={{ color: colors.muted }}
              aria-label="Clear search query"
            >
              <X className="w-4 h-4" />
            </button>
          )}
          <button
            type="button"
            onClick={onClose}
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-lg border text-xs font-bold"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
            }}
            aria-label="Close search"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-3 space-y-4">
          {!hasAny && (
            <div className="py-10 text-center text-xs font-medium" style={{ color: colors.muted }}>
              {normalized
                ? `No matches found for "${query}".`
                : 'Your workspace is empty — create a Question Set or import a PDF in Library.'}
            </div>
          )}

          {matchedPapers.length > 0 && (
            <div className="space-y-1.5">
              <div
                className="text-[0.65rem] font-black uppercase tracking-wider px-1"
                style={{ color: colors.muted }}
              >
                Question Sets ({matchedPapers.length})
              </div>
              {matchedPapers.map((p) => (
                <button
                  key={p.metadata.id}
                  type="button"
                  onClick={() => {
                    onSelectPaper(p);
                    onClose();
                  }}
                  className="w-full min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 text-left border transition"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <FileText className="w-4 h-4 flex-shrink-0" style={{ color: colors.teal }} />
                    <div className="min-w-0">
                      <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                        {p.metadata.title}
                      </div>
                      <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                        {p.metadata.subject || 'General'} • {p.questions.length} Qs
                      </div>
                    </div>
                  </div>
                </button>
              ))}
            </div>
          )}

          {matchedDocs.length > 0 && (
            <div className="space-y-1.5">
              <div
                className="text-[0.65rem] font-black uppercase tracking-wider px-1"
                style={{ color: colors.muted }}
              >
                PDFs &amp; Docs ({matchedDocs.length})
              </div>
              {matchedDocs.map((d) => (
                <button
                  key={d.id}
                  type="button"
                  onClick={() => {
                    onOpenStudyDocument(d.id);
                    onClose();
                  }}
                  className="w-full min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 text-left border transition"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <BookMarked className="w-4 h-4 flex-shrink-0" style={{ color: colors.amber }} />
                    <div className="min-w-0">
                      <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                        {d.title}
                      </div>
                      <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                        {d.pageCount} pages{d.linkedSubject ? ` • ${d.linkedSubject}` : ''}
                      </div>
                    </div>
                  </div>
                </button>
              ))}
            </div>
          )}

          {matchedNotes.length > 0 && (
            <div className="space-y-1.5">
              <div
                className="text-[0.65rem] font-black uppercase tracking-wider px-1"
                style={{ color: colors.muted }}
              >
                Study Notes ({matchedNotes.length})
              </div>
              {matchedNotes.map((n) => (
                <button
                  key={n.id}
                  type="button"
                  onClick={() => {
                    onOpenKnowledgeNote(n.id);
                    onClose();
                  }}
                  className="w-full min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 text-left border transition"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <StickyNote className="w-4 h-4 flex-shrink-0" style={{ color: colors.tealDark }} />
                    <div className="min-w-0">
                      <div className="text-xs font-bold truncate" style={{ color: colors.inkBold }}>
                        {n.title}
                      </div>
                      <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                        {n.subject || 'General'}
                        {n.course ? ` • ${n.course}` : n.customLabel ? ` • ${n.customLabel}` : ''}
                      </div>
                    </div>
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default QuickSearchModal;
