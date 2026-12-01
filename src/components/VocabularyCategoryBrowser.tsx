import React, { useMemo, useState } from 'react';
import {
  ChevronDown,
  ChevronRight,
  Folder,
  FolderOpen,
  FolderPlus,
  GitBranch,
  Hash,
  Layers,
  Lock,
  Pencil,
  Sparkles,
  Trash2,
} from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import { MAX_VOCAB_FOLDER_DEPTH } from '../utils/vocabularyFolderUtils';
import type {
  CompiledVocabularyFolderTree,
  VocabularyFolderNodeSummary,
} from '../utils/vocabularyFolderTree';
import type {
  CategorizationQueueStats,
  MicroFolderConsolidationPreview,
} from '../utils/vocabularyCategorizationEngine';

interface VocabularyCategoryBrowserProps {
  language: string;
  folderTree: CompiledVocabularyFolderTree;
  queueStats: CategorizationQueueStats;
  consolidationPreview?: MicroFolderConsolidationPreview | null;
  tagsWithCounts?: Array<{ tag: string; count: number }>;
  onOpenFolder: (folderId: string, includeSubfolders: boolean) => void;
  onOpenTagFilter?: (tag: string) => void;
  onConsolidateMicroFolders?: () => void;
  onOpenAiCategorize: () => void;
  onOpenDiscardedManager: () => void;
  onOpenAiSubcategorize: (folderId: string) => void;
  onCreateFolderPath: (rawPath: string, description: string, parentFolderId: string | null) => void;
  onRenameFolder: (folderId: string, newName: string, description: string) => void;
  onDeleteFolder: (folderId: string) => void;
}

