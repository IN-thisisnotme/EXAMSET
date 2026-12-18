import React, { useState } from 'react';
import {
  AlertTriangle,
  BookmarkCheck,
  ChevronDown,
  ChevronUp,
  Edit3,
  Folder,
  FolderOpen,
  Link2,
  Plus,
  Save,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import type {
  DocumentSession,
  SplitDirection,
  StudyDocumentRecord,
  TabGroup,
  WorkspacePreset,
} from '../../types/studyDocs';
import type { MissingWebPresetRecovery } from '../../hooks/usePdfWorkspaceSessions';
import { resolveTabDisplayTitle } from '../../utils/pdfWorkspaceSessions';
import { useTheme } from '../../theme/ThemeProvider';

const STUDY_GROUP_COLORS: Array<{ hex: string; label: string }> = [
  { hex: '#0F766E', label: 'Teal' },
  { hex: '#2563EB', label: 'Blue' },
  { hex: '#D97706', label: 'Amber' },
  { hex: '#7C3AED', label: 'Violet' },
  { hex: '#DC2626', label: 'Red' },
];

const QUICK_WORKSPACE_TEMPLATES = [
  'GS Prelims',
  'Current Affairs',
  'Optional Paper',
  'Essay Prep',
  'CSAT Practice',
];

interface PdfStudioWorkspacePresetsModalProps {
  isOpen: boolean;
  openSessions: DocumentSession[];
  tabGroups: TabGroup[];
  workspacePresets: WorkspacePreset[];
  splitDirection: SplitDirection;
  onSaveWorkspacePreset: (name: string, description: string) => void;
  onOpenWorkspacePreset: (presetId: string) => void;
  onDeleteWorkspacePreset: (presetId: string) => void;
  onCreateTabGroup: (name: string, colorHex: string) => void;
  onRenameTabGroup: (groupId: string, newName: string) => void;
  onToggleTabGroupCollapsed: (groupId: string) => void;
  onDeleteTabGroup: (groupId: string) => void;
  onClose: () => void;
}

export const PdfStudioWorkspacePresetsModal: React.FC<PdfStudioWorkspacePresetsModalProps> = ({
  isOpen,
  openSessions,
  tabGroups,
  workspacePresets,
  splitDirection,
  onSaveWorkspacePreset,
  onOpenWorkspacePreset,
  onDeleteWorkspacePreset,
  onCreateTabGroup,
  onRenameTabGroup,
  onToggleTabGroupCollapsed,
  onDeleteTabGroup,
  onClose,
}) => {
  const { colors, tokens } = useTheme();
  const [activeSection, setActiveSection] = useState<'PRESETS' | 'GROUPS'>('PRESETS');
  const [presetNameInput, setPresetNameInput] = useState('');
  const [presetDescInput, setPresetDescInput] = useState('');
  const [newGroupNameInput, setNewGroupNameInput] = useState('');
  const [newGroupColorHex, setNewGroupColorHex] = useState('#0F766E');
  const [renamingGroupId, setRenamingGroupId] = useState<string | null>(null);
  const [renameGroupDraft, setRenameGroupDraft] = useState('');

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.58)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid="pdf-workspace-presets-modal"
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
          className="flex items-center justify-between gap-2 px-4 py-3 border-b"
          style={{ borderColor: colors.border }}
        >
          <div className="min-w-0">
            <h3 className="text-sm sm:text-base font-black" style={{ color: colors.inkBold }}>
              Tab Groups &amp; Workspace Presets
            </h3>
            <p className="text-[11px]" style={{ color: colors.inkMuted }}>
              Save multi-tab study sets &amp; split views. Deleting groups or presets never deletes PDFs.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Tab Groups and Workspace Presets"
            data-testid="pdf-presets-modal-close-btn"
            className="min-w-[40px] min-h-[40px] flex items-center justify-center shrink-0"
          >
            <X className="w-4 h-4" style={{ color: colors.muted }} />
          </button>
        </div>

        {/* Section Switcher */}
        <div className="flex items-center gap-2 px-4 py-2.5 border-b" style={{ borderColor: colors.borderLight }}>
          <button
            type="button"
            data-testid="pdf-section-presets-tab"
            onClick={() => setActiveSection('PRESETS')}
            className="min-h-[38px] px-3 py-1.5 text-xs font-extrabold border"
            style={{
              backgroundColor: activeSection === 'PRESETS' ? colors.tealLight : colors.surfaceVariant,
              borderColor: activeSection === 'PRESETS' ? colors.teal : colors.border,
              color: activeSection === 'PRESETS' ? colors.tealDark : colors.inkBold,
              borderRadius: `${tokens.pillRadiusPx}px`,
            }}
          >
            Workspace Presets ({workspacePresets.length})
          </button>
          <button
            type="button"
            data-testid="pdf-section-groups-tab"
            onClick={() => setActiveSection('GROUPS')}
            className="min-h-[38px] px-3 py-1.5 text-xs font-extrabold border"
            style={{
              backgroundColor: activeSection === 'GROUPS' ? colors.tealLight : colors.surfaceVariant,
              borderColor: activeSection === 'GROUPS' ? colors.teal : colors.border,
              color: activeSection === 'GROUPS' ? colors.tealDark : colors.inkBold,
              borderRadius: `${tokens.pillRadiusPx}px`,
            }}
          >
            Tab Groups ({tabGroups.length})
          </button>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {activeSection === 'PRESETS' ? (
            <>
              <div
                className="p-3 border space-y-2.5"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.cardRadiusPx}px`,
                }}
              >
                <div className="text-xs font-black" style={{ color: colors.inkBold }}>
                  Save Current Workspace ({openSessions.length} open{' '}
                  {openSessions.length === 1 ? 'tab' : 'tabs'}
                  {splitDirection !== 'NONE'
                    ? ` • ${splitDirection === 'VERTICAL' ? 'Side-by-Side' : 'Top / Bottom'}`
                    : ''}
                  )
                </div>

                <div className="flex flex-wrap gap-1.5">
                  {QUICK_WORKSPACE_TEMPLATES.map((tpl) => {
                    const selected = presetNameInput === tpl;
                    return (
                      <button
                        key={tpl}
                        type="button"
                        onClick={() => setPresetNameInput(tpl)}
                        className="min-h-[32px] px-2.5 py-1 text-[11px] font-bold border"
                        style={{
                          backgroundColor: selected ? colors.tealLight : colors.surface,
                          borderColor: selected ? colors.teal : colors.border,
                          color: selected ? colors.tealDark : colors.inkBold,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        {tpl}
                      </button>
                    );
                  })}
                </div>

                <input
                  type="text"
                  data-testid="pdf-preset-name-input"
                  value={presetNameInput}
                  onChange={(e) => setPresetNameInput(e.target.value)}
                  placeholder="Preset name (e.g., GS Polity + Laxmikanth PYQs)"
                  className="w-full min-h-[40px] px-3 py-1.5 text-xs border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                <input
                  type="text"
                  data-testid="pdf-preset-desc-input"
                  value={presetDescInput}
                  onChange={(e) => setPresetDescInput(e.target.value)}
                  placeholder="Description (optional — pages, revision targets, or notes)"
                  className="w-full min-h-[38px] px-3 py-1.5 text-xs border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                <button
                  type="button"
                  data-testid="pdf-preset-save-btn"
                  disabled={openSessions.length === 0}
                  onClick={() => {
                    const cleanName =
                      presetNameInput.trim() || `Workspace ${workspacePresets.length + 1}`;
                    onSaveWorkspacePreset(cleanName, presetDescInput.trim());
                    setPresetNameInput('');
                    setPresetDescInput('');
                  }}
                  className="w-full min-h-[42px] px-4 py-2 text-xs font-extrabold flex items-center justify-center gap-1.5 disabled:opacity-45"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Save className="w-4 h-4" />
                  <span>Save Current Tabs &amp; Split Layout</span>
                </button>
              </div>

              {workspacePresets.length === 0 ? (
                <div
                  className="p-6 text-center border border-dashed space-y-1.5"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.cardRadiusPx}px`,
                  }}
                >
                  <BookmarkCheck className="w-7 h-7 mx-auto" style={{ color: colors.muted }} />
                  <div className="text-xs font-extrabold" style={{ color: colors.inkBold }}>
                    No saved workspace presets yet
                  </div>
                  <p className="text-[11px]" style={{ color: colors.inkMuted }}>
                    Save your open PDFs above to reopen exact pages, zoom levels, and split layouts anytime.
                  </p>
                </div>
              ) : (
                <div className="space-y-2">
                  {workspacePresets.map((preset) => (
                    <div
                      key={preset.id}
                      data-testid={`pdf-preset-card-${preset.id}`}
                      className="p-3 border space-y-2.5"
                      style={{
                        backgroundColor: colors.surface,
                        borderColor: colors.border,
                        borderRadius: `${tokens.cardRadiusPx}px`,
                      }}
                    >
                      <div>
                        <div className="text-sm font-black truncate" style={{ color: colors.inkBold }}>
                          {preset.name}
                        </div>
                        <div className="text-[11px]" style={{ color: colors.inkMuted }}>
                          {preset.tabs.length} {preset.tabs.length === 1 ? 'tab' : 'tabs'}
                          {preset.splitDirection !== 'NONE'
                            ? ` • Split: ${
                                preset.splitDirection === 'VERTICAL' ? 'Side-by-Side' : 'Top / Bottom'
                              } (${Math.round(preset.splitRatio * 100)}%)`
                            : ''}
                        </div>
                        {preset.description && (
                          <p className="text-[11px] mt-0.5 line-clamp-2" style={{ color: colors.inkMuted }}>
                            {preset.description}
                          </p>
                        )}
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          data-testid={`pdf-preset-open-btn-${preset.id}`}
                          onClick={() => {
                            onOpenWorkspacePreset(preset.id);
                            onClose();
                          }}
                          className="flex-1 min-h-[40px] px-3 py-1.5 text-xs font-extrabold flex items-center justify-center gap-1.5"
                          style={{
                            backgroundColor: colors.teal,
                            color: colors.onAccentText,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                        >
                          <FolderOpen className="w-3.5 h-3.5" />
                          <span>Open Workspace</span>
                        </button>
                        <button
                          type="button"
                          data-testid={`pdf-preset-delete-btn-${preset.id}`}
                          onClick={() => onDeleteWorkspacePreset(preset.id)}
                          aria-label={`Delete preset ${preset.name}`}
                          className="min-h-[40px] px-3 py-1.5 text-xs font-bold border flex items-center gap-1"
                          style={{
                            backgroundColor: colors.surfaceVariant,
                            borderColor: colors.red,
                            color: colors.red,
                            borderRadius: `${tokens.controlRadiusPx}px`,
                          }}
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                          <span>Delete</span>
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </>
          ) : (
            <>
              <div
                className="p-3 border space-y-2.5"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.cardRadiusPx}px`,
                }}
              >
                <div className="text-xs font-black" style={{ color: colors.inkBold }}>
                  Create Study Tab Group
                </div>
                <input
                  type="text"
                  data-testid="pdf-group-name-input"
                  value={newGroupNameInput}
                  onChange={(e) => setNewGroupNameInput(e.target.value)}
                  placeholder="Group name (e.g., Polity, Economy, Geography)"
                  className="w-full min-h-[40px] px-3 py-1.5 text-xs border"
                  style={{
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    color: colors.inkBold,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                />
                <div className="flex flex-wrap gap-1.5">
                  {STUDY_GROUP_COLORS.map((c) => {
                    const active = newGroupColorHex === c.hex;
                    return (
                      <button
                        key={c.hex}
                        type="button"
                        onClick={() => setNewGroupColorHex(c.hex)}
                        className="min-h-[34px] px-2.5 py-1 text-[11px] font-bold border flex items-center gap-1.5"
                        style={{
                          backgroundColor: active ? colors.tealLight : colors.surface,
                          borderColor: active ? colors.teal : colors.border,
                          color: colors.inkBold,
                          borderRadius: `${tokens.pillRadiusPx}px`,
                        }}
                      >
                        <span
                          className="w-2.5 h-2.5 rounded-full shrink-0"
                          style={{ backgroundColor: c.hex }}
                        />
                        <span>{c.label}</span>
                      </button>
                    );
                  })}
                </div>
                <button
                  type="button"
                  data-testid="pdf-group-create-btn"
                  disabled={!newGroupNameInput.trim()}
                  onClick={() => {
                    const clean = newGroupNameInput.trim();
                    if (!clean) return;
                    onCreateTabGroup(clean, newGroupColorHex);
                    setNewGroupNameInput('');
                  }}
                  className="w-full min-h-[42px] px-4 py-2 text-xs font-extrabold flex items-center justify-center gap-1.5 disabled:opacity-45"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Plus className="w-4 h-4" />
                  <span>Create Tab Group</span>
                </button>
              </div>

              {tabGroups.length === 0 ? (
                <div
                  className="p-6 text-center border border-dashed space-y-1.5"
                  style={{
                    backgroundColor: colors.surfaceVariant,
                    borderColor: colors.border,
                    borderRadius: `${tokens.cardRadiusPx}px`,
                  }}
                >
                  <Folder className="w-7 h-7 mx-auto" style={{ color: colors.muted }} />
                  <div className="text-xs font-extrabold" style={{ color: colors.inkBold }}>
                    No tab groups created yet
                  </div>
                  <p className="text-[11px]" style={{ color: colors.inkMuted }}>
                    Group open tabs by exam subject. Deleting a group ungroups tabs safely and keeps every PDF.
                  </p>
                </div>
              ) : (
                <div className="space-y-2">
                  {tabGroups.map((grp) => {
                    const memberCount = openSessions.filter((s) => s.groupId === grp.id).length;
                    const isRenaming = renamingGroupId === grp.id;
                    return (
                      <div
                        key={grp.id}
                        data-testid={`pdf-group-card-${grp.id}`}
                        className="p-3 border space-y-2"
                        style={{
                          backgroundColor: colors.surface,
                          borderColor: colors.border,
                          borderRadius: `${tokens.cardRadiusPx}px`,
                        }}
                      >
                        <div className="flex items-center gap-2.5">
                          <span
                            className="w-3 h-3 rounded-full shrink-0"
                            style={{ backgroundColor: grp.colorHex || colors.teal }}
                          />
                          <div className="flex-1 min-w-0">
                            <div className="text-xs sm:text-sm font-black truncate" style={{ color: colors.inkBold }}>
                              {grp.name}
                            </div>
                            <div className="text-[11px]" style={{ color: colors.inkMuted }}>
                              {memberCount} assigned {memberCount === 1 ? 'tab' : 'tabs'} •{' '}
                              {grp.isCollapsed ? 'Collapsed' : 'Expanded'}
                            </div>
                          </div>
                          <button
                            type="button"
                            data-testid={`pdf-group-collapse-btn-${grp.id}`}
                            onClick={() => onToggleTabGroupCollapsed(grp.id)}
                            aria-label={
                              grp.isCollapsed
                                ? `Expand group ${grp.name}`
                                : `Collapse group ${grp.name}`
                            }
                            className="min-w-[38px] min-h-[38px] flex items-center justify-center rounded border"
                            style={{ borderColor: colors.border }}
                          >
                            {grp.isCollapsed ? (
                              <ChevronDown className="w-4 h-4" style={{ color: colors.inkBold }} />
                            ) : (
                              <ChevronUp className="w-4 h-4" style={{ color: colors.inkBold }} />
                            )}
                          </button>
                          <button
                            type="button"
                            data-testid={`pdf-group-rename-btn-${grp.id}`}
                            onClick={() => {
                              if (isRenaming) {
                                setRenamingGroupId(null);
                              } else {
                                setRenamingGroupId(grp.id);
                                setRenameGroupDraft(grp.name);
                              }
                            }}
                            aria-label={`Rename group ${grp.name}`}
                            className="min-w-[38px] min-h-[38px] flex items-center justify-center rounded border"
                            style={{ borderColor: colors.border }}
                          >
                            <Edit3 className="w-3.5 h-3.5" style={{ color: colors.inkBold }} />
                          </button>
                          <button
                            type="button"
                            data-testid={`pdf-group-delete-btn-${grp.id}`}
                            onClick={() => onDeleteTabGroup(grp.id)}
                            aria-label={`Delete group ${grp.name}`}
                            className="min-w-[38px] min-h-[38px] flex items-center justify-center rounded border"
                            style={{ borderColor: colors.red }}
                          >
                            <Trash2 className="w-3.5 h-3.5" style={{ color: colors.red }} />
                          </button>
                        </div>

                        {isRenaming && (
                          <div className="flex items-center gap-2 pt-1">
                            <input
                              type="text"
                              autoFocus
                              value={renameGroupDraft}
                              onChange={(e) => setRenameGroupDraft(e.target.value)}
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
                                const clean = renameGroupDraft.trim();
                                if (clean) {
                                  onRenameTabGroup(grp.id, clean);
                                }
                                setRenamingGroupId(null);
                              }}
                              className="min-h-[36px] px-3 text-xs font-extrabold"
                              style={{
                                backgroundColor: colors.teal,
                                color: colors.onAccentText,
                                borderRadius: `${tokens.controlRadiusPx}px`,
                              }}
                            >
                              Save
                            </button>
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
};

export const PdfStudioMissingPresetRelinkModal: React.FC<{
  recovery: MissingWebPresetRecovery | null;
  libraryDocuments: StudyDocumentRecord[];
  onRelinkWithExistingDocument: (missingDocId: string, replacementDoc: StudyDocumentRecord) => void;
  onImportReplacementDocument: (missingDocId: string) => void;
  onDismiss: () => void;
}> = ({
  recovery,
  libraryDocuments,
  onRelinkWithExistingDocument,
  onImportReplacementDocument,
  onDismiss,
}) => {
  const { colors, tokens } = useTheme();
  const [selectedCandidateByMissingId, setSelectedCandidateByMissingId] = useState<
    Record<string, string>
  >({});

  if (!recovery || recovery.missingTemplates.length === 0) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.6)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid="pdf-missing-preset-relink-modal"
        className="w-full max-w-md p-4 border space-y-3 shadow-2xl max-h-[85dvh] overflow-y-auto"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <AlertTriangle className="w-4 h-4" style={{ color: colors.amber }} />
            <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
              Relink Missing PDFs
            </h3>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Close missing preset recovery"
            className="min-w-[34px] min-h-[34px] flex items-center justify-center"
          >
            <X className="w-4 h-4" style={{ color: colors.muted }} />
          </button>
        </div>

        <p className="text-xs" style={{ color: colors.inkMuted }}>
          Preset &ldquo;{recovery.presetName}&rdquo; references {recovery.missingTemplates.length}{' '}
          file(s) no longer in your library. Relink to an existing PDF or import a replacement.
        </p>

        <div className="space-y-2.5">
          {recovery.missingTemplates.map((tpl) => {
            const label = resolveTabDisplayTitle(tpl);
            const selectedDocId =
              selectedCandidateByMissingId[tpl.documentId] ?? libraryDocuments[0]?.id ?? '';
            return (
              <div
                key={tpl.sessionId}
                data-testid={`pdf-relink-entry-${tpl.documentId}`}
                className="p-3 border space-y-2"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <div>
                  <div className="text-xs font-black truncate" style={{ color: colors.inkBold }}>
                    {label}
                  </div>
                  <div className="text-[11px]" style={{ color: colors.inkMuted }}>
                    Saved at Page {tpl.currentPage + 1}
                  </div>
                </div>

                {libraryDocuments.length > 0 && (
                  <div className="flex items-center gap-1.5">
                    <select
                      aria-label={`Choose replacement PDF for ${label}`}
                      value={selectedDocId}
                      onChange={(e) =>
                        setSelectedCandidateByMissingId((prev) => ({
                          ...prev,
                          [tpl.documentId]: e.target.value,
                        }))
                      }
                      className="flex-1 min-h-[38px] px-2 text-xs border"
                      style={{
                        backgroundColor: colors.surface,
                        borderColor: colors.border,
                        color: colors.inkBold,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      {libraryDocuments.map((doc) => (
                        <option key={doc.id} value={doc.id}>
                          {doc.title} ({doc.pageCount}p)
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      data-testid={`pdf-relink-pick-btn-${tpl.documentId}`}
                      onClick={() => {
                        const target = libraryDocuments.find((d) => d.id === selectedDocId);
                        if (target) {
                          onRelinkWithExistingDocument(tpl.documentId, target);
                        }
                      }}
                      className="min-h-[38px] px-2.5 py-1 text-xs font-bold border flex items-center gap-1 shrink-0"
                      style={{
                        backgroundColor: colors.surface,
                        borderColor: colors.teal,
                        color: colors.tealDark,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                      }}
                    >
                      <Link2 className="w-3.5 h-3.5" />
                      <span>Relink</span>
                    </button>
                  </div>
                )}

                <button
                  type="button"
                  data-testid={`pdf-relink-import-btn-${tpl.documentId}`}
                  onClick={() => onImportReplacementDocument(tpl.documentId)}
                  className="w-full min-h-[38px] px-3 py-1.5 text-xs font-extrabold flex items-center justify-center gap-1.5"
                  style={{
                    backgroundColor: colors.teal,
                    color: colors.onAccentText,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <Upload className="w-3.5 h-3.5" />
                  <span>Import Replacement File</span>
                </button>
              </div>
            );
          })}
        </div>

        <div className="flex justify-end pt-1">
          <button
            type="button"
            data-testid="pdf-relink-dismiss-btn"
            onClick={onDismiss}
            className="min-h-[38px] px-3 text-xs font-bold border"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Skip Remaining
          </button>
        </div>
      </div>
    </div>
  );
};

export const PdfStudioSplitNarrowWarningModal: React.FC<{
  isOpen: boolean;
  logicalWidthPx: number;
  onUseTopBottom: () => void;
  onProceedSideBySideAnyway: () => void;
  onDismiss: () => void;
}> = ({ isOpen, logicalWidthPx, onUseTopBottom, onProceedSideBySideAnyway, onDismiss }) => {
  const { colors, tokens } = useTheme();
  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.58)' }}
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-modal="true"
        data-testid="pdf-split-narrow-warning-modal"
        className="w-full max-w-sm p-4 border space-y-3 shadow-2xl"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.border,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="text-sm font-black" style={{ color: colors.inkBold }}>
          Narrow Screen for Side-by-Side Split
        </h3>
        <p className="text-xs" style={{ color: colors.inkMuted }}>
          Available width is {Math.round(logicalWidthPx)}px (&lt; 620px). Top / Bottom stacked
          split keeps both documents readable without cramping text.
        </p>
        <div className="space-y-2">
          <button
            type="button"
            data-testid="pdf-split-use-stacked-btn"
            onClick={onUseTopBottom}
            className="w-full min-h-[42px] px-4 py-2 text-xs font-extrabold"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Use Top / Bottom (Recommended)
          </button>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={onDismiss}
              className="flex-1 min-h-[40px] px-3 py-1.5 text-xs font-bold border"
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
              data-testid="pdf-split-side-anyway-btn"
              onClick={onProceedSideBySideAnyway}
              className="flex-1 min-h-[40px] px-3 py-1.5 text-xs font-bold border"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Side-by-Side Anyway
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
