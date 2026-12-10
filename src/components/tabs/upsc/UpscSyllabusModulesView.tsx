import React, { useMemo } from 'react';
import {
  BookMarked,
  BookOpen,
  FileText,
  FolderOpen,
  Layers,
  Map,
  Quote,
  Scale,
} from 'lucide-react';
import { QuestionPaper } from '../../../types/exam';
import { StudyNoteRecord } from '../../../types/phase4';
import { StudyDocumentRecord } from '../../../types/studyDocs';
import { ActiveTab } from '../../../types/navigation';
import { UpscSyllabusModuleId } from '../../../types/upsc';
import { buildSyllabusModuleSummaries } from '../../../utils/upscWorkspaceEngine';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';

interface UpscSyllabusModulesViewProps {
  papers: QuestionPaper[];
  studyNotes: StudyNoteRecord[];
  studyDocuments: StudyDocumentRecord[];
  onSelectPaper: (paper: QuestionPaper) => void;
  onNavigateTab: (tab: ActiveTab) => void;
  onOpenKnowledgeNote: (noteId: string) => void;
  onOpenStudyDocument: (docId: string) => void;
  onOpenCreateModal: () => void;
}

const MODULE_ICONS: Record<UpscSyllabusModuleId, React.ReactNode> = {
  NCERT_6_12: <BookOpen className="w-5 h-5" />,
  CONSTITUTION_INDIA: <Scale className="w-5 h-5" />,
  MAPS_RIVERS: <Map className="w-5 h-5" />,
  CSAT_NOTES: <Layers className="w-5 h-5" />,
  MAINS_NOTES: <FileText className="w-5 h-5" />,
  QUOTES_BANK: <Quote className="w-5 h-5" />,
};

