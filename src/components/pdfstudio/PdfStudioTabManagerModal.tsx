import React, { useMemo, useState } from 'react';
import {
  CheckSquare,
  FolderPlus,
  Grid,
  Info,
  List,
  Lock,
  MoreVertical,
  Pin,
  Plus,
  RotateCcw,
  Search,
  Square,
  Trash2,
  X,
} from 'lucide-react';
import {
  formatBytesHuman,
  getStudyDocProgressPercent,
  type DocumentSession,
  type StudyDocumentRecord,
  type TabGroup,
} from '../../types/studyDocs';
import type { PendingWebTabClosePrompt } from '../../hooks/usePdfWorkspaceSessions';
import { filterWorkspaceTabs, resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';
import {
  PDF_TAB_COLOR_PRESETS,
  PdfTabContextMenu,
  type PdfTabContextActions,
} from './PdfStudioTabStrip';

interface PdfStudioTabManagerModalProps {
  isOpen: boolean;
  openSessions: DocumentSession[];
  closedSessions: DocumentSession[];
  activeSessionId: string | null;
  documentsById: Map<string, StudyDocumentRecord>;
  tabGroups: TabGroup[];
  isExpandedDesktop: boolean;
  actions: PdfTabContextActions;
  onBulkCloseTabs: (sessionIds: string[]) => void;
  onBulkMoveToGroup: (sessionIds: string[], groupId: string | null) => void;
  onCreateTabGroup: (name: string) => void;
  onAddFromLibrary: () => void;
  onOpenGroupsAndPresets?: () => void;
  onClose: () => void;
}

export const PdfStudioTabManagerModal: React.FC<PdfStudioTabManagerModalProps> = ({
  isOpen,
  openSessions,
  closedSessions,
  activeSessionId,
  documentsById,
  tabGroups,
  isExpandedDesktop,
  actions,
  onBulkCloseTabs,
  onBulkMoveToGroup,
  onCreateTabGroup,
  onAddFromLibrary,
  onOpenGroupsAndPresets,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [searchQuery, setSearchQuery] = useState('');
  const [groupFilter, setGroupFilter] = useState<string | null>(null);
  const [gridView, setGridView] = useState(false);
  const [bulkMode, setBulkMode] = useState(false);
  const [selectedIds, setSelectedIds] = useState<Set<string>>(() => new Set());
  const [openMenuSessionId, setOpenMenuSessionId] = useState<string | null>(null);
  const [showNewGroupInput, setShowNewGroupInput] = useState(false);
  const [newGroupName, setNewGroupName] = useState('');
  const [showBulkMovePicker, setShowBulkMovePicker] = useState(false);

  const groupsById = useMemo(
    () => new Map(tabGroups.map((g) => [g.id, g])),
    [tabGroups]
  );

  const filteredSessions = useMemo(
    () =>
      filterWorkspaceTabs({
        sessions: openSessions,
        documentsById,
        groupsById,
        query: searchQuery,
        groupIdFilter: groupFilter,
      }),
    [openSessions, documentsById, groupsById, searchQuery, groupFilter]
  );

  if (!isOpen) return null;

  const toggleSelect = (id: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.58)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid="pdf-tab-manager-modal"
        className="w-full max-w-2xl max-h-[88dvh] flex flex-col border shadow-2xl overflow-hidden"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div
          className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 border-b"
          style={{ borderColor: colors.border }}
        >
          <div>
            <h3 className="text-sm sm:text-base font-black" style={{ color: colors.inkBold }}>
              Open Tabs ({openSessions.length})
            </h3>
            <p className="text-[11px]" style={{ color: colors.inkMuted }}>
              Search, filter by study group, reorder or bulk-manage tabs without closing active work.
            </p>
          </div>
          <div className="flex items-center gap-1.5">
            {isExpandedDesktop && (
              <button
                type="button"
                onClick={() => setGridView((v) => !v)}
                aria-label="Toggle list or grid view"
                className="min-w-[38px] min-h-[38px] flex items-center justify-center border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                {gridView ? <List className="w-4 h-4" /> : <Grid className="w-4 h-4" />}
              </button>
            )}
            <button
              type="button"
              data-testid="pdf-tab-manager-bulk-toggle"
              onClick={() => {
                setBulkMode((v) => !v);
                setSelectedIds(new Set());
              }}
              className="min-h-[38px] px-3 py-1 text-xs font-bold border"
              style={{
                backgroundColor: bulkMode ? colors.tealLight : colors.surfaceVariant,
                borderColor: bulkMode ? colors.teal : colors.border,
                color: bulkMode ? colors.tealDark : colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {bulkMode ? 'Done' : 'Bulk Select'}
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="Close tab manager"
              className="min-w-[38px] min-h-[38px] flex items-center justify-center"
            >
              <X className="w-4 h-4" style={{ color: colors.muted }} />
            </button>
          </div>
        </div>

        {/* Search + Group Filters */}
        <div className="p-3 sm:px-4 space-y-2.5 border-b" style={{ borderColor: colors.borderLight }}>
          <div className="relative">
            <Search className="w-4 h-4 absolute left-3 top-3" style={{ color: colors.muted }} />
            <input
              type="text"
              data-testid="pdf-tab-manager-search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search tab label, filename, subject, or group…"
              className="w-full min-h-[40px] pl-9 pr-8 py-1.5 text-xs border"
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
                aria-label="Clear tab search"
                className="absolute right-1.5 top-1.5 min-w-[28px] min-h-[28px] flex items-center justify-center"
              >
                <X className="w-3.5 h-3.5" style={{ color: colors.muted }} />
              </button>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-1.5">
            <FilterChip
              active={groupFilter === null}
              label={`All (${openSessions.length})`}
              onClick={() => setGroupFilter(null)}
            />
            <FilterChip
              active={groupFilter === '__UNGROUPED__'}
              label="Ungrouped"
              onClick={() => setGroupFilter('__UNGROUPED__')}
            />
            {tabGroups.map((grp) => (
              <FilterChip
                key={grp.id}
                active={groupFilter === grp.id}
                label={grp.name}
                onClick={() => setGroupFilter(grp.id)}
              />
            ))}
            <button
              type="button"
              onClick={() => setShowNewGroupInput((v) => !v)}
              className="min-h-[32px] px-2.5 py-1 text-[11px] font-bold border border-dashed flex items-center gap-1"
              style={{
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              <FolderPlus className="w-3.5 h-3.5" />
              <span>New Group</span>
            </button>
          </div>

          {showNewGroupInput && (
            <div className="flex gap-2 items-center">
              <input
                type="text"
                value={newGroupName}
                onChange={(e) => setNewGroupName(e.target.value)}
                placeholder="e.g., GS Paper 2, Polity, Current Affairs"
                className="flex-1 min-h-[36px] px-2.5 py-1 text-xs border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              />
              <button
                type="button"
                onClick={() => {
                  if (!newGroupName.trim()) return;
                  onCreateTabGroup(newGroupName.trim());
                  setNewGroupName('');
                  setShowNewGroupInput(false);
                }}
                className="min-h-[36px] px-3 text-xs font-extrabold"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Create
              </button>
            </div>
          )}

          {/* Reopen Last Closed Banner */}
          {closedSessions.length > 0 && (
            <div
              className="flex items-center justify-between gap-2 px-3 py-2 border text-xs"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <span className="font-bold truncate" style={{ color: colors.tealDark }}>
                {closedSessions.length} recently closed{' '}
                {closedSessions.length === 1 ? 'tab' : 'tabs'} available
              </span>
              <button
                type="button"
                onClick={actions.onReopenLastClosed}
                className="min-h-[32px] px-2.5 py-1 text-xs font-extrabold flex items-center gap-1 shrink-0"
                style={{
                  backgroundColor: colors.teal,
                  color: colors.onAccentText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>Reopen Last</span>
              </button>
            </div>
          )}

          {/* Bulk Action Bar */}
          {bulkMode && (
            <div
              className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 border text-xs"
              style={{
                backgroundColor: colors.amberLight,
                borderColor: colors.amber,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <span className="font-black" style={{ color: colors.inkBold }}>
                {selectedIds.size} selected
              </span>
              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setSelectedIds(new Set(filteredSessions.map((s) => s.sessionId)))}
                  className="min-h-[32px] px-2 font-bold border bg-white"
                  style={{ borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}
                >
                  Select All
                </button>
                <button
                  type="button"
                  onClick={() => setSelectedIds(new Set())}
                  className="min-h-[32px] px-2 font-bold border bg-white"
                  style={{ borderColor: colors.border, borderRadius: `${tokens.controlRadiusPx}px` }}
                >
                  Clear
                </button>
                <button
                  type="button"
                  disabled={selectedIds.size === 0}
                  onClick={() => setShowBulkMovePicker(true)}
                  className="min-h-[32px] px-2.5 font-bold border bg-white disabled:opacity-45"
                  style={{ borderColor: colors.teal, color: colors.tealDark, borderRadius: `${tokens.controlRadiusPx}px` }}
                >
                  Move to Group
                </button>
                <button
                  type="button"
                  data-testid="pdf-bulk-close-selected-btn"
                  disabled={selectedIds.size === 0}
                  onClick={() => {
                    onBulkCloseTabs(Array.from(selectedIds));
                    setSelectedIds(new Set());
                    setBulkMode(false);
                  }}
                  className="min-h-[32px] px-2.5 font-extrabold border bg-white disabled:opacity-45 flex items-center gap-1"
                  style={{ borderColor: colors.red, color: colors.red, borderRadius: `${tokens.controlRadiusPx}px` }}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Close Selected</span>
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Bulk Move Inline Selector */}
        {showBulkMovePicker && (
          <div
            className="px-4 py-2.5 border-b flex flex-wrap items-center gap-1.5 text-xs"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
          >
            <span className="font-bold mr-1" style={{ color: colors.inkBold }}>
              Move {selectedIds.size} tab(s) to:
            </span>
            <button
              type="button"
              onClick={() => {
                onBulkMoveToGroup(Array.from(selectedIds), null);
                setShowBulkMovePicker(false);
                setBulkMode(false);
                setSelectedIds(new Set());
              }}
              className="px-2.5 py-1 font-bold border bg-white"
              style={{ borderColor: colors.border, borderRadius: `${tokens.pillRadiusPx}px` }}
            >
              Ungrouped
            </button>
            {tabGroups.map((g) => (
              <button
                key={g.id}
                type="button"
                onClick={() => {
                  onBulkMoveToGroup(Array.from(selectedIds), g.id);
                  setShowBulkMovePicker(false);
                  setBulkMode(false);
                  setSelectedIds(new Set());
                }}
                className="px-2.5 py-1 font-bold border bg-white"
                style={{ borderColor: colors.teal, color: colors.tealDark, borderRadius: `${tokens.pillRadiusPx}px` }}
              >
                {g.name}
              </button>
            ))}
            <button
              type="button"
              onClick={() => setShowBulkMovePicker(false)}
              className="ml-auto text-xs font-bold underline"
              style={{ color: colors.inkMuted }}
            >
              Cancel
            </button>
          </div>
        )}

        {/* Tab Rows */}
        <div className="flex-1 overflow-y-auto p-3 sm:px-4">
          {filteredSessions.length === 0 ? (
            <div
              className="p-6 text-center text-xs border border-dashed"
              style={{ borderColor: colors.border, color: colors.inkMuted, borderRadius: `${tokens.cardRadiusPx}px` }}
            >
              No matching open tabs found.
            </div>
          ) : (
            <div className={gridView && isExpandedDesktop ? 'grid grid-cols-2 gap-2.5' : 'space-y-2'}>
              {filteredSessions.map((sess) => {
                const doc = documentsById.get(sess.documentId);
                const grp = sess.groupId ? groupsById.get(sess.groupId) : undefined;
                const isActive = sess.sessionId === activeSessionId;
                const selected = selectedIds.has(sess.sessionId);
                const title = resolveTabDisplayTitle(sess, doc);
                const progressPct = doc ? getStudyDocProgressPercent(doc) : 0;

                return (
                  <div
                    key={sess.sessionId}
                    data-testid={`pdf-manager-row-${sess.sessionId}`}
                    className="relative flex items-center gap-2 p-2.5 border transition"
                    style={{
                      backgroundColor: isActive ? colors.tealLight : colors.surfaceVariant,
                      borderColor: isActive ? colors.teal : sess.colorTagHex || colors.border,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                    }}
                  >
                    {bulkMode && (
                      <button
                        type="button"
                        onClick={() => toggleSelect(sess.sessionId)}
                        aria-label={`Select ${title}`}
                        className="min-w-[36px] min-h-[36px] flex items-center justify-center shrink-0"
                      >
                        {selected ? (
                          <CheckSquare className="w-4 h-4" style={{ color: colors.tealDark }} />
                        ) : (
                          <Square className="w-4 h-4" style={{ color: colors.inkMuted }} />
                        )}
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => {
                        if (bulkMode) {
                          toggleSelect(sess.sessionId);
                        } else {
                          actions.onActivateTab(sess.sessionId);
                          onClose();
                        }
                      }}
                      className="flex-1 min-w-0 text-left space-y-0.5"
                    >
                      <div className="flex items-center gap-1.5">
                        {sess.colorTagHex && (
                          <span
                            className="w-2.5 h-2.5 rounded-full shrink-0"
                            style={{ backgroundColor: sess.colorTagHex }}
                          />
                        )}
                        {sess.isPinned && (
                          <Pin className="w-3 h-3 shrink-0" style={{ color: colors.tealDark }} />
                        )}
                        {sess.isLocked && (
                          <Lock className="w-3 h-3 shrink-0" style={{ color: colors.amber }} />
                        )}
                        <span
                          className="text-xs sm:text-sm font-black truncate"
                          style={{ color: colors.inkBold }}
                        >
                          {title}
                        </span>
                      </div>
                      <div className="text-[11px] flex flex-wrap items-center gap-1.5" style={{ color: colors.inkMuted }}>
                        <span className="font-bold">
                          Page {sess.currentPage + 1}/{doc?.pageCount ?? '?'}
                        </span>
                        <span>• {Math.round(sess.zoomScale * 100)}%</span>
                        {doc && <span>• {progressPct}% read</span>}
                        {doc?.linkedSubject && <span>• {doc.linkedSubject}</span>}
                        {grp && (
                          <span
                            className="px-1.5 py-0.5 text-[10px] font-bold"
                            style={{
                              backgroundColor: colors.surface,
                              color: colors.tealDark,
                              borderRadius: `${tokens.pillRadiusPx}px`,
                            }}
                          >
                            {grp.name}
                          </span>
                        )}
                      </div>
                    </button>

                    <div className="flex items-center gap-0.5 shrink-0">
                      <button
                        type="button"
                        aria-label={`More actions for ${title}`}
                        onClick={() =>
                          setOpenMenuSessionId((cur) =>
                            cur === sess.sessionId ? null : sess.sessionId
                          )
                        }
                        className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded"
                      >
                        <MoreVertical className="w-4 h-4" style={{ color: colors.inkBold }} />
                      </button>
                      <button
                        type="button"
                        aria-label={`Close ${title}`}
                        onClick={() => actions.onCloseTab(sess.sessionId)}
                        className="min-w-[36px] min-h-[36px] flex items-center justify-center rounded"
                      >
                        <X className="w-4 h-4" style={{ color: colors.inkMuted }} />
                      </button>
                    </div>

                    {openMenuSessionId === sess.sessionId && (
                      <PdfTabContextMenu
                        session={sess}
                        doc={doc}
                        closedSessionsCount={closedSessions.length}
                        actions={actions}
                        onCloseMenu={() => setOpenMenuSessionId(null)}
                      />
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Footer */}
        <div
          className="flex flex-wrap items-center justify-between gap-2 px-4 py-2.5 border-t"
          style={{ borderColor: colors.border }}
        >
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                onClose();
                onAddFromLibrary();
              }}
              className="min-h-[38px] px-3 py-1.5 text-xs font-extrabold border flex items-center gap-1.5"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: colors.tealDark,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Open from Library</span>
            </button>
            {onOpenGroupsAndPresets && (
              <button
                type="button"
                data-testid="pdf-tab-manager-presets-btn"
                onClick={() => {
                  onClose();
                  onOpenGroupsAndPresets();
                }}
                className="min-h-[38px] px-3 py-1.5 text-xs font-bold border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Groups &amp; Presets
              </button>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] px-4 py-1.5 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

const FilterChip: React.FC<{
  active: boolean;
  label: string;
  onClick: () => void;
}> = ({ active, label, onClick }) => {
  const { colors, tokens } = useTheme();
  return (
    <button
      type="button"
      onClick={onClick}
      className="min-h-[32px] px-2.5 py-1 text-[11px] font-bold border"
      style={{
        backgroundColor: active ? colors.teal : colors.surfaceVariant,
        borderColor: active ? colors.teal : colors.border,
        color: active ? colors.onAccentText : colors.inkBold,
        borderRadius: `${tokens.pillRadiusPx}px`,
      }}
    >
      {label}
    </button>
  );
};

export const PdfStudioRenameTabModal: React.FC<{
  target: DocumentSession | null;
  sourceDocTitle: string;
  onSave: (sessionId: string, label: string) => void;
  onClose: () => void;
}> = ({ target, sourceDocTitle, onSave, onClose }) => {
  const { colors, tokens } = useTheme();
  const [draft, setDraft] = useState(target?.tabLabel || '');
  React.useEffect(() => {
    setDraft(target?.tabLabel || '');
  }, [target]);

  if (!target) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
          Rename Tab Label
        </h3>
        <p className="text-[11px]" style={{ color: colors.inkMuted }}>
          Customizes only this tab label; original PDF filename (&ldquo;{sourceDocTitle}&rdquo;) stays unchanged.
        </p>
        <input
          type="text"
          autoFocus
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          placeholder="Leave blank to show PDF filename"
          className="w-full min-h-[40px] px-3 py-1.5 text-xs border"
          style={{
            backgroundColor: colors.surfaceVariant,
            borderColor: colors.border,
            color: colors.inkBold,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        />
        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] px-3 text-xs font-bold border"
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
            onClick={() => onSave(target.sessionId, draft)}
            className="min-h-[38px] px-4 text-xs font-extrabold"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Save Label
          </button>
        </div>
      </div>
    </div>
  );
};

export const PdfStudioColorTagModal: React.FC<{
  target: DocumentSession | null;
  onSelectColor: (sessionId: string, hex: string) => void;
  onClose: () => void;
}> = ({ target, onSelectColor, onClose }) => {
  const { colors, tokens } = useTheme();
  if (!target) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-xs p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
          Select Tab Color Tag
        </h3>
        <div className="grid grid-cols-2 gap-2">
          {PDF_TAB_COLOR_PRESETS.map((preset) => {
            const active = (target.colorTagHex || '') === preset.hex;
            return (
              <button
                key={preset.label}
                type="button"
                onClick={() => onSelectColor(target.sessionId, preset.hex)}
                className="min-h-[38px] px-2.5 py-1.5 border flex items-center gap-2 text-xs font-bold"
                style={{
                  backgroundColor: active ? colors.tealLight : colors.surfaceVariant,
                  borderColor: active ? colors.teal : colors.border,
                  color: colors.inkBold,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <span
                  className="w-3.5 h-3.5 rounded-full border shrink-0"
                  style={{
                    backgroundColor: preset.hex || colors.surface,
                    borderColor: colors.border,
                  }}
                />
                <span>{preset.label}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

export const PdfStudioMoveGroupModal: React.FC<{
  target: DocumentSession | null;
  tabGroups: TabGroup[];
  onMoveToGroup: (sessionId: string, groupId: string | null) => void;
  onCreateGroup: (name: string) => void;
  onClose: () => void;
}> = ({ target, tabGroups, onMoveToGroup, onCreateGroup, onClose }) => {
  const { colors, tokens } = useTheme();
  const [newName, setNewName] = useState('');
  if (!target) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
          Move Tab to Group
        </h3>
        <div className="space-y-1.5 max-h-48 overflow-y-auto">
          <button
            type="button"
            onClick={() => onMoveToGroup(target.sessionId, null)}
            className="w-full min-h-[38px] px-3 py-1.5 text-left text-xs font-bold border"
            style={{
              backgroundColor: target.groupId === null ? colors.tealLight : colors.surfaceVariant,
              borderColor: target.groupId === null ? colors.teal : colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Ungrouped
          </button>
          {tabGroups.map((grp) => (
            <button
              key={grp.id}
              type="button"
              onClick={() => onMoveToGroup(target.sessionId, grp.id)}
              className="w-full min-h-[38px] px-3 py-1.5 text-left text-xs font-bold border"
              style={{
                backgroundColor: target.groupId === grp.id ? colors.tealLight : colors.surfaceVariant,
                borderColor: target.groupId === grp.id ? colors.teal : colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              {grp.name}
            </button>
          ))}
        </div>
        <div className="flex gap-2 pt-1 border-t" style={{ borderColor: colors.borderLight }}>
          <input
            type="text"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            placeholder="New group name…"
            className="flex-1 min-h-[36px] px-2.5 text-xs border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          />
          <button
            type="button"
            onClick={() => {
              if (!newName.trim()) return;
              onCreateGroup(newName.trim());
              setNewName('');
            }}
            className="min-h-[36px] px-3 text-xs font-extrabold"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Add
          </button>
        </div>
      </div>
    </div>
  );
};

export const PdfStudioDocInfoModal: React.FC<{
  doc: StudyDocumentRecord | null;
  onClose: () => void;
}> = ({ doc, onClose }) => {
  const { colors, tokens } = useTheme();
  if (!doc) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-sm p-4 border space-y-2.5 shadow-2xl text-xs"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
          color: colors.inkBold,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-black flex items-center gap-1.5">
            <Info className="w-4 h-4" style={{ color: colors.teal }} />
            <span>Document Info</span>
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close document info"
            className="min-w-[32px] min-h-[32px] flex items-center justify-center"
          >
            <X className="w-4 h-4" style={{ color: colors.muted }} />
          </button>
        </div>
        <div className="space-y-1.5">
          <div><strong>Filename:</strong> {doc.title}</div>
          <div><strong>Format:</strong> {doc.mimeType}</div>
          <div><strong>Pages:</strong> {doc.pageCount}</div>
          <div><strong>Size:</strong> {formatBytesHuman(doc.byteSize)}</div>
          <div><strong>Subject Tag:</strong> {doc.linkedSubject || 'None'}</div>
          <div><strong>Progress:</strong> {getStudyDocProgressPercent(doc)}%</div>
          <div className="break-all text-[10px]" style={{ color: colors.inkMuted }}>
            <strong>SHA-256:</strong> {doc.sha256Hash}
          </div>
        </div>
      </div>
    </div>
  );
};

export const PdfStudioPendingCloseModal: React.FC<{
  prompt: PendingWebTabClosePrompt | null;
  onConfirmClose: () => void;
  onDismiss: () => void;
}> = ({ prompt, onConfirmClose, onDismiss }) => {
  const { colors, tokens } = useTheme();
  if (!prompt) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.56)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid="pdf-pending-close-modal"
        className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
          Close Protected Tab?
        </h3>
        <p className="text-xs" style={{ color: colors.ink }}>
          {prompt.message} Closing will move it to Reopen Closed Tabs. Continue?
        </p>
        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="min-h-[38px] px-3 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Keep Open
          </button>
          <button
            type="button"
            onClick={onConfirmClose}
            className="min-h-[38px] px-4 text-xs font-extrabold"
            style={{
              backgroundColor: colors.red,
              color: '#FFFFFF',
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Close Anyway
          </button>
        </div>
      </div>
    </div>
  );
};
