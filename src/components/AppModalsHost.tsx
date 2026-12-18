import React from 'react';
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
import {
  IosHairlineDivider,
  IosInsetGroupCard,
  IosSheetHeader,
  IosSheetModal,
} from './IosPrimitives';

import { createRetryableLazy, LazySuspenseBoundary } from './LazyChunkErrorBoundary';

const ThemePaletteModal = createRetryableLazy(async () => {
  try {
    return await import('./ThemePaletteModal');
  } catch (err) {
    throw err;
  }
});
// [DEPRECATED 2026-12-03] Reason: Text Scaling & Typography live inside ThemePaletteModal (Style & Layout tab); retired duplicate standalone FontScaleModal. Restore if: standalone font-only dialog is needed.
// const FontScaleModal = React.lazy(() => import('./FontScaleModal'));
const InputModal = createRetryableLazy(async () => {
  try {
    return await import('./InputModal');
  } catch (err) {
    throw err;
  }
});
const BatchImportModal = createRetryableLazy(async () => {
  try {
    return await import('./BatchImportModal');
  } catch (err) {
    throw err;
  }
});
const EditMetadataModal = createRetryableLazy(async () => {
  try {
    return await import('./EditMetadataModal');
  } catch (err) {
    throw err;
  }
});
const AuditResolutionModal = createRetryableLazy(async () => {
  try {
    return await import('./AuditResolutionModal');
  } catch (err) {
    throw err;
  }
});
const ExamCountdownsModal = createRetryableLazy(async () => {
  try {
    return await import('./ExamCountdownsModal');
  } catch (err) {
    throw err;
  }
});
const StudyNoteEditorModal = createRetryableLazy(async () => {
  try {
    return await import('./StudyNoteEditorModal');
  } catch (err) {
    throw err;
  }
});
const VocabularyImportModal = createRetryableLazy(async () => {
  try {
    return await import('./VocabularyImportModal');
  } catch (err) {
    throw err;
  }
});
const VocabularyAuditModal = createRetryableLazy(async () => {
  try {
    return await import('./VocabularyAuditModal');
  } catch (err) {
    throw err;
  }
});
const HeadwordInboxModal = createRetryableLazy(async () => {
  try {
    return await import('./HeadwordInboxModal');
  } catch (err) {
    throw err;
  }
});
const AppGuideModal = createRetryableLazy(async () => {
  try {
    return await import('./AppGuideModal');
  } catch (err) {
    throw err;
  }
});
const QuickSearchModal = createRetryableLazy(async () => {
  try {
    return await import('./QuickSearchModal');
  } catch (err) {
    throw err;
  }
});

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
    <LazySuspenseBoundary label="dialog" fallback={null}>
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

      {/* [DEPRECATED 2026-12-13] Reason: Chunk 4B-2e Part 5 converted centered countdown dialog to native iOS bottom sheet while preserving Snooze/Dismiss callbacks. Restore if: centered dialog box is preferred.
      {activeCountdownAlert && (
        <div className="fixed inset-0 z-[70] flex items-center justify-center p-4">...</div>
      )} */}
      {activeCountdownAlert && (
        <IosSheetModal
          isOpen={Boolean(activeCountdownAlert)}
          onClose={onDismissCountdownAlert}
          title={activeCountdownAlert.title}
          maxWidthClass="max-w-md"
          testId="in-app-countdown-alert-sheet"
        >
          <IosSheetHeader
            title={activeCountdownAlert.title}
            onClose={onDismissCountdownAlert}
          />
          <div className="overflow-y-auto px-4 py-4 space-y-3">
            <IosInsetGroupCard className="p-3.5 space-y-2.5">
              <div className="flex items-center gap-2.5">
                <div
                  className="w-9 h-9 rounded-[10px] flex items-center justify-center flex-shrink-0"
                  style={{
                    backgroundColor: colors.tealLight,
                    color: colors.teal,
                  }}
                >
                  <Bell className="w-[18px] h-[18px]" />
                </div>
                <div
                  className="text-[13px] font-semibold"
                  style={{ color: colors.tealDark }}
                >
                  {activeCountdownAlert.stage === 'EARLY'
                    ? `Countdown Alert — in ${formatLeadDuration(activeCountdownAlert.leadMinutes)}`
                    : activeCountdownAlert.stage === 'ZERO'
                    ? 'Countdown Reached — Starting Now!'
                    : 'Snoozed Countdown Reminder'}
                </div>
              </div>

              {activeCountdownAlert.customMessage && (
                <div
                  className="p-2.5 rounded-[10px] text-[13px] font-medium border"
                  style={{
                    backgroundColor: colors.tealLight,
                    borderColor: colors.teal,
                    color: colors.inkBold,
                  }}
                >
                  {activeCountdownAlert.customMessage}
                </div>
              )}

              <IosHairlineDivider />

              <div className="text-xs" style={{ color: colors.muted }}>
                Scheduled: {activeCountdownAlert.scheduleText}
              </div>
            </IosInsetGroupCard>

            <div className="flex items-center gap-2.5">
              <button
                type="button"
                onClick={() => onSnoozeCountdownAlert(activeCountdownAlert, 10)}
                className="flex-1 min-h-[48px] px-4 py-2 rounded-[12px] text-xs font-semibold border transition"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                Snooze 10m
              </button>
              <button
                type="button"
                onClick={onDismissCountdownAlert}
                className="flex-1 min-h-[48px] px-4 py-2 rounded-[12px] text-xs font-bold transition"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  transitionDuration: `${tokens.motionMs(160)}ms`,
                }}
              >
                Dismiss
              </button>
            </div>
          </div>
        </IosSheetModal>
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
    </LazySuspenseBoundary>
  );
};
