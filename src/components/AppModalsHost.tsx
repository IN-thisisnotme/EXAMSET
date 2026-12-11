import React, { Suspense } from 'react';
import { Bell } from 'lucide-react';
import { ExamCountdownTarget, FolderItem, QuestionPaper } from '../types/exam';
import {
  HeadwordQueueItem,
  KnowledgeCollectionType,
  KnowledgeCoursesMap,
  StudyNoteRecord,
  VocabularyDeck,
} from '../types/phase4';
import { type StudyDocumentRecord } from '../types/studyDocs';
import { type GuideDestination } from '../types/phase5';
import { type ExamMode, type UpscPaperTarget, type UpscProfileState } from '../types/upsc';
import { formatLeadDuration, type FiredCountdownAlert } from '../utils/countdownAlertEngine';
import { useTheme } from '../theme/ThemeProvider';

const ThemePaletteModal = React.lazy(() => import('./ThemePaletteModal'));
// [DEPRECATED 2026-12-03] Reason: Text Scaling & Typography live inside ThemePaletteModal (Style & Layout tab); retired duplicate standalone FontScaleModal. Restore if: standalone font-only dialog is needed.
// const FontScaleModal = React.lazy(() => import('./FontScaleModal'));
const InputModal = React.lazy(() => import('./InputModal'));
const BatchImportModal = React.lazy(() => import('./BatchImportModal'));
const EditMetadataModal = React.lazy(() => import('./EditMetadataModal'));
const AuditResolutionModal = React.lazy(() => import('./AuditResolutionModal'));
const ExamCountdownsModal = React.lazy(() => import('./ExamCountdownsModal'));
const StudyNoteEditorModal = React.lazy(() => import('./StudyNoteEditorModal'));
const VocabularyImportModal = React.lazy(() => import('./VocabularyImportModal'));
const VocabularyAuditModal = React.lazy(() => import('./VocabularyAuditModal'));
const HeadwordInboxModal = React.lazy(() => import('./HeadwordInboxModal'));
const AppGuideModal = React.lazy(() => import('./AppGuideModal'));
const QuickSearchModal = React.lazy(() => import('./QuickSearchModal'));

export interface AppModalsHostProps {
  papers: QuestionPaper[];
  currentPaper: QuestionPaper | null;
  folders: FolderItem[];
  countdowns: ExamCountdownTarget[];
  defaultCountdownLeadMinutes: number;
  activeCountdownAlert: FiredCountdownAlert | null;
  studyNotes: StudyNoteRecord[];
  knowledgeCourses: KnowledgeCoursesMap;
  vocabDecks: VocabularyDeck[];
  englishVariant: string;
  headwordInbox: HeadwordQueueItem[];
  dismissedHeadwords: string[];

  showThemeModal: boolean;
  themeModalInitialTab?: 'THEMES' | 'STYLE';
  examMode?: ExamMode;
  upscProfileState?: UpscProfileState;
  onSaveWorkspaceModeSettings?: (
    mode: ExamMode,
    targetYear: number,
    preferredPaper: UpscPaperTarget
  ) => void;
  onCloseThemeModal: () => void;
  // [DEPRECATED 2026-12-03] Reason: Unified typography trigger routes into ThemePaletteModal(initialTab='STYLE'). Retained as optional no-op prop for compatibility.
  showFontModal?: boolean;
  onCloseFontModal?: () => void;
  showCreateModal: boolean;
  createDefaultFolderId: string;
  createInitialText: string;
  onCreatePaper: (paper: QuestionPaper) => void;
  onCloseCreateModal: () => void;
  showBatchImportModal: boolean;
  onImportBatch: (papers: QuestionPaper[]) => void;
  onCloseBatchImportModal: () => void;
  editingMetadataPaper: QuestionPaper | null;
  onSaveMetadata: (updated: QuestionPaper) => void;
  onCloseEditMetadata: () => void;
  showAuditModal: boolean;
  onUpdateAuditedPaper: (updated: QuestionPaper) => void;
  onCloseAuditModal: () => void;
  showCountdownsModal: boolean;
  onSaveDefaultLeadMinutes: (minutes: number) => void;
  onSaveCountdowns: (next: ExamCountdownTarget[]) => void;
  onCloseCountdownsModal: () => void;
  onSnoozeCountdownAlert: (alert: FiredCountdownAlert, minutes?: number) => void;
  onDismissCountdownAlert: () => void;
  showStudyNoteModal: boolean;
  editingStudyNote: StudyNoteRecord | null;
  studyNotePrefill: {
    collectionType?: KnowledgeCollectionType;
    course?: string;
    subject?: string;
    topic?: string;
  } | null;
  onSaveStudyNote: (note: StudyNoteRecord) => void;
  onRegisterStudyNoteCloseRequest: (fn: (() => void) | null) => void;
  onCloseStudyNoteModal: () => void;
  showVocabImportModal: boolean;
  vocabImportDefaultLang: string;
  onCompleteVocabImport: (updatedDecks: VocabularyDeck[], msg: string) => void;
  onCloseVocabImportModal: () => void;
  auditVocabDeck: VocabularyDeck | null;
  onUpdateAuditedVocabDeck: (updated: VocabularyDeck) => void;
  onCloseVocabAuditModal: () => void;
  showHeadwordInboxModal: boolean;
  onSaveHeadwordInbox: (items: HeadwordQueueItem[]) => void;
  onDismissHeadwordKey: (compositeKey: string, itemId: string) => void;
  onCloseHeadwordInboxModal: () => void;
  showAppGuideModal: boolean;
  onCloseAppGuideModal: () => void;
  onNavigateDestination: (dest: GuideDestination) => void;
  studyDocuments?: StudyDocumentRecord[];
  showSearchModal?: boolean;
  onCloseSearchModal?: () => void;
  onSelectPaperFromSearch?: (paper: QuestionPaper) => void;
  onOpenStudyDocFromSearch?: (docId: string) => void;
  onOpenStudyNoteFromSearch?: (noteId: string) => void;
}

