import React, { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Check, Folder } from 'lucide-react';
import { FolderItem } from '../../types/exam';
import { useTheme } from '../../theme/ThemeProvider';
import { IosHairlineDivider, IosInsetGroupCard, IosSheetHeader, IosSheetModal } from '../IosPrimitives';

/**
 * Chunk 4B-2e Part 6 (Web): native iOS sheets/alerts for the Folder Manager tab.
 * Replaces the inline "New Subfolder" bar, the native `<select>` move control and both
 * `window.confirm` prompts. Mirrors Android `FolderManagerCrudDialogs.kt` /
 * `FolderManagerTreeDialogs.kt` (Create Folder sheet, Move to Folder sheet, red-destructive alert).
 */

export const FOLDER_SHEET_COLORS = ['#177E89', '#17324D', '#247A55', '#D97706', '#4F46E5', '#DC2626'];

/* ------------------------------------------------------------------ */
/* Create Folder sheet                                                 */
/* ------------------------------------------------------------------ */

interface CreateFolderSheetProps {
  isOpen: boolean;
  parentName: string;
  onClose: () => void;
  onCreate: (name: string, color: string) => void;
}

export const CreateFolderSheet: React.FC<CreateFolderSheetProps> = ({
  isOpen,
  parentName,
  onClose,
  onCreate,
}) => {
  const { colors } = useTheme();
  const [name, setName] = useState('');
  const [color, setColor] = useState(FOLDER_SHEET_COLORS[0]);

  useEffect(() => {
    if (isOpen) {
      setName('');
      setColor(FOLDER_SHEET_COLORS[0]);
    }
  }, [isOpen]);

  const trimmed = name.trim();
  const canCreate = trimmed.length > 0;

  const submit = () => {
    if (!canCreate) return;
    onCreate(trimmed, color);
    onClose();
  };

  return (
    <IosSheetModal
      isOpen={isOpen}
      onClose={onClose}
      title="New folder"
      testId="folder-create-sheet"
    >
      <IosSheetHeader
        title="New Folder"
        onClose={onClose}
        doneLabel="Create"
        onDone={submit}
        showClosePill={false}
      />
      <form
        className="flex-1 overflow-y-auto px-4 py-3.5 space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          submit();
        }}
      >
        <IosInsetGroupCard>
          <div className="min-h-[48px] px-3.5 py-1 flex items-center gap-3">
            <span
              className="w-[30px] h-[30px] rounded-[8px] flex items-center justify-center flex-shrink-0 text-white"
              style={{ backgroundColor: color }}
            >
              <Folder className="w-4 h-4" />
            </span>
            <input
              type="text"
              autoFocus
              value={name}
              maxLength={80}
              enterKeyHint="done"
              onChange={(e) => setName(e.target.value)}
              placeholder="Folder name"
              aria-label="Folder name"
              data-testid="folder-create-name-input"
              className="flex-1 min-w-0 min-h-[44px] bg-transparent text-[16px] focus:outline-none"
              style={{ color: colors.inkBold }}
            />
          </div>
          <IosHairlineDivider insetLeft />
          <div className="min-h-[44px] px-3.5 py-2 flex items-center justify-between gap-3 text-[14px]">
            <span style={{ color: colors.inkMuted }}>Inside</span>
            <span
              className="font-medium truncate"
              style={{ color: colors.inkBold }}
              data-testid="folder-create-parent-label"
            >
              {parentName}
            </span>
          </div>
        </IosInsetGroupCard>

        <div className="space-y-1.5">
          <div
            className="px-2 text-[11px] font-semibold uppercase tracking-wider"
            style={{ color: colors.inkMuted }}
          >
            Color
          </div>
          <IosInsetGroupCard>
            <div className="px-3.5 py-3 flex flex-wrap items-center gap-3" role="radiogroup" aria-label="Folder color">
              {FOLDER_SHEET_COLORS.map((hex) => {
                const selected = color === hex;
                return (
                  <button
                    key={hex}
                    type="button"
                    role="radio"
                    aria-checked={selected}
                    aria-label={`Color ${hex}`}
                    data-testid={`folder-create-color-${hex.slice(1)}`}
                    onClick={() => setColor(hex)}
                    className="w-11 h-11 rounded-full flex items-center justify-center text-white transition"
                    style={{
                      backgroundColor: hex,
                      boxShadow: selected ? `0 0 0 2px ${colors.surface}, 0 0 0 4px ${hex}` : 'none',
                    }}
                  >
                    {selected && <Check className="w-5 h-5" strokeWidth={3} />}
                  </button>
                );
              })}
            </div>
          </IosInsetGroupCard>
        </div>

        <button
          type="submit"
          disabled={!canCreate}
          data-testid="folder-create-submit"
          className="w-full min-h-[48px] rounded-[14px] text-[16px] font-semibold transition disabled:opacity-40"
          style={{ backgroundColor: colors.teal, color: colors.onAccentText }}
        >
          Create Folder
        </button>
      </form>
    </IosSheetModal>
  );
};

/* ------------------------------------------------------------------ */
/* Move to Folder sheet                                                */
/* ------------------------------------------------------------------ */

interface MoveToFolderSheetProps {
  isOpen: boolean;
  folders: FolderItem[];
  itemCount: number;
  onClose: () => void;
  onMove: (folderId: string) => void;
}

