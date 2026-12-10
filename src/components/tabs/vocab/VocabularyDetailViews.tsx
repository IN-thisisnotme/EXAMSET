import React from 'react';
import { ArrowLeft, ChevronRight, Download, Folder, GitBranch, Layers, ShieldCheck } from 'lucide-react';
import { useTheme } from '../../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../../theme/colors';
import {
  FlashcardSrsState,
  SrsRating,
  VocabularyDeck,
  VocabularyEntry,
} from '../../../types/phase4';
import { VocabularyEngine, getLevelDescriptor } from '../../../utils/vocabularyEngine';
import { MAX_VOCAB_FOLDER_DEPTH } from '../../../utils/vocabularyFolderUtils';
import { type CompiledCustomFolderDeckResult, type CompiledVocabularyFolderTree } from '../../../utils/vocabularyFolderTree';
import {
  flattenDecksToQueueItems,
  VocabQueueEntry,
  VocabularyRecallView,
} from '../../VocabularyRecallView';
import { VocabularyFilterToolbar, type VocabStatusFilter } from './VocabularyFilterToolbar';

interface SharedCardRendererProps {
  renderWordCard: (deckId: string, entry: VocabularyEntry, showDeckLabel?: string) => React.ReactNode;
}

interface SharedFilterStateProps {
  deckSearch: string;
  onChangeDeckSearch: (val: string) => void;
  statusFilter: VocabStatusFilter;
  onChangeStatusFilter: (next: VocabStatusFilter) => void;
  hideMeanings?: boolean;
  onToggleHideMeanings?: () => void;
  showPreviewsInList?: boolean;
  onToggleShowPreviewsInList?: () => void;
  selectedCategoryFilter: string;
  onChangeCategoryFilter: (cat: string) => void;
  selectedTagFilter: string;
  onChangeTagFilter: (tag: string) => void;
  selectedPosFilter: string;
  onChangePosFilter: (pos: string) => void;
  onClearAllFilters?: () => void;
  deckSubTab: 'WORDS' | 'RECALL';
  onChangeDeckSubTab: (sub: 'WORDS' | 'RECALL') => void;
  srsByDeck: Record<string, Record<string, FlashcardSrsState>>;
  onRateEntry: (deckId: string, entryId: string, rating: SrsRating) => void;
  onToggleWordBookmark: (deckId: string, entryId: string) => void;
  onResetSrsForDecks: (deckIds: string[]) => void;
}

export interface VirtualCollectionViewProps extends SharedCardRendererProps, SharedFilterStateProps {
  title: string;
  subtitle: string;
  decks: VocabularyDeck[];
  tagOptions: string[];
  filteredVirtualItems: VocabQueueEntry[];
  onBack: () => void;
}