export const VocabularyCategoryBrowser: React.FC<VocabularyCategoryBrowserProps> = ({
  language,
  folderTree,
  queueStats,
  consolidationPreview = null,
  tagsWithCounts = [],
  onOpenFolder,
  onOpenTagFilter,
  onConsolidateMicroFolders,
  onOpenAiCategorize,
  onOpenDiscardedManager,
  onOpenAiSubcategorize,
  onCreateFolderPath,
  onRenameFolder,
  onDeleteFolder,
}) => {
  const { colors } = useTheme();
  const [sectionExpanded, setSectionExpanded] = useState(true);
  const [expandedIds, setExpandedIds] = useState<Record<string, boolean>>({});
  const [createDialog, setCreateDialog] = useState<{
    parentFolderId: string | null;
    parentBreadcrumb: string;
  } | null>(null);
  const [renameTarget, setRenameTarget] = useState<VocabularyFolderNodeSummary | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<VocabularyFolderNodeSummary | null>(null);
  const [showConsolidateConfirm, setShowConsolidateConfirm] = useState(false);

  const [formPathOrName, setFormPathOrName] = useState('');
  const [formDesc, setFormDesc] = useState('');

  const progressPct =
    queueStats.totalUniqueWords > 0
      ? Math.min(100, Math.round((queueStats.categorizedWords / queueStats.totalUniqueWords) * 100))
      : 0;

  const visibleNodes = useMemo(() => {
    const out: VocabularyFolderNodeSummary[] = [];
    const walk = (node: VocabularyFolderNodeSummary) => {
      out.push(node);
      const isExpanded = expandedIds[node.folder.id] ?? node.depth === 0;
      if (isExpanded) {
        const children = folderTree.childrenByParentId.get(node.folder.id) || [];
        for (const child of children) {
          walk(child);
        }
      }
    };
    for (const root of folderTree.roots) {
      walk(root);
    }
    return out;
  }, [folderTree, expandedIds]);

  const toggleNodeExpand = (folderId: string, defaultExpanded: boolean) => {
    setExpandedIds((prev) => ({
      ...prev,
      [folderId]: !(prev[folderId] ?? defaultExpanded),
    }));
  };

  const openCreateModal = (parentFolderId: string | null, parentBreadcrumb: string) => {
    setFormPathOrName('');
    setFormDesc('');
    setCreateDialog({ parentFolderId, parentBreadcrumb });
  };

  const openRenameModal = (node: VocabularyFolderNodeSummary) => {
    setFormPathOrName(node.folder.name);
    setFormDesc(node.folder.description || '');
    setRenameTarget(node);
  };

  return (
    <div
      className="rounded-xl border p-4 space-y-3"
      style={{ backgroundColor: colors.surface, borderColor: colors.teal }}
    >
      {/* Header Row */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <button
          type="button"
          onClick={() => setSectionExpanded((v) => !v)}
          className="flex items-center gap-3 text-left min-w-0 flex-1"
        >
          <div
            className="p-2.5 rounded-xl flex-shrink-0"
            style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
          >
            <GitBranch className="w-5 h-5" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-1.5">
              <h4 className="text-sm font-black truncate" style={{ color: colors.inkBold }}>
                Topic Folders ({folderTree.allNodesOrdered.length})
              </h4>
              {sectionExpanded ? (
                <ChevronDown className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
              ) : (
                <ChevronRight className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
              )}
            </div>
            <p className="text-xs" style={{ color: colors.muted }}>
              {queueStats.totalUniqueWords === 0
                ? 'Organize words by semantic meaning (e.g. Food & Drink > Fruits) + #tags'
                : `${queueStats.categorizedWords}/${queueStats.totalUniqueWords} categorized • ${queueStats.remainingEligibleWords} queued`}
            </p>
          </div>
        </button>

        {/* Primary Action Buttons */}
        <div className="es-scroll-row min-w-0 max-w-full gap-2">
          <button
            type="button"
            onClick={onOpenAiCategorize}
            className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-bold min-h-[42px]"
            style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
          >
            <Sparkles className="w-3.5 h-3.5" />
            {queueStats.remainingEligibleWords > 0
              ? `AI Categorize (${queueStats.remainingEligibleWords})`
              : 'AI Categorize'}
          </button>

          <button
            type="button"
            onClick={() => openCreateModal(null, '')}
            className="flex items-center gap-1.5 px-3 py-2 rounded-lg border text-xs font-bold min-h-[42px]"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            <FolderPlus className="w-3.5 h-3.5" />
            New Folder
          </button>

          {consolidationPreview && consolidationPreview.totalFoldersToConsolidate > 0 && onConsolidateMicroFolders && (
            <button
              type="button"
              onClick={() => setShowConsolidateConfirm(true)}
              className="flex items-center gap-1.5 px-3 py-2 rounded-lg border text-xs font-bold min-h-[42px]"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              Consolidate &lt;{consolidationPreview.minWordsThreshold}w ({consolidationPreview.totalFoldersToConsolidate})
            </button>
          )}

          {queueStats.excludedWords > 0 && (
            <button
              type="button"
              onClick={onOpenDiscardedManager}
              className="flex items-center gap-1.5 px-3 py-2 rounded-lg border text-xs font-bold min-h-[42px]"
              style={{
                backgroundColor: colors.badgeWarningBg,
                borderColor: colors.amber,
                color: colors.badgeWarningText,
              }}
            >
              <Lock className="w-3.5 h-3.5" />
              Discarded ({queueStats.excludedWords})
            </button>
          )}
        </div>
      </div>

      {/* Progress & Queue Stats */}
      {queueStats.totalUniqueWords > 0 && (
        <div className="space-y-1.5">
          <div className="w-full h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: colors.borderLight }}>
            <div
              className="h-full transition-all duration-300"
              style={{ width: `${progressPct}%`, backgroundColor: colors.teal }}
            />
          </div>
          <div className="es-scroll-row min-w-0 max-w-full gap-2 text-[0.6875rem] font-bold">
            <span className="px-2 py-0.5 rounded" style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}>
              {queueStats.categorizedWords} Categorized
            </span>
            <span className="px-2 py-0.5 rounded" style={{ backgroundColor: colors.surfaceVariant, color: colors.inkBold }}>
              {queueStats.remainingEligibleWords} Remaining
            </span>
            {queueStats.excludedWords > 0 && (
              <span className="px-2 py-0.5 rounded" style={{ backgroundColor: colors.badgeWarningBg, color: colors.badgeWarningText }}>
                {queueStats.excludedWords} Discarded (Locked)
              </span>
            )}
          </div>
        </div>
      )}

      {/* Horizontal Scroll #Tags Strip */}
      {tagsWithCounts.length > 0 && onOpenTagFilter && (
        <div className="es-scroll-row min-w-0 max-w-full gap-1.5 items-center text-xs">
          <span className="inline-flex items-center gap-1 font-bold text-[0.6875rem]" style={{ color: colors.muted }}>
            <Hash className="w-3.5 h-3.5" style={{ color: colors.tealDark }} />
            Tags:
          </span>
          {tagsWithCounts.slice(0, 24).map(({ tag, count }) => (
            <button
              key={tag}
              type="button"
              onClick={() => onOpenTagFilter(tag)}
              className="px-2.5 py-1 rounded-lg border text-[0.6875rem] font-semibold transition hover:opacity-90"
              style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.borderLight, color: colors.inkBold }}
            >
              #{tag} ({count})
            </button>
          ))}
        </div>
      )}

      {/* Tree Content */}
      {sectionExpanded && (
        folderTree.roots.length === 0 ? (
          <div
            className="p-3 rounded-lg border text-xs leading-relaxed"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.borderLight,
              color: colors.muted,
            }}
          >
            No topic folders yet for {language}. Click <strong>AI Categorize</strong> to batch-sort words into 1–{MAX_VOCAB_FOLDER_DEPTH} level semantic topics with searchable <em>#tags</em>, or create 1–{MAX_VOCAB_FOLDER_DEPTH} level folders manually.
          </div>
        ) : (
          <div className="space-y-1.5">
            {visibleNodes.map((node) => {
              const isExpanded = expandedIds[node.folder.id] ?? node.depth === 0;
              const indentPx = Math.min(node.depth, 5) * 18;
              const canAddChild = node.depth + 1 < MAX_VOCAB_FOLDER_DEPTH;
              const countSummary =
                node.childCount > 0 &&
                node.directUniqueWords > 0 &&
                node.directUniqueWords !== node.cumulativeUniqueWords
                  ? `${node.directUniqueWords} direct • ${node.cumulativeUniqueWords} total (${node.childCount} sub)`
                  : node.childCount > 0
                    ? `${node.cumulativeUniqueWords} words • ${node.childCount} sub-folder(s)`
                    : `${node.cumulativeUniqueWords} word(s)`;

              return (
                <div
                  key={node.folder.id}
                  data-scroll-anchor={`vocab-folder-${node.folder.id}`}
                  style={{
                    marginLeft: `${indentPx}px`,
                    backgroundColor: node.depth === 0 ? colors.surfaceVariant : colors.surface,
                    borderColor: colors.borderLight,
                  }}
                  className="rounded-lg border px-2.5 py-2 flex flex-wrap items-center justify-between gap-2"
                >
                  <div className="flex items-center gap-1.5 min-w-0 flex-1">
                    {node.childCount > 0 ? (
                      <button
                        type="button"
                        onClick={() => toggleNodeExpand(node.folder.id, node.depth === 0)}
                        className="p-1.5 rounded hover:opacity-80 min-w-[32px] min-h-[32px] flex items-center justify-center"
                        aria-label={isExpanded ? `Collapse ${node.folder.name}` : `Expand ${node.folder.name}`}
                      >
                        {isExpanded ? (
                          <ChevronDown className="w-4 h-4" style={{ color: colors.muted }} />
                        ) : (
                          <ChevronRight className="w-4 h-4" style={{ color: colors.muted }} />
                        )}
                      </button>
                    ) : (
                      <span className="p-1.5 flex items-center justify-center">
                        <Folder className="w-4 h-4" style={{ color: colors.tealDark }} />
                      </span>
                    )}

                    <button
                      type="button"
                      onClick={() => onOpenFolder(node.folder.id, true)}
                      className="text-left min-w-0 flex-1"
                    >
                      <div className="flex items-center gap-2 flex-wrap">
                        <span
                          className={`truncate ${node.depth === 0 ? 'text-xs sm:text-sm font-black' : 'text-xs font-bold'}`}
                          style={{ color: colors.inkBold }}
                        >
                          {node.folder.name}
                        </span>
                        {node.dueCount > 0 && (
                          <span
                            className="px-1.5 py-0.5 rounded text-[0.625rem] font-bold"
                            style={{ backgroundColor: colors.amberLight, color: colors.amber }}
                          >
                            {node.dueCount} Due
                          </span>
                        )}
                      </div>
                      <div className="text-[0.6875rem] truncate" style={{ color: colors.muted }}>
                        {countSummary}
                      </div>
                    </button>
                  </div>

                  {/* Row Actions */}
                  <div className="flex items-center gap-1 flex-wrap">
                    <button
                      type="button"
                      onClick={() => onOpenFolder(node.folder.id, true)}
                      className="flex items-center gap-1 px-2 py-1 rounded border text-[0.6875rem] font-bold"
                      style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.tealDark }}
                      title="Open words in this branch"
                    >
                      <FolderOpen className="w-3 h-3" />
                      Open ({node.cumulativeUniqueWords})
                    </button>
                    {node.childCount > 0 && node.directUniqueWords > 0 && (
                      <button
                        type="button"
                        onClick={() => onOpenFolder(node.folder.id, false)}
                        className="px-2 py-1 rounded border text-[0.6875rem] font-semibold"
                        style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
                        title="Open direct words only"
                      >
                        Direct ({node.directUniqueWords})
                      </button>
                    )}
                    {node.cumulativeUniqueWords > 0 && canAddChild && (
                      <button
                        type="button"
                        onClick={() => onOpenAiSubcategorize(node.folder.id)}
                        className="flex items-center gap-1 px-2 py-1 rounded border text-[0.6875rem] font-bold"
                        style={{
                          backgroundColor: colors.amberLight,
                          borderColor: colors.amber,
                          color: colors.amber,
                        }}
                        title="AI Sub-categorize into child folders"
                      >
                        <Sparkles className="w-3 h-3" />
                        Sub-categorize
                      </button>
                    )}
                    {canAddChild && (
                      <button
                        type="button"
                        onClick={() => openCreateModal(node.folder.id, node.breadcrumbDisplay)}
                        className="p-1.5 rounded border"
                        style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.teal }}
                        title="Add sub-folder"
                        aria-label={`Add sub-folder inside ${node.folder.name}`}
                      >
                        <FolderPlus className="w-3.5 h-3.5" />
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => openRenameModal(node)}
                      className="p-1.5 rounded border"
                      style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
                      title="Rename folder"
                      aria-label={`Rename ${node.folder.name}`}
                    >
                      <Pencil className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(node)}
                      className="p-1.5 rounded border"
                      style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.red }}
                      title="Delete folder"
                      aria-label={`Delete ${node.folder.name}`}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )
      )}

      {/* Create Folder Modal */}
      {createDialog && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <div>
              <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
                {createDialog.parentFolderId ? 'Add Topic Sub-folder' : `New ${language} Topic Folder`}
              </h4>
              <p className="text-xs mt-1" style={{ color: colors.muted }}>
                {createDialog.parentFolderId
                  ? `Creating child folder inside "${createDialog.parentBreadcrumb}" (max ${MAX_VOCAB_FOLDER_DEPTH} levels; use #tags for deeper distinctions)`
                  : `Use " > " for 2-level paths (e.g. Food & Drink > Fruits). Max ${MAX_VOCAB_FOLDER_DEPTH} levels; use #tags for finer distinctions.`}
              </p>
            </div>
            <div className="space-y-3">
              <input
                type="text"
                value={formPathOrName}
                onChange={(e) => setFormPathOrName(e.target.value)}
                placeholder={createDialog.parentFolderId ? 'e.g. Fruits' : 'e.g. Food & Drink > Fruits'}
                className="w-full px-3 py-2 rounded-lg border text-xs"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
              />
              <input
                type="text"
                value={formDesc}
                onChange={(e) => setFormDesc(e.target.value)}
                placeholder="Description (optional)"
                className="w-full px-3 py-2 rounded-lg border text-xs"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setCreateDialog(null)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={!formPathOrName.trim()}
                onClick={() => {
                  onCreateFolderPath(
                    formPathOrName.trim(),
                    formDesc.trim(),
                    createDialog.parentFolderId
                  );
                  setCreateDialog(null);
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold disabled:opacity-50"
                style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
              >
                Save Folder
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Rename Folder Modal */}
      {renameTarget && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <div>
              <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
                Edit Folder “{renameTarget.folder.name}”
              </h4>
              <p className="text-xs mt-1" style={{ color: colors.muted }}>
                Breadcrumb: {renameTarget.breadcrumbDisplay}
              </p>
            </div>
            <div className="space-y-3">
              <input
                type="text"
                value={formPathOrName}
                onChange={(e) => setFormPathOrName(e.target.value)}
                placeholder="Folder name"
                className="w-full px-3 py-2 rounded-lg border text-xs"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
              />
              <input
                type="text"
                value={formDesc}
                onChange={(e) => setFormDesc(e.target.value)}
                placeholder="Description (optional)"
                className="w-full px-3 py-2 rounded-lg border text-xs"
                style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setRenameTarget(null)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={!formPathOrName.trim()}
                onClick={() => {
                  onRenameFolder(renameTarget.folder.id, formPathOrName.trim(), formDesc.trim());
                  setRenameTarget(null);
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold disabled:opacity-50"
                style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
              >
                Update Folder
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Folder Confirmation Modal */}
      {deleteTarget && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div
            className="w-full max-w-md rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Delete “{deleteTarget.folder.name}”?
            </h4>
            <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
              Removes topic folder “{deleteTarget.breadcrumbDisplay}”
              {deleteTarget.childCount > 0 ? ` and its ${deleteTarget.subFolderIds.length} sub-folder(s)` : ''}.
              All words remain safely stored in their A1–C2 decks with full SM-2 review history.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setDeleteTarget(null)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onDeleteFolder(deleteTarget.folder.id);
                  setDeleteTarget(null);
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold"
                style={{ backgroundColor: colors.badgeDangerBg, color: colors.badgeDangerText, border: `1px solid ${colors.red}` }}
              >
                Delete Folder
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Micro Sub-folder Consolidation Explicit Confirmation Modal */}
      {showConsolidateConfirm && consolidationPreview && consolidationPreview.totalFoldersToConsolidate > 0 && onConsolidateMicroFolders && (
        <div className="fixed inset-0 z-50 bg-black/55 flex items-center justify-center p-4">
          <div
            className="w-full max-w-lg rounded-2xl border p-5 space-y-4 shadow-2xl"
            style={{ backgroundColor: colors.surface, borderColor: colors.border }}
          >
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              Consolidate {consolidationPreview.totalFoldersToConsolidate} Micro Sub-folders?
            </h4>
            <p className="text-xs leading-relaxed" style={{ color: colors.ink }}>
              Sub-folders with fewer than {consolidationPreview.minWordsThreshold} words will be merged into their parent Topic folder and preserved as searchable <strong>#tags</strong> on{' '}
              <strong>{consolidationPreview.totalWordsToRetag}</strong> word(s). Your A1–C2 proficiency decks and SM-2 history are never modified.
            </p>
            <div className="max-h-52 overflow-y-auto space-y-1.5 pr-1">
              {consolidationPreview.items.map((item) => (
                <div
                  key={item.folderId}
                  className="px-3 py-2 rounded-lg border text-xs"
                  style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.borderLight, color: colors.inkBold }}
                >
                  {item.breadcrumbDisplay} ({item.wordCount}w) → {item.targetAncestorDisplay} + #{item.tagName}
                </div>
              ))}
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowConsolidateConfirm(false)}
                className="px-4 py-2 rounded-lg border text-xs font-bold"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.ink }}
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onConsolidateMicroFolders();
                  setShowConsolidateConfirm(false);
                }}
                className="px-4 py-2 rounded-lg text-xs font-bold"
                style={{ backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }}
              >
                Consolidate &amp; Tag
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
