import React, { useMemo, useRef, useState } from 'react';
import {
  Bookmark,
  CopyCheck,
  Edit3,
  FileImage,
  FileText,
  Folder,
  FolderOpen,
  Layers,
  Search,
  Settings,
  Tag,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import {
  createDefaultBottomQuickActionConfig,
  detectAndValidateDocumentSignature,
  formatBytesHuman,
  getStudyDocProgressPercent,
  normalizeStudyDocBookmarks,
  type ImportQuotaState,
  type LimitExceededDetails,
  type PdfWorkspacePolicyPrefs,
  type ReadingAppearance,
  type ReadingMode,
  type StudyDocumentRecord,
} from '../../types/studyDocs';
import { StudyDocsIdbStore } from '../../data/studyDocsIdbStore';
import {
  probeStudyDocument,
  sanitizeWebErrorNoSecrets,
  StudyDocRenderError,
} from '../../utils/pdfRendererAdapter';
import {
  checkImportPreflight,
  estimateAvailableStorageBytes,
  getDefaultReadingAppearance,
  getDefaultReadingMode,
  getPdfImportQuotaState,
  getPdfWorkspacePolicyPrefs,
  getPresetLimitBytes,
  savePdfImportQuotaState,
  savePdfWorkspacePolicyPrefs,
  setDefaultReadingAppearance,
  setDefaultReadingMode,
} from '../../utils/pdfImportPolicy';
import { UPSC_PRELIMS_SUBJECTS } from '../../types/upsc';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import { createRetryableLazy, LazySuspenseBoundary } from '../LazyChunkErrorBoundary';

const LazyPdfStudioSettingsModal = createRetryableLazy(async () => {
  try {
    const m = await import('./PdfStudioSettingsModal');
    return { default: m.PdfStudioSettingsModal };
  } catch (err) {
    throw err;
  }
});
import { PdfStudioLimitModal } from './PdfStudioLimitModal';
import { PdfStudioPasswordModal } from './PdfStudioDiagnosticUi';
import {
  IosHairlineDivider,
  IosInsetGroupCard,
  IosSheetHeader,
  IosSheetModal,
} from '../IosPrimitives';
import {
  ALL_FOLDERS_FILTER,
  UNFILED_FILTER,
  listFolders,
  matchesFolderFilter,
  normalizeFolderName,
  planFolderRename,
  sortStudyDocs,
  type StudyDocSortMode,
} from '../../utils/studyDocFolders';

interface PendingDuplicateImport {
  bytes: Uint8Array;
  fileName: string;
  mimeType: string;
  pageCount: number;
  existing: StudyDocumentRecord;
}

interface PendingPasswordImport {
  bytes: Uint8Array;
  file: File;
  mimeType: 'application/pdf';
  errorMsg?: string;
  isBadPassword: boolean;
  attemptNonce: number;
}

interface PdfStudioLibraryViewProps {
  documents: StudyDocumentRecord[];
  onOpenDocument: (doc: StudyDocumentRecord, options?: { sessionPassword?: string }) => void;
  onRefreshDocuments: () => Promise<void>;
  onNotify?: (msg: string) => void;
  openTabCount?: number;
  activeTabTitle?: string;
  onResumeWorkspace?: () => void;
  workspacePresetsCount?: number;
  onOpenGroupsAndPresets?: () => void;
  onPrefetchStudioReader?: () => void;
}

const SUGGESTED_SUBJECT_TAGS = [
  ...UPSC_PRELIMS_SUBJECTS.map((s) => s.name),
  'NCERT (6-12)',
  'Constitution & Polity',
  'Maps & Rivers',
  'Mains Notes',
  'Quotes Bank',
];

async function readFileBytesWithProgress(
  file: File,
  signal: AbortSignal,
  onProgress: (loadedBytes: number, totalBytes: number) => void
): Promise<Uint8Array> {
  const total = Math.max(0, file.size || 0);
  if (typeof file.stream === 'function') {
    const reader = file.stream().getReader();
    const chunks: Uint8Array[] = [];
    let loaded = 0;
    try {
      while (true) {
        if (signal.aborted) {
          await reader.cancel().catch(() => undefined);
          throw new DOMException('Import cancelled.', 'AbortError');
        }
        const { done, value } = await reader.read();
        if (done) break;
        if (value && value.byteLength > 0) {
          chunks.push(value);
          loaded += value.byteLength;
          onProgress(loaded, total || loaded);
        }
      }
    } catch (err) {
      await reader.cancel().catch(() => undefined);
      throw err;
    }
    const merged = new Uint8Array(loaded);
    let offset = 0;
    for (const chunk of chunks) {
      merged.set(chunk, offset);
      offset += chunk.byteLength;
    }
    return merged;
  }

  // Fallback for environments without Blob.stream()
  const sliceSize = 1024 * 1024;
  const result = new Uint8Array(total);
  let offset = 0;
  while (offset < total) {
    if (signal.aborted) {
      throw new DOMException('Import cancelled.', 'AbortError');
    }
    const end = Math.min(total, offset + sliceSize);
    const buf = await file.slice(offset, end).arrayBuffer();
    const view = new Uint8Array(buf);
    result.set(view, offset);
    offset += view.byteLength;
    onProgress(offset, total);
  }
  return result;
}

export const PdfStudioLibraryView: React.FC<PdfStudioLibraryViewProps> = ({
  documents,
  onOpenDocument,
  onRefreshDocuments,
  onNotify,
  openTabCount = 0,
  activeTabTitle,
  onResumeWorkspace,
  workspacePresetsCount = 0,
  onOpenGroupsAndPresets,
  onPrefetchStudioReader,
}) => {
  const { colors, tokens } = useTheme();
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const importAbortRef = useRef<AbortController | null>(null);

  const [isDragging, setIsDragging] = useState(false);
  const [importing, setImporting] = useState(false);
  const [importProgress, setImportProgress] = useState<{
    loadedBytes: number;
    totalBytes: number;
    phase: string;
    fileName: string;
  } | null>(null);
  const [importError, setImportError] = useState<string | null>(null);
  const [importSubject, setImportSubject] = useState<string>('');
  const [pendingDuplicate, setPendingDuplicate] = useState<PendingDuplicateImport | null>(null);
  const [pendingPassword, setPendingPassword] = useState<PendingPasswordImport | null>(null);

  // Stage 1: Import Policy & Quota state
  const [quotaState, setQuotaState] = useState<ImportQuotaState>(() => getPdfImportQuotaState());
  const [defaultAppearance, setDefaultAppearance] = useState<ReadingAppearance>(() =>
    getDefaultReadingAppearance()
  );
  const [defaultReadingMode, setDefaultReadingMode] = useState<ReadingMode>(() =>
    getDefaultReadingMode()
  );
  const [workspacePolicyPrefs, setWorkspacePolicyPrefs] = useState<PdfWorkspacePolicyPrefs>(() =>
    getPdfWorkspacePolicyPrefs()
  );
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [limitExceededDetails, setLimitExceededDetails] = useState<LimitExceededDetails | null>(null);
  const [pendingLimitFile, setPendingLimitFile] = useState<File | null>(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [subjectFilter, setSubjectFilter] = useState<string>('ALL');

  const [editingDoc, setEditingDoc] = useState<StudyDocumentRecord | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editSubject, setEditSubject] = useState('');

  const [confirmDeleteDoc, setConfirmDeleteDoc] = useState<StudyDocumentRecord | null>(null);

  const [sortMode, setSortMode] = useState<StudyDocSortMode>('RECENT');
  const [folderManagerOpen, setFolderManagerOpen] = useState(false);
  const [renamingFolder, setRenamingFolder] = useState<string | null>(null);
  const [renameValue, setRenameValue] = useState('');

  // Folders are user-owned subject tags (no auto-filing): see utils/studyDocFolders.ts.
  const folders = useMemo(() => listFolders(documents), [documents]);
  const availableSubjects = useMemo(() => folders.map((f) => f.name), [folders]);
  const unfiledCount = useMemo(
    () => documents.filter((d) => matchesFolderFilter(d, UNFILED_FILTER)).length,
    [documents]
  );

  const filteredDocs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const matched = documents.filter((doc) => {
      if (!matchesFolderFilter(doc, subjectFilter)) return false;
      if (!q) return true;
      return (
        doc.title.toLowerCase().includes(q) ||
        doc.linkedSubject.toLowerCase().includes(q) ||
        doc.mimeType.toLowerCase().includes(q)
      );
    });
    return sortStudyDocs(matched, sortMode);
  }, [documents, searchQuery, subjectFilter, sortMode]);

  const finalizeBytesImport = async (params: {
    bytes: Uint8Array;
    file: File;
    mimeType: 'application/pdf' | 'image/png' | 'image/jpeg' | 'image/webp';
    password?: string;
    signal?: AbortSignal;
  }) => {
    const { bytes, file, mimeType, password, signal } = params;
    setImportProgress({
      loadedBytes: bytes.byteLength,
      totalBytes: bytes.byteLength,
      phase: 'Verifying structure & page count…',
      fileName: file.name,
    });

    const probe = await probeStudyDocument(bytes, mimeType, password);
    if (signal?.aborted) {
      throw new DOMException('Import cancelled.', 'AbortError');
    }

    setImportProgress({
      loadedBytes: bytes.byteLength,
      totalBytes: bytes.byteLength,
      phase: 'Writing chunked offline storage…',
      fileName: file.name,
    });

    const effectiveCap = getPresetLimitBytes(
      quotaState.policyPreset,
      quotaState.customPerFileLimitBytes
    );
    const res = await StudyDocsIdbStore.importDocumentBytes({
      bytes,
      fileName: file.name,
      declaredMimeType: mimeType,
      pageCount: probe.pageCount,
      linkedSubject: importSubject.trim(),
      allowDuplicate: false,
      maxBytes: Math.max(effectiveCap, bytes.byteLength),
    });

    if (res.status === 'DUPLICATE') {
      setPendingDuplicate({
        bytes,
        fileName: file.name,
        mimeType,
        pageCount: probe.pageCount,
        existing: res.existing,
      });
      return;
    }

    // Apply Studio default reading mode & appearance cleanly on new imports
    const nextPrefs = {
      ...res.record.viewerPrefs,
      readingMode: defaultReadingMode,
      readingAppearance: defaultAppearance,
    };
    const updatedRec =
      (await StudyDocsIdbStore.updateDocumentMetadata(res.record.id, { viewerPrefs: nextPrefs })) || {
        ...res.record,
        viewerPrefs: nextPrefs,
      };

    // [DEPRECATED 2026-12-13] Reason: Monthly quota usage counter retired with Monthly Budget removal.
    await onRefreshDocuments();
    onNotify?.(`Imported "${updatedRec.title}" (${updatedRec.pageCount}p)`);
    onOpenDocument(updatedRec, password ? { sessionPassword: password } : undefined);
  };

  const processImportedFile = async (file: File, allowOneTimeOverride = false) => {
    setImportError(null);
    if (file.size <= 0) {
      setImportError(`"${file.name}" is empty (0 bytes) and cannot be imported.`);
      return;
    }

    const refreshedQuota = getPdfImportQuotaState();
    setQuotaState(refreshedQuota);
    const availableStorage = await estimateAvailableStorageBytes();
    const preflight = checkImportPreflight({
      fileName: file.name,
      fileSizeBytes: file.size,
      quotaState: refreshedQuota,
      availableStorageBytes: availableStorage,
      allowOneTimeOverride,
    });

    if (!preflight.ok) {
      setPendingLimitFile(file);
      setLimitExceededDetails(preflight.details);
      return;
    }

    const abortController = new AbortController();
    importAbortRef.current = abortController;
    setImporting(true);
    setImportProgress({
      loadedBytes: 0,
      totalBytes: file.size,
      phase: 'Reading file stream…',
      fileName: file.name,
    });

    try {
      const bytes = await readFileBytesWithProgress(
        file,
        abortController.signal,
        (loaded, total) => {
          setImportProgress({
            loadedBytes: loaded,
            totalBytes: total,
            phase: 'Reading file stream…',
            fileName: file.name,
          });
        }
      );

      const sig = detectAndValidateDocumentSignature(bytes, file.type);
      if (!sig.valid || !sig.mimeType) {
        setImportError(sig.reason || `Unsupported or invalid signature for "${file.name}".`);
        return;
      }

      try {
        await finalizeBytesImport({
          bytes,
          file,
          mimeType: sig.mimeType,
          signal: abortController.signal,
        });
      } catch (err) {
        if (
          err instanceof StudyDocRenderError &&
          (err.code === 'PASSWORD_PROTECTED' || err.code === 'BAD_PASSWORD') &&
          sig.mimeType === 'application/pdf'
        ) {
          setPendingPassword({
            bytes,
            file,
            mimeType: 'application/pdf',
            errorMsg: err.message,
            isBadPassword: err.code === 'BAD_PASSWORD',
            attemptNonce: Date.now(),
          });
          return;
        }
        throw err;
      }
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') {
        onNotify?.(`Cancelled import of "${file.name}" (no quota charged).`);
        return;
      }
      setImportError(
        err instanceof Error
          ? sanitizeWebErrorNoSecrets(err.message)
          : `Failed to validate and import "${file.name}".`
      );
    } finally {
      if (importAbortRef.current === abortController) {
        importAbortRef.current = null;
      }
      setImporting(false);
      setImportProgress(null);
    }
  };

  const handleUnlockEncryptedPdf = async (candidatePassword: string) => {
    if (!pendingPassword || !candidatePassword) return;
    setImporting(true);
    try {
      await finalizeBytesImport({
        bytes: pendingPassword.bytes,
        file: pendingPassword.file,
        mimeType: 'application/pdf',
        password: candidatePassword,
      });
      setPendingPassword(null);
    } catch (err) {
      if (
        err instanceof StudyDocRenderError &&
        (err.code === 'PASSWORD_PROTECTED' || err.code === 'BAD_PASSWORD')
      ) {
        setPendingPassword((prev) =>
          prev
            ? {
                ...prev,
                errorMsg: sanitizeWebErrorNoSecrets(err.message, [candidatePassword]),
                isBadPassword: true,
                attemptNonce: prev.attemptNonce + 1,
              }
            : null
        );
      } else {
        setPendingPassword(null);
        setImportError(
          err instanceof Error
            ? sanitizeWebErrorNoSecrets(err.message, [candidatePassword])
            : 'Unable to unlock PDF.'
        );
      }
    } finally {
      setImporting(false);
      setImportProgress(null);
    }
  };

  const handleFilesSelected = async (fileList: FileList | null) => {
    if (!fileList || fileList.length === 0) return;
    const first = fileList[0];
    await processImportedFile(first, false);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleImportDuplicateAnyway = async () => {
    if (!pendingDuplicate) return;
    setImporting(true);
    setImportError(null);
    try {
      const res = await StudyDocsIdbStore.importDocumentBytes({
        bytes: pendingDuplicate.bytes,
        fileName: pendingDuplicate.fileName,
        declaredMimeType: pendingDuplicate.mimeType,
        pageCount: pendingDuplicate.pageCount,
        linkedSubject: importSubject.trim(),
        allowDuplicate: true,
      });
      setPendingDuplicate(null);
      if (res.status === 'IMPORTED') {
        await onRefreshDocuments();
        onNotify?.(`Imported copy of "${res.record.title}"`);
        onOpenDocument(res.record);
      }
    } catch (err) {
      setImportError(err instanceof Error ? err.message : 'Failed to import duplicate copy.');
    } finally {
      setImporting(false);
    }
  };

  const handleSaveDocMeta = async () => {
    if (!editingDoc) return;
    const nextTitle = editTitle.trim() || editingDoc.title;
    await StudyDocsIdbStore.updateDocumentMetadata(editingDoc.id, {
      title: nextTitle,
      linkedSubject: editSubject.trim(),
    });
    setEditingDoc(null);
    await onRefreshDocuments();
    onNotify?.(`Updated "${nextTitle}"`);
  };

  const handleRenameFolder = async (oldName: string) => {
    const plan = planFolderRename(documents, oldName, renameValue);
    if (!plan.valid) {
      onNotify?.('Enter a different, non-empty folder name.');
      return;
    }
    for (const id of plan.ids) {
      await StudyDocsIdbStore.updateDocumentMetadata(id, { linkedSubject: plan.target });
    }
    if (subjectFilter === oldName) setSubjectFilter(plan.target);
    setRenamingFolder(null);
    setRenameValue('');
    await onRefreshDocuments();
    onNotify?.(
      plan.mergesIntoExisting
        ? `Merged "${oldName}" into "${plan.target}"`
        : `Renamed folder "${oldName}" to "${plan.target}"`
    );
  };

  // Unfile moves documents back to the Library root; no document is deleted.
  const handleUnfileFolder = async (name: string) => {
    const ids = documents
      .filter((d) => normalizeFolderName(d.linkedSubject || '') === name)
      .map((d) => d.id);
    for (const id of ids) {
      await StudyDocsIdbStore.updateDocumentMetadata(id, { linkedSubject: '' });
    }
    if (subjectFilter === name) setSubjectFilter(ALL_FOLDERS_FILTER);
    await onRefreshDocuments();
    onNotify?.(`Unfiled ${ids.length} document${ids.length === 1 ? '' : 's'} from "${name}"`);
  };

  const handleDeleteDoc = async (doc: StudyDocumentRecord) => {
    await StudyDocsIdbStore.deleteDocumentCascade(doc.id);
    setConfirmDeleteDoc(null);
    await onRefreshDocuments();
    onNotify?.(`Deleted "${doc.title}"`);
  };

  const effectiveCapBytes = getPresetLimitBytes(
    quotaState.policyPreset,
    quotaState.customPerFileLimitBytes
  );

  return (
    <div className="space-y-4">
      {openTabCount > 0 && onResumeWorkspace && (
        <div
          className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 border shadow-sm"
          style={{
            backgroundColor: colors.tealLight,
            borderColor: colors.teal,
            borderRadius: `${tokens.cardRadiusPx}px`,
          }}
        >
          <div className="min-w-0">
            <div className="text-xs sm:text-sm font-black truncate" style={{ color: colors.tealDark }}>
              Open Workspace ({openTabCount} {openTabCount === 1 ? 'tab' : 'tabs'})
            </div>
            {activeTabTitle && (
              <div className="text-[11px] truncate" style={{ color: colors.ink }}>
                Last active: {activeTabTitle}
              </div>
            )}
          </div>
          <button
            type="button"
            data-testid="pdf-library-resume-workspace-btn"
            onClick={onResumeWorkspace}
            onMouseEnter={() => onPrefetchStudioReader?.()}
            onFocus={() => onPrefetchStudioReader?.()}
            className="min-h-[42px] px-4 py-2 text-xs font-extrabold flex items-center gap-1.5"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FolderOpen className="w-4 h-4" />
            <span>Resume Workspace</span>
          </button>
        </div>
      )}

      {/* Studio Banner & Dropzone */}
      <div
        className="space-y-3"
        style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base sm:text-lg font-black" style={{ color: colors.inkBold }}>
              PDF &amp; Image Studio
            </h2>
            <p className="text-xs" style={{ color: colors.muted }}>
              Import large textbooks, PDFs, or study diagrams ({quotaState.policyPreset} cap: {formatBytesHuman(effectiveCapBytes)}). Annotate, mask for active recall, and export offline.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {onOpenGroupsAndPresets && (
              <button
                type="button"
                data-testid="pdf-library-presets-btn"
                onClick={onOpenGroupsAndPresets}
                className="min-h-[44px] px-3 py-2 text-xs font-bold border flex items-center gap-1.5"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Layers className="w-4 h-4" style={{ color: colors.teal }} />
                <span>
                  Groups &amp; Presets{workspacePresetsCount > 0 ? ` (${workspacePresetsCount})` : ''}
                </span>
              </button>
            )}
            <button
              type="button"
              onClick={() => setShowSettingsModal(true)}
              className="min-h-[44px] px-3 py-2 text-xs font-bold border flex items-center gap-1.5"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
              aria-label="Open PDF Studio Settings"
            >
              <Settings className="w-4 h-4" style={{ color: colors.teal }} />
              <span>Settings</span>
            </button>
            <button
              type="button"
              disabled={importing}
              onClick={() => fileInputRef.current?.click()}
              className="min-h-[44px] px-4 py-2 text-xs font-extrabold flex items-center gap-2 transition disabled:opacity-60"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Upload className="w-4 h-4" />
              <span>{importing ? 'Importing…' : 'Import PDF / Image'}</span>
            </button>
          </div>
        </div>

        {/* Active Import Policy Strip */}
        <div
          className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 border text-[11px]"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.borderLight,
            borderRadius: `${tokens.controlRadiusPx}px`,
            color: colors.inkMuted,
          }}
        >
          <span>
            Policy: <strong style={{ color: colors.inkBold }}>{quotaState.policyPreset}</strong> (up to{' '}
            <strong style={{ color: colors.inkBold }}>{formatBytesHuman(effectiveCapBytes)}</strong>/file)
          </span>
          <button
            type="button"
            onClick={() => setShowSettingsModal(true)}
            className="font-bold underline-offset-2 hover:underline"
            style={{ color: colors.tealDark }}
          >
            Adjust
          </button>
        </div>

        <input
          ref={fileInputRef}
          type="file"
          accept="application/pdf,image/png,image/jpeg,image/webp"
          className="hidden"
          onChange={(e) => void handleFilesSelected(e.target.files)}
        />

        {/* Subject tag for incoming import */}
        <div className="flex flex-wrap items-center gap-2">
          <label className="text-xs font-bold flex items-center gap-1" style={{ color: colors.inkMuted }}>
            <Tag className="w-3.5 h-3.5" style={{ color: colors.teal }} />
            <span>Default Subject Tag:</span>
          </label>
          <input
            type="text"
            list="pdf-studio-subject-suggestions"
            value={importSubject}
            onChange={(e) => setImportSubject(e.target.value)}
            placeholder="Optional (e.g. Indian Polity, NCERT History, Maps)"
            className="flex-1 min-w-[200px] min-h-[40px] px-3 py-1.5 text-xs border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
          <datalist id="pdf-studio-subject-suggestions">
            {SUGGESTED_SUBJECT_TAGS.map((tag) => (
              <option key={tag} value={tag} />
            ))}
          </datalist>
        </div>

        {/* Determinate Streaming Import Progress + Cancel */}
        {importing && importProgress && (
          <div
            className="p-3 border space-y-2"
            style={{
              backgroundColor: colors.tealLight,
              borderColor: colors.teal,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <div className="flex items-center justify-between gap-2 text-xs font-bold" style={{ color: colors.tealDark }}>
              <span className="truncate">
                {importProgress.phase} ({importProgress.fileName})
              </span>
              <span className="tabular-nums shrink-0">
                {formatBytesHuman(importProgress.loadedBytes)} / {formatBytesHuman(importProgress.totalBytes)}
              </span>
            </div>
            <div className="w-full h-2 rounded-full overflow-hidden bg-white/70">
              <div
                className="h-full transition-all"
                style={{
                  width: `${Math.min(
                    100,
                    Math.round(
                      (importProgress.loadedBytes / Math.max(1, importProgress.totalBytes)) * 100
                    )
                  )}%`,
                  backgroundColor: colors.teal,
                }}
              />
            </div>
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => importAbortRef.current?.abort()}
                className="min-h-[36px] px-3 py-1 text-xs font-extrabold border"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.red,
                  color: colors.red,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel Import
              </button>
            </div>
          </div>
        )}

        {/* Drag & Drop Zone */}
        <div
          onDragOver={(e) => {
            e.preventDefault();
            setIsDragging(true);
          }}
          onDragLeave={() => setIsDragging(false)}
          onDrop={(e) => {
            e.preventDefault();
            setIsDragging(false);
            void handleFilesSelected(e.dataTransfer?.files || null);
          }}
          onClick={() => !importing && fileInputRef.current?.click()}
          role="button"
          tabIndex={0}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              fileInputRef.current?.click();
            }
          }}
          className="border-2 border-dashed p-5 text-center cursor-pointer transition space-y-1.5"
          style={{
            borderColor: isDragging ? colors.teal : colors.border,
            backgroundColor: isDragging ? colors.tealLight : colors.surfaceVariant,
            borderRadius: `${tokens.cardRadiusPx}px`,
          }}
        >
          <Upload className="w-6 h-6 mx-auto" style={{ color: colors.teal }} />
          <div className="text-xs font-bold" style={{ color: colors.inkBold }}>
            {isDragging ? 'Drop PDF or Image here to validate & import' : 'Drag & drop PDF, PNG, JPEG, or WebP here — or click to browse'}
          </div>
          <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
            Streaming chunked storage • Magic-byte verified • SHA-256 duplicate protection • Originals untouched
          </div>
        </div>

        {importError && (
          <div
            className="p-3 border text-xs font-semibold flex items-start justify-between gap-2"
            style={{
              backgroundColor: colors.redLight,
              borderColor: colors.red,
              color: colors.red,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <span>{importError}</span>
            <button
              type="button"
              onClick={() => setImportError(null)}
              className="min-w-[28px] min-h-[28px] flex items-center justify-center"
              aria-label="Dismiss import error"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}
      </div>

      {/* Password-Protected PDF Unlock Modal */}
      <PdfStudioPasswordModal
        isOpen={pendingPassword !== null}
        title="Unlock Protected PDF"
        documentName={pendingPassword?.file.name || 'Encrypted PDF'}
        message={
          pendingPassword?.errorMsg ||
          'This PDF is encrypted. Enter its password to validate and open it offline in process memory.'
        }
        isBadPassword={Boolean(pendingPassword?.isBadPassword)}
        attemptNonce={pendingPassword?.attemptNonce ?? 0}
        confirmLabel="Unlock & Import"
        busy={importing}
        tagPrefix="pdf-library-password"
        onSubmitPassword={(pw) => handleUnlockEncryptedPdf(pw)}
        onDismiss={() => setPendingPassword(null)}
      />

      {/* Duplicate Detection Prompt */}
      {pendingDuplicate && (
        <div
          className="p-4 border space-y-3"
          style={{
            backgroundColor: colors.amberLight,
            borderColor: colors.amber,
            borderRadius: `${tokens.cardRadiusPx}px`,
          }}
        >
          <div className="flex items-start gap-2.5">
            <CopyCheck className="w-5 h-5 flex-shrink-0 mt-0.5" style={{ color: colors.amber }} />
            <div className="min-w-0 space-y-1">
              <div className="text-sm font-black" style={{ color: colors.inkBold }}>
                Identical Document Already in Studio
              </div>
              <p className="text-xs" style={{ color: colors.ink }}>
                SHA-256 fingerprint matches <strong>&ldquo;{pendingDuplicate.existing.title}&rdquo;</strong> ({pendingDuplicate.existing.pageCount} pages). Open your existing annotated document or import a separate copy anyway?
              </p>
            </div>
          </div>
          <div className="flex flex-wrap gap-2 justify-end">
            <button
              type="button"
              onClick={() => setPendingDuplicate(null)}
              className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={() => void handleImportDuplicateAnyway()}
              className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.amber,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Import Copy Anyway
            </button>
            <button
              type="button"
              onClick={() => {
                const existing = pendingDuplicate.existing;
                setPendingDuplicate(null);
                onOpenDocument(existing);
              }}
              className="min-h-[40px] px-3.5 py-1.5 text-xs font-extrabold"
              style={{
                backgroundColor: colors.teal,
                color: colors.onAccentText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Open Existing
            </button>
          </div>
        </div>
      )}

      {/* Search & Subject Filters */}
      {documents.length > 0 && (
        <div
          className="space-y-2.5"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <div className="flex flex-wrap gap-2 items-center">
            <div className="relative flex-1 min-w-[200px]">
              <Search className="w-4 h-4 absolute left-3 top-3" style={{ color: colors.muted }} />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search study PDFs & images..."
                className="w-full min-h-[42px] pl-9 pr-8 py-1.5 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery('')}
                  className="absolute right-1 top-1 min-w-[34px] min-h-[34px] flex items-center justify-center"
                  aria-label="Clear document search"
                >
                  <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
                </button>
              )}
            </div>
            <span className="text-xs font-bold tabular-nums px-2" style={{ color: colors.muted }}>
              {filteredDocs.length} / {documents.length} docs
            </span>
          </div>

          {availableSubjects.length > 0 && (
            <div className="es-scroll-row gap-1.5">
              <button
                type="button"
                onClick={() => setSubjectFilter('ALL')}
                className="min-h-[36px] px-3 py-1 text-xs font-bold border whitespace-nowrap"
                style={{
                  backgroundColor: subjectFilter === 'ALL' ? colors.teal : colors.surfaceVariant,
                  color: subjectFilter === 'ALL' ? colors.onAccentText : colors.inkBold,
                  borderColor: subjectFilter === 'ALL' ? colors.teal : colors.border,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                All Folders
              </button>
              {unfiledCount > 0 && (
                <button
                  type="button"
                  onClick={() => setSubjectFilter(UNFILED_FILTER)}
                  className="min-h-[36px] px-3 py-1 text-xs font-bold border whitespace-nowrap"
                  style={{
                    backgroundColor: subjectFilter === UNFILED_FILTER ? colors.teal : colors.surfaceVariant,
                    color: subjectFilter === UNFILED_FILTER ? colors.onAccentText : colors.inkBold,
                    borderColor: subjectFilter === UNFILED_FILTER ? colors.teal : colors.border,
                    borderRadius: `${tokens.pillRadiusPx}px`,
                  }}
                >
                  Unfiled ({unfiledCount})
                </button>
              )}
              {availableSubjects.map((sub) => {
                const active = subjectFilter === sub;
                return (
                  <button
                    key={sub}
                    type="button"
                    onClick={() => setSubjectFilter(sub)}
                    className="min-h-[36px] px-3 py-1 text-xs font-bold border whitespace-nowrap"
                    style={{
                      backgroundColor: active ? colors.teal : colors.surfaceVariant,
                      color: active ? colors.onAccentText : colors.inkBold,
                      borderColor: active ? colors.teal : colors.border,
                      borderRadius: `${tokens.pillRadiusPx}px`,
                    }}
                  >
                    {sub}
                  </button>
                );
              })}
            </div>
          )}
          <div className="flex flex-wrap items-center gap-2">
            <label className="text-xs font-bold" style={{ color: colors.inkMuted }} htmlFor="pdf-studio-sort-select">
              Sort
            </label>
            <select
              id="pdf-studio-sort-select"
              value={sortMode}
              onChange={(e) => setSortMode(e.target.value as StudyDocSortMode)}
              className="min-h-[34px] px-2 py-1 text-xs font-bold border"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <option value="RECENT">Recently updated</option>
              <option value="TITLE">Title A–Z</option>
              <option value="FOLDER">Folder</option>
              <option value="PAGES">Most pages</option>
            </select>
            {folders.length > 0 && (
              <button
                type="button"
                onClick={() => setFolderManagerOpen(true)}
                className="min-h-[34px] px-3 py-1 text-xs font-bold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Manage folders
              </button>
            )}
          </div>
        </div>
      )}

      {/* Library List */}
      {filteredDocs.length === 0 ? (
        <div
          className="text-center py-10 px-4 space-y-2"
          style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
        >
          <FolderOpen className="w-8 h-8 mx-auto opacity-60" style={{ color: colors.muted }} />
          <div className="text-sm font-extrabold" style={{ color: colors.inkBold }}>
            {documents.length === 0 ? 'No Study PDFs or Images Imported Yet' : 'No Matching Study Documents'}
          </div>
          <p className="text-xs max-w-md mx-auto" style={{ color: colors.muted }}>
            {documents.length === 0
              ? 'Import your NCERT chapters, standard textbooks, maps, answer key sheets, or handwritten diagrams to annotate, draw mask tape, and export annotated copies.'
              : 'Clear or adjust your search query or subject filter above.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {filteredDocs.map((doc) => {
            const isPdf = doc.mimeType === 'application/pdf';
            const bookmarksList = normalizeStudyDocBookmarks(doc.bookmarks);
            const progressPct = getStudyDocProgressPercent(doc);
            return (
              <div
                key={doc.id}
                className="flex flex-col justify-between gap-3"
                style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
              >
                <div className="flex items-start gap-3">
                  <div
                    className="w-10 h-10 flex items-center justify-center flex-shrink-0 border"
                    style={{
                      backgroundColor: isPdf ? colors.tealLight : colors.amberLight,
                      borderColor: colors.border,
                      color: isPdf ? colors.tealDark : colors.amber,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {isPdf ? <FileText className="w-5 h-5" /> : <FileImage className="w-5 h-5" />}
                  </div>
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="text-sm font-extrabold truncate" style={{ color: colors.inkBold }}>
                      {doc.title}
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5 text-[0.6875rem] font-semibold" style={{ color: colors.muted }}>
                      <span className="tabular-nums">{doc.pageCount} {doc.pageCount === 1 ? 'page' : 'pages'}</span>
                      <span>•</span>
                      <span className="tabular-nums">{formatBytesHuman(doc.byteSize)}</span>
                      <span>•</span>
                      <span>Resume p.{Math.min(doc.pageCount, doc.lastOpenedPage + 1)}</span>
                    </div>
                    <div className="space-y-1 pt-0.5">
                      <div className="flex items-center justify-between text-[0.65rem] font-bold" style={{ color: colors.inkMuted }}>
                        <span>Reading Progress</span>
                        <span className="tabular-nums" style={{ color: colors.tealDark }}>
                          {progressPct}% read
                        </span>
                      </div>
                      <div
                        className="w-full h-1.5 rounded-full overflow-hidden"
                        style={{ backgroundColor: colors.surfaceVariant }}
                      >
                        <div
                          className="h-full transition-all"
                          style={{
                            width: `${progressPct}%`,
                            backgroundColor: colors.teal,
                          }}
                        />
                      </div>
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5 pt-0.5">
                      {doc.linkedSubject.trim() && (
                        <span
                          className="text-[0.65rem] font-bold px-2 py-0.5"
                          style={{
                            backgroundColor: colors.tealLight,
                            color: colors.tealDark,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          {doc.linkedSubject}
                        </span>
                      )}
                      {bookmarksList.length > 0 && (
                        <span
                          className="text-[0.65rem] font-bold px-2 py-0.5 flex items-center gap-1 border"
                          style={{
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.border,
                            color: colors.amber,
                            borderRadius: `${tokens.pillRadiusPx}px`,
                          }}
                        >
                          <Bookmark className="w-3 h-3" />
                          {bookmarksList.length} bookmarked
                        </span>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2 pt-1 border-t" style={{ borderColor: colors.borderLight }}>
                  <button
                    type="button"
                    onClick={() => onOpenDocument(doc)}
                    onMouseEnter={() => onPrefetchStudioReader?.()}
                    onFocus={() => onPrefetchStudioReader?.()}
                    className="flex-1 min-h-[42px] px-3 py-1.5 text-xs font-extrabold"
                    style={{
                      backgroundColor: colors.teal,
                      color: colors.onAccentText,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    Open Studio
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingDoc(doc);
                      setEditTitle(doc.title);
                      setEditSubject(doc.linkedSubject);
                    }}
                    className="min-w-[42px] min-h-[42px] px-2.5 py-1.5 text-xs font-bold border flex items-center justify-center gap-1"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.inkBold,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                    aria-label={`Rename or tag ${doc.title}`}
                    title="Rename & Link Subject"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDeleteDoc(doc)}
                    className="min-w-[42px] min-h-[42px] px-2.5 py-1.5 text-xs font-bold border flex items-center justify-center"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.border,
                      color: colors.red,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                    aria-label={`Delete ${doc.title}`}
                    title="Delete Document & Annotations"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Folder manager: native iOS grouped inset sheet (rename / merge / unfile) */}
      {/* [DEPRECATED 2026-12-14] Reason: Replaced centered raw modal with IosSheetModal + IosInsetGroupCard grouped folder rows for Step 6 iOS polish. Restore if: flat centered dialog is requested.
      {folderManagerOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4" ...>...</div>
      )}
      */}
      <IosSheetModal
        isOpen={folderManagerOpen}
        onClose={() => setFolderManagerOpen(false)}
        title="Manage folders"
        testId="pdf-folder-manager-sheet"
      >
        <IosSheetHeader
          title="Manage Folders"
          onClose={() => setFolderManagerOpen(false)}
          doneLabel="Done"
          onDone={() => setFolderManagerOpen(false)}
          showClosePill={false}
        />
        <div className="flex-1 overflow-y-auto px-4 py-3.5 space-y-3">
          <p className="text-[13px] leading-[18px] px-1" style={{ color: colors.inkMuted }}>
            Folders are created when you assign a document to one. Renaming to an existing folder merges them.
            Unfiling moves documents back to the Library; nothing is deleted.
          </p>
          <IosInsetGroupCard>
            {folders.map((f, idx) => (
              <React.Fragment key={f.name}>
                {idx > 0 && <IosHairlineDivider insetLeft />}
                <div className="px-3.5 py-2.5 space-y-2">
                  <div className="min-h-[44px] flex items-center justify-between gap-3">
                    <div className="flex items-center gap-3 min-w-0">
                      <span
                        className="w-[30px] h-[30px] rounded-[8px] flex items-center justify-center flex-shrink-0"
                        style={{
                          backgroundColor: colors.tealLight,
                          color: colors.tealDark,
                        }}
                      >
                        <Folder className="w-4 h-4" />
                      </span>
                      <div className="min-w-0">
                        <div
                          className="text-[15px] font-semibold truncate"
                          style={{ color: colors.inkBold }}
                        >
                          {f.name}
                        </div>
                        <div className="text-[12px]" style={{ color: colors.inkMuted }}>
                          {f.count} {f.count === 1 ? 'document' : 'documents'}
                        </div>
                      </div>
                    </div>
                    {renamingFolder !== f.name && (
                      <div className="flex items-center gap-1 flex-shrink-0">
                        <button
                          type="button"
                          onClick={() => {
                            setRenamingFolder(f.name);
                            setRenameValue(f.name);
                          }}
                          className="min-h-[44px] px-2.5 rounded-[8px] text-[14px] font-medium transition hover:opacity-80"
                          style={{ color: colors.tealDark }}
                        >
                          Rename
                        </button>
                        <button
                          type="button"
                          onClick={() => void handleUnfileFolder(f.name)}
                          className="min-h-[44px] px-2.5 rounded-[8px] text-[14px] font-medium transition hover:opacity-80"
                          style={{ color: colors.red }}
                        >
                          Unfile all
                        </button>
                      </div>
                    )}
                  </div>
                  {renamingFolder === f.name && (
                    <div className="flex flex-wrap items-center gap-2 pt-1">
                      <input
                        type="text"
                        value={renameValue}
                        onChange={(e) => setRenameValue(e.target.value)}
                        aria-label={`New name for folder ${f.name}`}
                        className="flex-1 min-w-[160px] min-h-[44px] px-3 text-[14px] border rounded-[10px]"
                        style={{
                          backgroundColor: colors.surfaceVariant,
                          borderColor: colors.border,
                          color: colors.inkBold,
                        }}
                      />
                      <button
                        type="button"
                        onClick={() => void handleRenameFolder(f.name)}
                        className="min-h-[44px] px-3.5 rounded-[10px] text-[14px] font-semibold"
                        style={{
                          backgroundColor: colors.teal,
                          color: colors.onAccentText,
                        }}
                      >
                        Save
                      </button>
                      <button
                        type="button"
                        onClick={() => setRenamingFolder(null)}
                        className="min-h-[44px] px-3 rounded-[10px] text-[14px] font-medium border"
                        style={{
                          borderColor: colors.border,
                          color: colors.inkMuted,
                        }}
                      >
                        Cancel
                      </button>
                    </div>
                  )}
                </div>
              </React.Fragment>
            ))}
          </IosInsetGroupCard>
        </div>
      </IosSheetModal>

      {/* Rename & Subject Link Modal */}
      {editingDoc && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setEditingDoc(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-md p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
                Edit Document Metadata
              </h3>
              <button
                type="button"
                onClick={() => setEditingDoc(null)}
                className="min-w-[36px] min-h-[36px] flex items-center justify-center"
                aria-label="Close edit metadata dialog"
              >
                <X className="w-4 h-4" style={{ color: colors.muted }} />
              </button>
            </div>
            <div className="space-y-2">
              <label className="block text-xs font-bold" style={{ color: colors.inkMuted }}>
                Title
              </label>
              <input
                type="text"
                value={editTitle}
                onChange={(e) => setEditTitle(e.target.value)}
                className="w-full min-h-[42px] px-3 py-1.5 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              <label className="block text-xs font-bold pt-1" style={{ color: colors.inkMuted }}>
                Folder (subject tag)
              </label>
              <input
                type="text"
                list="pdf-studio-subject-suggestions"
                value={editSubject}
                onChange={(e) => setEditSubject(e.target.value)}
                placeholder="e.g. Indian Polity, Maps & Rivers, NCERT"
                className="w-full min-h-[42px] px-3 py-1.5 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              {editSubject.trim() && (
                <button
                  type="button"
                  onClick={() => setEditSubject('')}
                  className="text-xs font-bold underline"
                  style={{ color: colors.inkMuted }}
                >
                  Remove from folder (move to Library)
                </button>
              )}
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setEditingDoc(null)}
                className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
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
                onClick={() => void handleSaveDocMeta()}
                className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Save
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Confirm Modal */}
      {confirmDeleteDoc && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
          onClick={() => setConfirmDeleteDoc(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            className="w-full max-w-md p-4 border space-y-3 shadow-2xl"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.dialogRadiusPx}px`,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
              Delete Study Document?
            </h3>
            <p className="text-xs" style={{ color: colors.ink }}>
              This will permanently remove <strong>&ldquo;{confirmDeleteDoc.title}&rdquo;</strong>, its stored file data, and all highlights, ink notes, shapes, and study masks across every page.
            </p>
            <div className="flex justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setConfirmDeleteDoc(null)}
                className="min-h-[40px] px-3 py-1.5 text-xs font-bold border"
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
                onClick={() => void handleDeleteDoc(confirmDeleteDoc)}
                className="min-h-[40px] px-4 py-1.5 text-xs font-extrabold text-white"
                style={{
                  backgroundColor: colors.red,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Delete Permanently
              </button>
            </div>
          </div>
        </div>
      )}

      {showSettingsModal && (
        <LazySuspenseBoundary label="studio settings" fallback={null}>
          <LazyPdfStudioSettingsModal
            isOpen={showSettingsModal}
            quotaState={quotaState}
            defaultAppearance={defaultAppearance}
            defaultReadingMode={defaultReadingMode}
            tabLayoutMode={workspacePolicyPrefs.tabLayoutMode}
            restorePreviousWorkspace={workspacePolicyPrefs.restorePreviousWorkspace}
            workspaceVisibility={workspacePolicyPrefs.visibility}
            quickActionConfig={workspacePolicyPrefs.quickActionConfig}
            onSaveQuota={(next) => {
              savePdfImportQuotaState(next);
              setQuotaState(next);
              onNotify?.('Updated PDF Studio import policy');
            }}
            onChangeDefaultAppearance={(ap) => {
              setDefaultReadingAppearance(ap);
              setDefaultAppearance(ap);
            }}
            onChangeDefaultReadingMode={(m) => {
              setDefaultReadingMode(m);
              setDefaultReadingMode(m);
            }}
            onChangeTabLayoutMode={(mode) => {
              const next = { ...workspacePolicyPrefs, tabLayoutMode: mode };
              savePdfWorkspacePolicyPrefs(next);
              setWorkspacePolicyPrefs(next);
            }}
            onChangeRestorePreviousWorkspace={(restore) => {
              const next = { ...workspacePolicyPrefs, restorePreviousWorkspace: restore };
              savePdfWorkspacePolicyPrefs(next);
              setWorkspacePolicyPrefs(next);
            }}
            onChangeWorkspaceVisibility={(vis) => {
              const next = { ...workspacePolicyPrefs, visibility: vis };
              savePdfWorkspacePolicyPrefs(next);
              setWorkspacePolicyPrefs(next);
            }}
            onUpdateQuickActionConfig={(qc) => {
              const next = { ...workspacePolicyPrefs, quickActionConfig: qc };
              savePdfWorkspacePolicyPrefs(next);
              setWorkspacePolicyPrefs(next);
            }}
            onResetToolbars={() => {
              const next = {
                ...workspacePolicyPrefs,
                quickActionConfig: createDefaultBottomQuickActionConfig(),
              };
              savePdfWorkspacePolicyPrefs(next);
              setWorkspacePolicyPrefs(next);
              onNotify?.('Reset PDF Studio toolbars to default');
            }}
            onClose={() => setShowSettingsModal(false)}
          />
        </LazySuspenseBoundary>
      )}

      <PdfStudioLimitModal
        details={limitExceededDetails}
        onDismiss={() => {
          setLimitExceededDetails(null);
          setPendingLimitFile(null);
        }}
        onOpenSettings={() => setShowSettingsModal(true)}
        onConfirmOverride={() => {
          const file = pendingLimitFile;
          setLimitExceededDetails(null);
          setPendingLimitFile(null);
          if (file) {
            void processImportedFile(file, true);
          }
        }}
      />
    </div>
  );
};