export const VirtualCollectionView: React.FC<VirtualCollectionViewProps> = ({
  title,
  subtitle,
  decks,
  tagOptions,
  filteredVirtualItems,
  deckSubTab,
  onChangeDeckSubTab,
  srsByDeck,
  onRateEntry,
  onToggleWordBookmark,
  onResetSrsForDecks,
  onBack,
  renderWordCard,
  deckSearch,
  onChangeDeckSearch,
  statusFilter,
  onChangeStatusFilter,
  hideMeanings,
  onToggleHideMeanings,
  showPreviewsInList,
  onToggleShowPreviewsInList,
  selectedCategoryFilter,
  onChangeCategoryFilter,
  selectedTagFilter,
  onChangeTagFilter,
  selectedPosFilter,
  onChangePosFilter,
  onClearAllFilters,
}) => {
  const { colors, tokens } = useTheme();
  const queueItems = flattenDecksToQueueItems(decks);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      <div
        className="border flex flex-wrap justify-between gap-3 items-center"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-center gap-3 flex-shrink-0">
          <button
            type="button"
            onClick={onBack}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ArrowLeft className="w-4 h-4" />
            Back
          </button>
          <div className="min-w-0">
            <h3 className="text-base font-black es-clamp-2" style={{ color: colors.inkBold }}>
              {title}
            </h3>
            <p className="text-xs es-scroll-x" style={{ color: colors.muted }}>
              {subtitle}
            </p>
          </div>
        </div>

        <div
          className="flex border p-0.5 text-xs"
          style={{
            backgroundColor: colors.surface,
            borderColor: colors.border,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <button
            type="button"
            onClick={() => onChangeDeckSubTab('RECALL')}
            className="px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
              ...(deckSubTab === 'RECALL'
                ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                : { color: colors.ink }),
            }}
          >
            SM-2 Recall
          </button>
          <button
            type="button"
            onClick={() => onChangeDeckSubTab('WORDS')}
            className="px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
              ...(deckSubTab === 'WORDS'
                ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                : { color: colors.ink }),
            }}
          >
            Word List ({filteredVirtualItems.length})
          </button>
        </div>
      </div>

      {deckSubTab === 'RECALL' ? (
        <VocabularyRecallView
          title={title}
          items={filteredVirtualItems.length > 0 ? filteredVirtualItems : queueItems}
          srsByDeck={srsByDeck}
          onRateEntry={onRateEntry}
          onToggleBookmark={onToggleWordBookmark}
          onResetSrs={onResetSrsForDecks}
        />
      ) : (
        <div className="space-y-3">
          <VocabularyFilterToolbar
            searchPlaceholder="Filter words or #tags..."
            deckSearch={deckSearch}
            onChangeDeckSearch={onChangeDeckSearch}
            statusFilter={statusFilter}
            onChangeStatusFilter={onChangeStatusFilter}
            hideMeanings={hideMeanings}
            onToggleHideMeanings={onToggleHideMeanings}
            showPreviewsInList={showPreviewsInList}
            onToggleShowPreviewsInList={onToggleShowPreviewsInList}
            selectedCategoryFilter={selectedCategoryFilter}
            onChangeCategoryFilter={onChangeCategoryFilter}
            tagOptions={tagOptions}
            selectedTagFilter={selectedTagFilter}
            onChangeTagFilter={onChangeTagFilter}
            selectedPosFilter={selectedPosFilter}
            onChangePosFilter={onChangePosFilter}
            filteredCount={filteredVirtualItems.length}
            onClearAllFilters={onClearAllFilters}
          />

          {filteredVirtualItems.length === 0 ? (
            <div
              className="p-8 border text-center text-xs"
              style={{
                ...resolveCardSurfaceCss(colors, tokens),
                backgroundColor: colors.surfaceVariant,
                color: colors.muted,
              }}
            >
              No matching words found.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
              {filteredVirtualItems.map((it) => renderWordCard(it.deckId, it.entry, it.deckTitle))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export interface FolderDetailViewProps extends SharedCardRendererProps, SharedFilterStateProps {
  language: string;
  folderId: string;
  includeSubfolders: boolean;
  compiledCustomFolder: CompiledCustomFolderDeckResult;
  activeFolderTree: CompiledVocabularyFolderTree | null;
  filteredCustomFolderItems: Array<{ entry: VocabularyEntry; deckId: string; deckTitle: string }>;
  parentFolderName?: string;
  onOpenSubfolder?: (folderId: string) => void;
  onToggleIncludeSubfolders: () => void;
  onOpenAiSubcategorize: () => void;
  onBack: () => void;
}

export const FolderDetailView: React.FC<FolderDetailViewProps> = ({
  language,
  folderId,
  includeSubfolders,
  compiledCustomFolder,
  activeFolderTree,
  filteredCustomFolderItems,
  parentFolderName,
  onOpenSubfolder,
  onToggleIncludeSubfolders,
  onOpenAiSubcategorize,
  onBack,
  renderWordCard,
  deckSubTab,
  onChangeDeckSubTab,
  srsByDeck,
  onRateEntry,
  onToggleWordBookmark,
  onResetSrsForDecks,
  deckSearch,
  onChangeDeckSearch,
  statusFilter,
  onChangeStatusFilter,
  hideMeanings,
  onToggleHideMeanings,
  showPreviewsInList,
  onToggleShowPreviewsInList,
  selectedCategoryFilter,
  onChangeCategoryFilter,
  selectedTagFilter,
  onChangeTagFilter,
  selectedPosFilter,
  onChangePosFilter,
  onClearAllFilters,
}) => {
  const { colors, tokens } = useTheme();
  const activeNode = activeFolderTree?.nodeById.get(folderId);
  const childFolderNodes = activeFolderTree?.childrenByParentId.get(folderId) || [];
  const canSubcategorize = Boolean(
    activeNode &&
      activeNode.cumulativeUniqueWords > 0 &&
      activeNode.depth + 1 < MAX_VOCAB_FOLDER_DEPTH
  );

  const folderCatOptions = Array.from(
    new Set(
      compiledCustomFolder.virtualDeck.entries
        .map((e) => (e.glossaryDetails?.categoryLabel || '').trim())
        .filter(Boolean)
    )
  ).sort((a, b) => a.localeCompare(b));

  const folderPosOptions = Array.from(
    new Set(
      compiledCustomFolder.virtualDeck.entries
        .map((e) => VocabularyEngine.normalizePosLabel(e.partOfSpeech || ''))
        .filter(Boolean)
    )
  ).sort((a, b) => a.localeCompare(b));

  const folderTagOptionsMap = new Map<string, string>();
  for (const e of compiledCustomFolder.virtualDeck.entries) {
    const rawTags = Array.isArray(e.glossaryDetails?.attributes?.tags)
      ? e.glossaryDetails!.attributes!.tags
      : [];
    for (const raw of rawTags) {
      const t = String(raw || '').trim();
      if (!t) continue;
      const key = t.toLowerCase();
      if (!folderTagOptionsMap.has(key)) folderTagOptionsMap.set(key, t);
    }
  }
  const folderTagOptions = Array.from(folderTagOptionsMap.values()).sort((a, b) =>
    a.localeCompare(b)
  );

  const recallQueueItems: VocabQueueEntry[] = compiledCustomFolder.virtualDeck.entries.map(
    (entry) => ({
      deckId:
        compiledCustomFolder.sourceDeckIdByEntryId[entry.id] || compiledCustomFolder.virtualDeck.id,
      deckTitle: compiledCustomFolder.sourceDeckTitleByEntryId[entry.id] || language,
      entry,
    })
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      <div
        className="border flex flex-col lg:flex-row lg:items-center justify-between gap-3"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-start gap-3">
          <button
            type="button"
            onClick={onBack}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ArrowLeft className="w-4 h-4" />
            {parentFolderName || 'Topics'}
          </button>
          <div>
            <div className="flex items-center gap-2 flex-wrap">
              <span
                className="px-2 py-0.5 text-[0.625rem] font-black border"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {parentFolderName ? 'Sub-topic Folder' : 'Topic Folder'}
              </span>
              <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                Topics › {activeNode?.breadcrumbDisplay || compiledCustomFolder.virtualDeck.title} •{' '}
                {compiledCustomFolder.virtualDeck.entries.length} word(s)
              </span>
            </div>
            <h3 className="text-base sm:text-lg font-black mt-0.5 es-clamp-2" style={{ color: colors.inkBold }}>
              {compiledCustomFolder.virtualDeck.title}
            </h3>
          </div>
        </div>

        <div className="flex flex-wrap gap-1.5 text-xs items-center">
          <div
            className="flex border p-0.5"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <button
              type="button"
              onClick={() => onChangeDeckSubTab('WORDS')}
              className="px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(deckSubTab === 'WORDS'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              A–Z Word List
            </button>
            <button
              type="button"
              onClick={() => onChangeDeckSubTab('RECALL')}
              className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(deckSubTab === 'RECALL'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              SM-2 Recall
            </button>
          </div>

          {activeNode && activeNode.childCount > 0 && (
            <button
              type="button"
              onClick={onToggleIncludeSubfolders}
              className="px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${tokens.controlRadiusPx}px`,
                ...(includeSubfolders
                  ? { backgroundColor: colors.tealLight, borderColor: colors.teal, color: colors.tealDark }
                  : {
                      backgroundColor: colors.badgeWarningBg,
                      borderColor: colors.amber,
                      color: colors.badgeWarningText,
                    }),
              }}
            >
              {includeSubfolders ? 'All Subfolders' : 'Direct Only'}
            </button>
          )}

          {canSubcategorize && (
            <button
              type="button"
              onClick={onOpenAiSubcategorize}
              className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.badgeWarningBg,
                borderColor: colors.amber,
                color: colors.badgeWarningText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <GitBranch className="w-3.5 h-3.5" />
              AI Sub-categorize
            </button>
          )}
        </div>
      </div>

      {deckSubTab === 'RECALL' ? (
        <VocabularyRecallView
          title={compiledCustomFolder.virtualDeck.title}
          items={recallQueueItems}
          srsByDeck={srsByDeck}
          onRateEntry={onRateEntry}
          onToggleBookmark={onToggleWordBookmark}
          onResetSrs={onResetSrsForDecks}
        />
      ) : (
        <div className="space-y-3">
          {/* Child Sub-Folder Drill-Down Cards */}
          {childFolderNodes.length > 0 && onOpenSubfolder && (
            <div
              className="border space-y-2.5"
              style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
            >
              <div className="flex items-center justify-between gap-2">
                <h4 className="text-xs font-black uppercase tracking-wider" style={{ color: colors.muted }}>
                  Child Folders ({childFolderNodes.length})
                </h4>
                <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                  Tap a child folder to drill in
                </span>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                {childFolderNodes.map((child) => (
                  <button
                    key={child.folder.id}
                    type="button"
                    onClick={() => onOpenSubfolder(child.folder.id)}
                    className="p-3 border flex items-center justify-between gap-2.5 text-left min-h-[52px] transition focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      backgroundColor: colors.surfaceVariant,
                      borderColor: colors.borderLight,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                      transitionDuration: `${tokens.motionMs(160)}ms`,
                    }}
                  >
                    <div className="flex items-center gap-2.5 min-w-0 flex-1">
                      <div
                        className="p-2 flex-shrink-0"
                        style={{
                          backgroundColor: colors.tealLight,
                          color: colors.tealDark,
                          borderRadius: `${tokens.controlRadiusPx}px`,
                        }}
                      >
                        <Folder className="w-4 h-4" />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="text-xs font-black truncate" style={{ color: colors.inkBold }}>
                          {child.folder.name}
                        </div>
                        <div className="text-[0.6875rem]" style={{ color: colors.muted }}>
                          {child.cumulativeUniqueWords} word(s)
                          {child.dueCount > 0 ? ` • ${child.dueCount} due` : ''}
                        </div>
                      </div>
                    </div>
                    <ChevronRight className="w-4 h-4 flex-shrink-0" style={{ color: colors.muted }} />
                  </button>
                ))}
              </div>
            </div>
          )}

          <VocabularyFilterToolbar
            searchPlaceholder="Filter words in this topic folder..."
            deckSearch={deckSearch}
            onChangeDeckSearch={onChangeDeckSearch}
            statusFilter={statusFilter}
            onChangeStatusFilter={onChangeStatusFilter}
            hideMeanings={hideMeanings}
            onToggleHideMeanings={onToggleHideMeanings}
            showPreviewsInList={showPreviewsInList}
            onToggleShowPreviewsInList={onToggleShowPreviewsInList}
            categoryOptions={folderCatOptions}
            selectedCategoryFilter={selectedCategoryFilter}
            onChangeCategoryFilter={onChangeCategoryFilter}
            tagOptions={folderTagOptions}
            selectedTagFilter={selectedTagFilter}
            onChangeTagFilter={onChangeTagFilter}
            posOptions={folderPosOptions}
            selectedPosFilter={selectedPosFilter}
            onChangePosFilter={onChangePosFilter}
            filteredCount={filteredCustomFolderItems.length}
            onClearAllFilters={onClearAllFilters}
          />

          {filteredCustomFolderItems.length === 0 ? (
            <div
              className="p-8 border text-center text-xs"
              style={{
                ...resolveCardSurfaceCss(colors, tokens),
                backgroundColor: colors.surfaceVariant,
                color: colors.muted,
              }}
            >
              No matching words in this topic folder.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
              {filteredCustomFolderItems.map((it) =>
                renderWordCard(it.deckId, it.entry, it.deckTitle)
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export interface DeckDetailViewProps extends SharedCardRendererProps, SharedFilterStateProps {
  language: string;
  selectedDeck: VocabularyDeck;
  deckCategoryOptions: string[];
  deckTagOptions: string[];
  deckPosOptions: string[];
  filteredDeckEntries: VocabularyEntry[];
  onBack: () => void;
  onOpenAuditModal: (deck: VocabularyDeck) => void;
  onExportDeckJson: (deck: VocabularyDeck) => void;
}

export const DeckDetailView: React.FC<DeckDetailViewProps> = ({
  language,
  selectedDeck,
  deckCategoryOptions,
  deckTagOptions,
  deckPosOptions,
  filteredDeckEntries,
  onBack,
  onOpenAuditModal,
  onExportDeckJson,
  renderWordCard,
  deckSubTab,
  onChangeDeckSubTab,
  srsByDeck,
  onRateEntry,
  onToggleWordBookmark,
  onResetSrsForDecks,
  deckSearch,
  onChangeDeckSearch,
  statusFilter,
  onChangeStatusFilter,
  hideMeanings,
  onToggleHideMeanings,
  showPreviewsInList,
  onToggleShowPreviewsInList,
  selectedCategoryFilter,
  onChangeCategoryFilter,
  selectedTagFilter,
  onChangeTagFilter,
  selectedPosFilter,
  onChangePosFilter,
  onClearAllFilters,
}) => {
  const { colors, tokens } = useTheme();
  const queueItems = flattenDecksToQueueItems([selectedDeck]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingMdPx}px` }}>
      <div
        className="border flex flex-col lg:flex-row lg:items-center justify-between gap-3"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          backgroundColor: colors.surfaceVariant,
        }}
      >
        <div className="flex items-start gap-3">
          <button
            type="button"
            onClick={onBack}
            className="flex items-center gap-1.5 px-3 py-2 min-h-[44px] border text-xs font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ArrowLeft className="w-4 h-4" />
            {language}
          </button>
          <div>
            <div className="flex items-center gap-2">
              <span
                className="px-2 py-0.5 text-[0.625rem] font-black border"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.pillRadiusPx}px`,
                }}
              >
                {
                  getLevelDescriptor(
                    selectedDeck.levelCode,
                    selectedDeck.language,
                    selectedDeck.customLevelLabel
                  ).shortBadge
                }
              </span>
              <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
                {selectedDeck.domain} • {selectedDeck.entries.length} word(s)
              </span>
            </div>
            <h3 className="text-base sm:text-lg font-black mt-0.5 es-clamp-2" style={{ color: colors.inkBold }}>
              {selectedDeck.title}
            </h3>
          </div>
        </div>

        <div className="flex flex-wrap gap-1.5 text-xs items-center">
          <div
            className="flex border p-0.5"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <button
              type="button"
              onClick={() => onChangeDeckSubTab('WORDS')}
              className="px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(deckSubTab === 'WORDS'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              A–Z Word List
            </button>
            <button
              type="button"
              onClick={() => onChangeDeckSubTab('RECALL')}
              className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] font-bold focus-visible:outline-none focus-visible:ring-2"
              style={{
                borderRadius: `${Math.max(4, tokens.controlRadiusPx - 2)}px`,
                ...(deckSubTab === 'RECALL'
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText }
                  : { color: colors.ink }),
              }}
            >
              <Layers className="w-3.5 h-3.5" />
              SM-2 Recall
            </button>
          </div>

          <button
            type="button"
            onClick={() => onOpenAuditModal(selectedDeck)}
            className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.tealDark,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <ShieldCheck className="w-3.5 h-3.5" />
            Audit
          </button>

          <button
            type="button"
            onClick={() => onExportDeckJson(selectedDeck)}
            className="flex items-center gap-1 px-3 py-1.5 min-h-[44px] border font-bold focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.ink,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Download className="w-3.5 h-3.5" />
            Export JSON
          </button>
        </div>
      </div>

      {deckSubTab === 'RECALL' ? (
        <VocabularyRecallView
          title={selectedDeck.title}
          items={queueItems}
          srsByDeck={srsByDeck}
          onRateEntry={onRateEntry}
          onToggleBookmark={onToggleWordBookmark}
          onResetSrs={onResetSrsForDecks}
        />
      ) : (
        <div className="space-y-3">
          <VocabularyFilterToolbar
            searchPlaceholder="Filter words in this deck..."
            deckSearch={deckSearch}
            onChangeDeckSearch={onChangeDeckSearch}
            statusFilter={statusFilter}
            onChangeStatusFilter={onChangeStatusFilter}
            hideMeanings={hideMeanings}
            onToggleHideMeanings={onToggleHideMeanings}
            showPreviewsInList={showPreviewsInList}
            onToggleShowPreviewsInList={onToggleShowPreviewsInList}
            categoryOptions={deckCategoryOptions}
            selectedCategoryFilter={selectedCategoryFilter}
            onChangeCategoryFilter={onChangeCategoryFilter}
            tagOptions={deckTagOptions}
            selectedTagFilter={selectedTagFilter}
            onChangeTagFilter={onChangeTagFilter}
            posOptions={deckPosOptions}
            selectedPosFilter={selectedPosFilter}
            onChangePosFilter={onChangePosFilter}
            filteredCount={filteredDeckEntries.length}
            onClearAllFilters={onClearAllFilters}
          />

          {filteredDeckEntries.length === 0 ? (
            <div
              className="p-8 border text-center text-xs"
              style={{
                ...resolveCardSurfaceCss(colors, tokens),
                backgroundColor: colors.surfaceVariant,
                color: colors.muted,
              }}
            >
              No matching words in this deck.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: `${tokens.spacingSmPx}px` }}>
              {filteredDeckEntries.map((entry) => renderWordCard(selectedDeck.id, entry))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