export const UpscSyllabusModulesView: React.FC<UpscSyllabusModulesViewProps> = ({
  papers,
  studyNotes,
  studyDocuments,
  onSelectPaper,
  onNavigateTab,
  onOpenKnowledgeNote,
  onOpenStudyDocument,
  onOpenCreateModal,
}) => {
  const { colors, tokens } = useTheme();

  const summaries = useMemo(
    () => buildSyllabusModuleSummaries(papers, studyNotes, studyDocuments),
    [papers, studyNotes, studyDocuments]
  );

  return (
    <div className="space-y-4">
      <div
        className="flex flex-wrap items-center justify-between gap-2"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div>
          <h4 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
            UPSC Syllabus &amp; Study Modules
          </h4>
          <p className="text-xs mt-0.5" style={{ color: colors.muted }}>
            Automatically indexes your imported question sets, Knowledge Studio notes, and study documents.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => onNavigateTab('pdf_studio')}
            className="min-h-[44px] px-3.5 py-2 text-xs font-bold border flex items-center gap-1.5"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FileText className="w-4 h-4" style={{ color: colors.teal }} />
            <span>Open PDF Studio</span>
          </button>
          <button
            type="button"
            onClick={() => onNavigateTab('knowledge_studio')}
            className="min-h-[44px] px-3.5 py-2 text-xs font-bold border flex items-center gap-1.5"
            style={{
              backgroundColor: colors.tealLight,
              borderColor: colors.teal,
              color: colors.tealDark,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <BookMarked className="w-4 h-4" />
            <span>Open Knowledge Studio</span>
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {summaries.map((mod) => {
          const totalItems =
            mod.matchingPapers.length + mod.matchingNotes.length + mod.matchingDocs.length;
          return (
            <div
              key={mod.moduleId}
              className="flex flex-col justify-between gap-3"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="space-y-2">
                <div className="flex items-start gap-3">
                  <div
                    className="w-10 h-10 flex items-center justify-center flex-shrink-0 border"
                    style={{
                      backgroundColor: colors.tealLight,
                      color: colors.tealDark,
                      borderColor: colors.border,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {MODULE_ICONS[mod.moduleId]}
                  </div>
                  <div className="min-w-0 flex-1">
                    <h5 className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
                      {mod.title}
                    </h5>
                    <p className="text-xs leading-snug mt-0.5" style={{ color: colors.muted }}>
                      {mod.subtitle}
                    </p>
                  </div>
                </div>

                <div className="flex flex-wrap gap-1.5 text-[0.6875rem] font-bold">
                  <span
                    className="px-2 py-0.5 border tabular-nums"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {mod.matchingPapers.length} Sets
                  </span>
                  <span
                    className="px-2 py-0.5 border tabular-nums"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {mod.matchingNotes.length} Notes
                  </span>
                  <span
                    className="px-2 py-0.5 border tabular-nums"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {mod.matchingDocs.length} Docs
                  </span>
                </div>

                {totalItems > 0 ? (
                  <div className="space-y-1.5 pt-1">
                    {mod.matchingPapers.slice(0, 2).map((p) => (
                      <button
                        key={p.metadata.id}
                        type="button"
                        onClick={() => {
                          onSelectPaper(p);
                          onNavigateTab('student_portal');
                        }}
                        className="w-full min-h-[40px] px-2.5 py-1.5 text-left text-xs font-semibold border flex items-center justify-between gap-2"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.border,
                          color: colors.inkBold,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <span className="truncate">{p.metadata.title}</span>
                        <span className="text-[0.65rem] flex-shrink-0" style={{ color: colors.tealDark }}>
                          {p.questions.length} Qs
                        </span>
                      </button>
                    ))}
                    {mod.matchingNotes.slice(0, 2).map((n) => (
                      <button
                        key={n.id}
                        type="button"
                        onClick={() => onOpenKnowledgeNote(n.id)}
                        className="w-full min-h-[40px] px-2.5 py-1.5 text-left text-xs font-semibold border flex items-center justify-between gap-2"
                        style={{
                          backgroundColor: colors.tealLight,
                          borderColor: colors.border,
                          color: colors.inkBold,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <span className="truncate">{n.title}</span>
                        <span className="text-[0.65rem] flex-shrink-0" style={{ color: colors.tealDark }}>
                          Note
                        </span>
                      </button>
                    ))}
                    {mod.matchingDocs.slice(0, 2).map((d) => (
                      <button
                        key={d.id}
                        type="button"
                        onClick={() => onOpenStudyDocument(d.id)}
                        className="w-full min-h-[40px] px-2.5 py-1.5 text-left text-xs font-semibold border flex items-center justify-between gap-2"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.teal,
                          color: colors.inkBold,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <span className="truncate">{d.title}</span>
                        <span className="text-[0.65rem] flex-shrink-0" style={{ color: colors.tealDark }}>
                          PDF/Img ({d.pageCount}p)
                        </span>
                      </button>
                    ))}
                  </div>
                ) : (
                  <p className="text-xs italic" style={{ color: colors.muted }}>
                    No matching imports tagged yet. Add sets or notes mentioning relevant keywords to populate this module.
                  </p>
                )}
              </div>

              <div className="flex flex-wrap gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => onNavigateTab('knowledge_studio')}
                  className="min-h-[44px] flex-1 px-3 py-1.5 text-xs font-bold border flex items-center justify-center gap-1.5"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <BookMarked className="w-3.5 h-3.5" />
                  <span>Notes</span>
                </button>
                <button
                  type="button"
                  onClick={() => (totalItems > 0 ? onNavigateTab('folders') : onOpenCreateModal())}
                  className="min-h-[44px] flex-1 px-3 py-1.5 text-xs font-bold border flex items-center justify-center gap-1.5"
                  style={{
                    backgroundColor: colors.tealLight,
                    borderColor: colors.teal,
                    color: colors.tealDark,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <FolderOpen className="w-3.5 h-3.5" />
                  <span>{totalItems > 0 ? 'Library' : 'Create Set'}</span>
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
