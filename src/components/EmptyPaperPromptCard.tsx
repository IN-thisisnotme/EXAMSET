import React from 'react';
import { Archive, FilePlus2, FolderUp, Sparkles } from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';

interface EmptyPaperPromptCardProps {
  title?: string;
  description?: string;
  onCreateSet?: () => void;
  onBatchImport?: () => void;
  onOpenVault?: () => void;
  onOpenLibrary?: () => void;
}

export const EmptyPaperPromptCard: React.FC<EmptyPaperPromptCardProps> = ({
  title = 'No Question Set Selected',
  description = 'Your ExamSet workspace starts clean just like the Android app. Create your first MCQ/MSQ paper, batch-import .json/.txt files, or restore an existing .examset.zip / .examset.json backup.',
  onCreateSet,
  onBatchImport,
  onOpenVault,
  onOpenLibrary,
}) => {
  const { colors, tokens, scalePx } = useTheme();

  return (
    <div
      className="border-2 border-dashed text-center space-y-5 max-w-2xl mx-auto my-6"
      style={{
        backgroundColor: tokens.cardStyle === 'TONAL' ? colors.surfaceVariant : colors.surface,
        borderColor: colors.border,
        borderRadius: `${tokens.cardRadiusPx}px`,
        padding: `${tokens.cardPaddingYPx + 12}px ${tokens.cardPaddingXPx + 8}px`,
        boxShadow: tokens.cardElevationLevel > 0 ? colors.cardShadow : 'none',
      }}
    >
      <div
        className="w-14 h-14 mx-auto flex items-center justify-center shadow-sm"
        style={{
          backgroundColor: colors.tealLight,
          color: colors.teal,
          borderRadius: `${tokens.cardRadiusPx}px`,
        }}
      >
        <Sparkles className="w-7 h-7" />
      </div>

      <div className="space-y-2">
        <h2
          className="font-black tracking-tight"
          style={{ fontSize: scalePx(20), color: colors.inkBold }}
        >
          {title}
        </h2>
        <p className="text-xs sm:text-sm leading-relaxed max-w-xl mx-auto" style={{ color: colors.muted }}>
          {description}
        </p>
      </div>

      <div className="flex flex-wrap items-center justify-center gap-2.5 pt-1">
        {onCreateSet && (
          <button
            type="button"
            onClick={onCreateSet}
            className="min-h-[44px] flex items-center gap-2 px-4 py-2 text-xs font-black shadow-sm"
            style={{
              backgroundColor: colors.teal,
              color: colors.onAccentText,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FilePlus2 className="w-4 h-4" />
            Create Question Set
          </button>
        )}
        {onBatchImport && (
          <button
            type="button"
            onClick={onBatchImport}
            className="min-h-[44px] flex items-center gap-2 px-4 py-2 border text-xs font-bold"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <FolderUp className="w-4 h-4" style={{ color: colors.teal }} />
            Batch Import Files
          </button>
        )}
        {onOpenVault && (
          <button
            type="button"
            onClick={onOpenVault}
            className="min-h-[44px] flex items-center gap-2 px-4 py-2 border text-xs font-bold"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Archive className="w-4 h-4" style={{ color: colors.teal }} />
            Restore Backup Vault
          </button>
        )}
        {onOpenLibrary && (
          <button
            type="button"
            onClick={onOpenLibrary}
            className="min-h-[44px] flex items-center gap-2 px-4 py-2 border text-xs font-bold"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.inkBold,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            Open Library &amp; Folders
          </button>
        )}
      </div>
    </div>
  );
};