export const MoveToFolderSheet: React.FC<MoveToFolderSheetProps> = ({
  isOpen,
  folders,
  itemCount,
  onClose,
  onMove,
}) => {
  const { colors } = useTheme();

  const rows = useMemo(() => {
    const byId = new Map(folders.map((f) => [f.id, f]));
    const depthOf = (f: FolderItem): number => {
      let d = 0;
      let cur: FolderItem | undefined = f;
      const seen = new Set<string>();
      while (cur && cur.parentId && cur.parentId !== 'default' && !seen.has(cur.id)) {
        seen.add(cur.id);
        cur = byId.get(cur.parentId);
        if (cur) d += 1;
      }
      return d;
    };
    const children = new Map<string, FolderItem[]>();
    for (const f of folders) {
      if (f.id === 'default') continue;
      const key = f.parentId && byId.has(f.parentId) ? f.parentId : 'default';
      children.set(key, [...(children.get(key) ?? []), f]);
    }
    const ordered: { folder: FolderItem; depth: number }[] = [];
    const walk = (parentId: string, visited: Set<string>) => {
      for (const f of children.get(parentId) ?? []) {
        if (visited.has(f.id)) continue;
        visited.add(f.id);
        ordered.push({ folder: f, depth: depthOf(f) });
        walk(f.id, visited);
      }
    };
    const root = byId.get('default');
    if (root) ordered.push({ folder: root, depth: 0 });
    walk('default', new Set(['default']));
    return ordered;
  }, [folders]);

  return (
    <IosSheetModal
      isOpen={isOpen}
      onClose={onClose}
      title="Move to folder"
      testId="folder-move-sheet"
    >
      <IosSheetHeader
        title="Move to Folder"
        onClose={onClose}
        doneLabel="Cancel"
        onDone={onClose}
        showClosePill={false}
      />
      <div className="flex-1 overflow-y-auto px-4 py-3.5 space-y-3">
        <p className="text-[13px] leading-[18px] px-1" style={{ color: colors.inkMuted }}>
          Choose a destination for {itemCount} selected {itemCount === 1 ? 'paper' : 'papers'}.
        </p>
        <IosInsetGroupCard>
          {rows.map(({ folder, depth }, idx) => (
            <React.Fragment key={folder.id}>
              {idx > 0 && <IosHairlineDivider insetLeft />}
              <button
                type="button"
                data-testid={`folder-move-row-${folder.id}`}
                onClick={() => {
                  onMove(folder.id);
                  onClose();
                }}
                className="w-full min-h-[48px] px-3.5 py-2 flex items-center gap-3 text-left transition hover:opacity-80"
                style={{ paddingLeft: `${14 + depth * 18}px` }}
              >
                <span
                  className="w-[30px] h-[30px] rounded-[8px] flex items-center justify-center flex-shrink-0 text-white"
                  style={{ backgroundColor: folder.color }}
                >
                  <Folder className="w-4 h-4" />
                </span>
                <span className="text-[15px] font-medium truncate" style={{ color: colors.inkBold }}>
                  {folder.name}
                </span>
              </button>
            </React.Fragment>
          ))}
        </IosInsetGroupCard>
      </div>
    </IosSheetModal>
  );
};

/* ------------------------------------------------------------------ */
/* iOS alert (destructive confirm)                                     */
/* ------------------------------------------------------------------ */

interface IosConfirmAlertProps {
  isOpen: boolean;
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
  destructive?: boolean;
  testId: string;
  onCancel: () => void;
  onConfirm: () => void;
}

export const IosConfirmAlert: React.FC<IosConfirmAlertProps> = ({
  isOpen,
  title,
  message,
  confirmLabel,
  cancelLabel = 'Cancel',
  destructive = true,
  testId,
  onCancel,
  onConfirm,
}) => {
  const { colors } = useTheme();
  const cancelRef = useRef<HTMLButtonElement | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    cancelRef.current?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        onCancel();
      }
    };
    window.addEventListener('keydown', onKey, true);
    return () => window.removeEventListener('keydown', onKey, true);
  }, [isOpen, onCancel]);

  if (!isOpen || typeof document === 'undefined') return null;

  return createPortal(
    <div
      className="fixed inset-0 z-[90] flex items-center justify-center p-6"
      style={{ backgroundColor: 'rgba(0, 0, 0, 0.4)' }}
      onClick={onCancel}
      data-testid={`${testId}-scrim`}
    >
      <div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby={`${testId}-title`}
        aria-describedby={`${testId}-message`}
        data-testid={testId}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[280px] overflow-hidden rounded-[14px] text-center shadow-2xl"
        style={{ backgroundColor: colors.surface }}
      >
        <div className="px-4 pt-5 pb-4 space-y-1">
          <h2 id={`${testId}-title`} className="text-[17px] font-semibold" style={{ color: colors.inkBold }}>
            {title}
          </h2>
          <p id={`${testId}-message`} className="text-[13px] leading-[18px]" style={{ color: colors.inkMuted }}>
            {message}
          </p>
        </div>
        <div className="flex border-t" style={{ borderColor: colors.border, borderTopWidth: '0.5px' }}>
          <button
            ref={cancelRef}
            type="button"
            data-testid={`${testId}-cancel`}
            onClick={onCancel}
            className="flex-1 min-h-[48px] text-[17px] transition hover:opacity-70"
            style={{ color: colors.tealDark }}
          >
            {cancelLabel}
          </button>
          <div className="w-px" style={{ backgroundColor: colors.border }} />
          <button
            type="button"
            data-testid={`${testId}-confirm`}
            onClick={onConfirm}
            className="flex-1 min-h-[48px] text-[17px] font-semibold transition hover:opacity-70"
            style={{ color: destructive ? colors.red : colors.tealDark }}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>,
    document.body
  );
};
