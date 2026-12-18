import React, { useEffect } from 'react';
import { ChevronRight, X } from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';

const IOS_SWITCH_GREEN = '#34C759';

interface IosSheetModalProps {
  isOpen: boolean;
  onClose: () => void;
  title?: string;
  maxWidthClass?: string;
  testId?: string;
  children: React.ReactNode;
}

export const IosSheetModal: React.FC<IosSheetModalProps> = ({
  isOpen,
  onClose,
  title,
  maxWidthClass = 'max-w-[560px]',
  testId,
  children,
}) => {
  const { colors, tokens } = useTheme();

  useEffect(() => {
    if (!isOpen) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-[70] flex items-end sm:items-center justify-center sm:p-4"
      style={{ backgroundColor: 'rgba(15, 23, 42, 0.48)' }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={title || 'Modal sheet'}
        data-testid={testId}
        className={`w-full ${maxWidthClass} max-h-[88dvh] flex flex-col overflow-hidden rounded-t-[28px] sm:rounded-[26px] shadow-2xl es-modal-fade-in`}
        style={{
          backgroundColor: colors.bg,
          color: colors.inkBold,
          border: `0.5px solid ${colors.border}`,
          paddingBottom: 'env(safe-area-inset-bottom, 0px)',
          transitionDuration: `${tokens.motionMs(180)}ms`,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {children}
      </div>
    </div>
  );
};

interface IosSheetHeaderProps {
  title: string;
  onClose: () => void;
  doneLabel?: string;
  onDone?: () => void;
  showClosePill?: boolean;
  leadingAction?: React.ReactNode;
}

export const IosSheetHeader: React.FC<IosSheetHeaderProps> = ({
  title,
  onClose,
  doneLabel,
  onDone,
  showClosePill = !onDone,
  leadingAction,
}) => {
  const { colors } = useTheme();
  return (
    <div className="w-full flex flex-col items-center flex-shrink-0 border-b" style={{ borderColor: colors.border }}>
      <div
        className="mt-2 mb-0.5 w-9 h-1 rounded-full"
        style={{ backgroundColor: colors.muted, opacity: 0.38 }}
      />
      <div className="relative w-full min-h-[48px] flex items-center justify-center px-3 py-1">
        {leadingAction && <div className="absolute left-2 flex items-center">{leadingAction}</div>}
        <h3
          className="text-[16px] font-semibold tracking-tight truncate px-16 text-center"
          style={{ color: colors.inkBold }}
        >
          {title}
        </h3>
        <div className="absolute right-2 flex items-center gap-1">
          {doneLabel && onDone && (
            <button
              type="button"
              onClick={onDone}
              className="min-h-[44px] px-3 rounded-[10px] text-[15px] font-semibold transition hover:opacity-80"
              style={{ color: colors.tealDark }}
            >
              {doneLabel}
            </button>
          )}
          {showClosePill && (
            <button
              type="button"
              onClick={onClose}
              aria-label="Close"
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-full"
            >
              <span
                className="w-8 h-8 rounded-full flex items-center justify-center border"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  color: colors.inkBold,
                }}
              >
                <X className="w-4 h-4" />
              </span>
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export const IosInsetGroupCard: React.FC<{
  children: React.ReactNode;
  className?: string;
}> = ({ children, className = '' }) => {
  const { colors } = useTheme();
  return (
    <div
      className={`w-full rounded-[16px] overflow-hidden border ${className}`}
      style={{
        backgroundColor: colors.surfaceElevated || colors.surface,
        borderColor: colors.border,
      }}
    >
      {children}
    </div>
  );
};

export const IosHairlineDivider: React.FC<{ insetLeft?: boolean }> = ({ insetLeft = false }) => {
  const { colors } = useTheme();
  return (
    <div
      className={insetLeft ? 'ml-[54px] h-[1px]' : 'w-full h-[1px]'}
      style={{ backgroundColor: colors.border, opacity: 0.6 }}
    />
  );
};

interface IosGreenSwitchProps {
  checked: boolean;
  onChange: (next: boolean) => void;
  ariaLabel: string;
}

export const IosGreenSwitch: React.FC<IosGreenSwitchProps> = ({
  checked,
  onChange,
  ariaLabel,
}) => {
  const { colors } = useTheme();
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={ariaLabel}
      onClick={() => onChange(!checked)}
      className="min-w-[44px] min-h-[44px] flex items-center justify-end flex-shrink-0"
    >
      <span
        className="w-[46px] h-[28px] rounded-full p-[2px] flex items-center transition-colors border"
        style={{
          backgroundColor: checked ? IOS_SWITCH_GREEN : colors.surfaceVariant,
          borderColor: checked ? IOS_SWITCH_GREEN : colors.border,
        }}
      >
        <span
          className={`w-[22px] h-[22px] rounded-full bg-white shadow transition-transform ${
            checked ? 'translate-x-[18px]' : 'translate-x-0'
          }`}
        />
      </span>
    </button>
  );
};

export function IosSegmentedControl<T extends string>({
  options,
  value,
  onChange,
  ariaLabel,
}: {
  options: ReadonlyArray<{ id: T; label: string }>;
  value: T;
  onChange: (next: T) => void;
  ariaLabel: string;
}) {
  const { colors } = useTheme();
  return (
    <div
      role="tablist"
      aria-label={ariaLabel}
      className="inline-flex items-center p-[3px] rounded-[11px] border"
      style={{
        backgroundColor: colors.surfaceVariant,
        borderColor: colors.border,
      }}
    >
      {options.map((opt) => {
        const active = opt.id === value;
        return (
          <button
            key={opt.id}
            type="button"
            role="tab"
            aria-selected={active}
            onClick={() => onChange(opt.id)}
            className="min-h-[38px] px-3 py-1 rounded-[8px] text-xs font-semibold transition whitespace-nowrap"
            style={
              active
                ? {
                    backgroundColor: colors.surfaceElevated || colors.surface,
                    color: colors.inkBold,
                    boxShadow: '0 1px 2px rgba(15, 23, 42, 0.12)',
                  }
                : {
                    backgroundColor: 'transparent',
                    color: colors.inkMuted,
                  }
            }
          >
            {opt.label}
          </button>
        );
      })}
    </div>
  );
};

export const IosDisclosureRow: React.FC<{
  icon: React.ReactNode;
  label: string;
  badge?: string;
  active?: boolean;
  onClick: () => void;
}> = ({ icon, label, badge, active = false, onClick }) => {
  const { colors } = useTheme();
  return (
    <button
      type="button"
      onClick={onClick}
      className="w-full min-h-[48px] flex items-center justify-between gap-3 px-3.5 py-2 text-left transition"
      style={{
        backgroundColor: active ? colors.tealLight : 'transparent',
        color: colors.inkBold,
      }}
    >
      <div className="flex items-center gap-3 min-w-0">
        <span
          className="w-[30px] h-[30px] rounded-[8px] flex items-center justify-center flex-shrink-0"
          style={{
            backgroundColor: active ? colors.teal : colors.surfaceVariant,
            color: active ? colors.onAccentText : colors.tealDark,
          }}
        >
          {icon}
        </span>
        <span className="text-[13px] font-semibold truncate">{label}</span>
      </div>
      <div className="flex items-center gap-1.5 flex-shrink-0">
        {badge && (
          <span
            className="px-2 py-0.5 rounded-full text-[11px] font-bold"
            style={{ backgroundColor: colors.tealLight, color: colors.tealDark }}
          >
            {badge}
          </span>
        )}
        <ChevronRight className="w-4 h-4 opacity-55" style={{ color: colors.muted }} />
      </div>
    </button>
  );
};