export const AppModalsHost: React.FC<AppModalsHostProps> = ({
  papers,
  currentPaper,
  folders,
  countdowns,
  defaultCountdownLeadMinutes,
  activeCountdownAlert,
  studyNotes,
  knowledgeCourses,
  vocabDecks,
  englishVariant,
  headwordInbox,
  dismissedHeadwords,
  showThemeModal,
  themeModalInitialTab = 'THEMES',
  examMode,
  upscProfileState,
  onSaveWorkspaceModeSettings,
  onCloseThemeModal,
  showCreateModal,
  createDefaultFolderId,
  createInitialText,
  onCreatePaper,
  onCloseCreateModal,
  showBatchImportModal,
  onImportBatch,
  onCloseBatchImportModal,
  editingMetadataPaper,
  onSaveMetadata,
  onCloseEditMetadata,
  showAuditModal,
  onUpdateAuditedPaper,
  onCloseAuditModal,
  showCountdownsModal,
  onSaveDefaultLeadMinutes,
  onSaveCountdowns,
  onCloseCountdownsModal,
  onSnoozeCountdownAlert,
  onDismissCountdownAlert,
  showStudyNoteModal,
  editingStudyNote,
  studyNotePrefill,
  onSaveStudyNote,
  onRegisterStudyNoteCloseRequest,
  onCloseStudyNoteModal,
  showVocabImportModal,
  vocabImportDefaultLang,
  onCompleteVocabImport,
  onCloseVocabImportModal,
  auditVocabDeck,
  onUpdateAuditedVocabDeck,
  onCloseVocabAuditModal,
  showHeadwordInboxModal,
  onSaveHeadwordInbox,
  onDismissHeadwordKey,
  onCloseHeadwordInboxModal,
  showAppGuideModal,
  onCloseAppGuideModal,
  onNavigateDestination,
  studyDocuments = [],
  showSearchModal = false,
  onCloseSearchModal,
  onSelectPaperFromSearch,
  onOpenStudyDocFromSearch,
  onOpenStudyNoteFromSearch,
}) => {
  const { colors, tokens } = useTheme();

  return (
    <Suspense fallback={null}>
      {showThemeModal && (
        <ThemePaletteModal
          isOpen={showThemeModal}
          onClose={onCloseThemeModal}
          initialTab={themeModalInitialTab}
          examMode={examMode}
          upscProfileState={upscProfileState}
          onSaveWorkspaceModeSettings={onSaveWorkspaceModeSettings}
        />
      )}
      {/* [DEPRECATED 2026-12-03] Reason: Retired duplicate FontScaleModal; ThemePaletteModal(initialTab='STYLE') handles typeface & scaling in one studio. Restore if: standalone scale modal is desired.
      {showFontModal && (
        <FontScaleModal isOpen={showFontModal} onClose={onCloseFontModal} />
      )} */}

      {showCreateModal && (
        <InputModal
          isOpen={showCreateModal}
          folders={folders}
          existingPapers={papers}
          defaultFolderId={createDefaultFolderId}
          initialText={createInitialText}
          onCreatePaper={onCreatePaper}
          onClose={onCloseCreateModal}
        />
      )}

      {showBatchImportModal && (
        <BatchImportModal
          isOpen={showBatchImportModal}
          folders={folders}
          existingPapers={papers}
          defaultFolderId={currentPaper?.metadata.folderId || 'default'}
          onImportBatch={onImportBatch}
          onClose={onCloseBatchImportModal}
        />
      )}

      {editingMetadataPaper && (
        <EditMetadataModal
          isOpen={Boolean(editingMetadataPaper)}
          paper={editingMetadataPaper}
          folders={folders}
          existingPapers={papers}
          onSaveMetadata={onSaveMetadata}
          onClose={onCloseEditMetadata}
        />
      )}

      {showAuditModal && currentPaper && (
        <AuditResolutionModal
          isOpen={showAuditModal}
          paper={currentPaper}
          onUpdatePaper={onUpdateAuditedPaper}
          onClose={onCloseAuditModal}
        />
      )}

      {showCountdownsModal && (
        <ExamCountdownsModal
          isOpen={showCountdownsModal}
          countdowns={countdowns}
          defaultLeadMinutes={defaultCountdownLeadMinutes}
          onSaveDefaultLeadMinutes={onSaveDefaultLeadMinutes}
          onSaveCountdowns={onSaveCountdowns}
          onClose={onCloseCountdownsModal}
        />
      )}

      {activeCountdownAlert && (
        <div
          className="fixed inset-0 z-[70] flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.65)' }}
          onClick={onDismissCountdownAlert}
        >
          <div
            className="w-full max-w-md shadow-2xl space-y-3"
            style={{
              backgroundColor: colors.surface,
              border: `2px solid ${colors.teal}`,
              borderRadius: `${tokens.dialogRadiusPx}px`,
              padding: `${tokens.cardPaddingYPx + 4}px ${tokens.cardPaddingXPx + 4}px`,
              color: colors.ink,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start gap-3">
              <div
                className="w-10 h-10 flex items-center justify-center flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Bell className="w-5 h-5" />
              </div>
              <div className="min-w-0 flex-1">
                <div
                  className="text-xs font-bold uppercase tracking-wide"
                  style={{ color: colors.tealDark }}
                >
                  {activeCountdownAlert.stage === 'EARLY'
                    ? `Countdown Alert — in ${formatLeadDuration(activeCountdownAlert.leadMinutes)}`
                    : activeCountdownAlert.stage === 'ZERO'
                    ? 'Countdown Reached — Starting Now!'
                    : 'Snoozed Countdown Reminder'}
                </div>
                <h3 className="text-base font-extrabold mt-0.5 break-words" style={{ color: colors.inkBold }}>
                  {activeCountdownAlert.title}
                </h3>
              </div>
            </div>

            {activeCountdownAlert.customMessage && (
              <div
                className="p-3 text-sm font-medium border"
                style={{
                  backgroundColor: colors.tealLight,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  color: colors.inkBold,
                }}
              >
                {activeCountdownAlert.customMessage}
              </div>
            )}

            <div className="text-xs" style={{ color: colors.muted }}>
              Scheduled: {activeCountdownAlert.scheduleText}
            </div>

            <div className="flex items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => onSnoozeCountdownAlert(activeCountdownAlert, 10)}
                className="min-h-[44px] px-4 py-2 text-xs font-bold border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  color: colors.inkBold,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                Snooze 10m
              </button>
              <button
                type="button"
                onClick={onDismissCountdownAlert}
                className="min-h-[44px] px-4 py-2 text-xs font-bold transition"
                style={{
                  backgroundColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  color: colors.onAccentText,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                Dismiss
              </button>
            </div>
          </div>
        </div>
      )}

      {showStudyNoteModal && (
        <StudyNoteEditorModal
          isOpen={showStudyNoteModal}
          initialNote={editingStudyNote}
          prefill={studyNotePrefill}
          papers={papers}
          folders={folders}
          registeredCoursesMap={knowledgeCourses}
          existingNotes={studyNotes}
          onSaveNote={onSaveStudyNote}
          onRegisterCloseRequest={onRegisterStudyNoteCloseRequest}
          onClose={onCloseStudyNoteModal}
        />
      )}

      {showVocabImportModal && (
        <VocabularyImportModal
          isOpen={showVocabImportModal}
          decks={vocabDecks}
          defaultLanguage={vocabImportDefaultLang}
          defaultEnglishVariant={englishVariant}
          onCompleteImport={onCompleteVocabImport}
          onClose={onCloseVocabImportModal}
        />
      )}

      {auditVocabDeck && (
        <VocabularyAuditModal
          isOpen={Boolean(auditVocabDeck)}
          deck={vocabDecks.find((d) => d.id === auditVocabDeck.id) || auditVocabDeck}
          allDecks={vocabDecks}
          englishVariant={englishVariant}
          onUpdateDeck={onUpdateAuditedVocabDeck}
          onClose={onCloseVocabAuditModal}
        />
      )}

      {showHeadwordInboxModal && (
        <HeadwordInboxModal
          isOpen={showHeadwordInboxModal}
          inbox={headwordInbox}
          dismissedKeys={dismissedHeadwords}
          decks={vocabDecks}
          defaultEnglishVariant={englishVariant}
          onSaveInbox={onSaveHeadwordInbox}
          onDismissKey={onDismissHeadwordKey}
          onClose={onCloseHeadwordInboxModal}
        />
      )}

      {showAppGuideModal && (
        <AppGuideModal
          isOpen={showAppGuideModal}
          onClose={onCloseAppGuideModal}
          onNavigateDestination={onNavigateDestination}
        />
      )}

      {showSearchModal && onCloseSearchModal && (
        <QuickSearchModal
          isOpen={showSearchModal}
          papers={papers}
          studyDocuments={studyDocuments}
          studyNotes={studyNotes}
          onSelectPaper={(paper) => onSelectPaperFromSearch?.(paper)}
          onOpenStudyDocument={(docId) => onOpenStudyDocFromSearch?.(docId)}
          onOpenKnowledgeNote={(noteId) => onOpenStudyNoteFromSearch?.(noteId)}
          onClose={onCloseSearchModal}
        />
      )}
    </Suspense>
  );
};
