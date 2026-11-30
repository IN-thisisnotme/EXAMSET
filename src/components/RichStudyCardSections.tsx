import React from 'react';
import { AlertTriangle, Lightbulb, Sparkles } from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import type { StudyNoteBlock, StudyNoteCardSection } from '../types/phase4';
import { extractColonHeadingOrLead } from '../utils/studyNoteParser';
import { LatexText } from './LatexText';
import { MarkdownTableCard } from './MarkdownTableCard';

type CalloutTone = 'AMBER' | 'RED' | 'TEAL';

function classifyCalloutTone(label: string): CalloutTone {
  const lower = (label || '').toLowerCase();
  if (
    lower.includes('trap') ||
    lower.includes('pitfall') ||
    lower.includes('mistake') ||
    lower.includes('warning')
  ) {
    return 'RED';
  }
  if (
    lower.includes('tip') ||
    lower.includes('trick') ||
    lower.includes('mnemonic') ||
    lower.includes('memory hook') ||
    lower.includes('hint') ||
    lower.includes('recap')
  ) {
    return 'AMBER';
  }
  return 'TEAL';
}

export const SemanticCalloutBox: React.FC<{
  label: string;
  body: string;
  className?: string;
}> = ({ label, body, className = '' }) => {
  const { colors, scalePx } = useTheme();
  const tone = classifyCalloutTone(label);

  const tonePalette =
    tone === 'RED'
      ? {
          bg: colors.redLight,
          accent: colors.red,
          labelColor: colors.badgeDangerText,
          Icon: AlertTriangle,
        }
      : tone === 'AMBER'
      ? {
          bg: colors.amberLight,
          accent: colors.amber,
          labelColor: colors.badgeWarningText,
          Icon: Lightbulb,
        }
      : {
          bg: colors.blueLight,
          accent: colors.teal,
          labelColor: colors.tealDark,
          Icon: Sparkles,
        };

  const { Icon } = tonePalette;
  const cleanLabel = (label || 'Key Insight').trim().replace(/:+$/, '');

  return (
    <div
      className={`rounded-xl border border-l-4 px-3 py-2.5 space-y-1 ${className}`}
      style={{
        backgroundColor: tonePalette.bg,
        borderColor: colors.border,
        borderLeftColor: tonePalette.accent,
      }}
    >
      <div className="flex items-center gap-1.5">
        <Icon className="w-3.5 h-3.5 flex-shrink-0" style={{ color: tonePalette.accent }} />
        <span
          className="font-extrabold uppercase tracking-wider"
          style={{
            fontFamily: "'Plus Jakarta Sans', 'Inter', sans-serif",
            fontSize: scalePx(10.5),
            color: tonePalette.labelColor,
          }}
        >
          {cleanLabel}
        </span>
      </div>
      <div
        className="leading-relaxed font-medium"
        style={{
          fontSize: scalePx(13),
          color: colors.inkBold,
        }}
      >
        <LatexText text={body} />
      </div>
    </div>
  );
};

export const SubheadingBanner: React.FC<{
  label: string;
  className?: string;
}> = ({ label, className = '' }) => {
  const { colors, scalePx } = useTheme();
  const cleanLabel = label.trim().replace(/:+$/, '');
  return (
    <div
      className={`rounded-lg border-l-[3.5px] px-2.5 py-1.5 mt-1.5 ${className}`}
      style={{
        backgroundColor: colors.tealLight,
        borderLeftColor: colors.teal,
      }}
    >
      <span
        className="font-bold underline decoration-2 underline-offset-2"
        style={{
          fontFamily: "'Plus Jakarta Sans', 'Inter', sans-serif",
          fontSize: scalePx(13.5),
          color: colors.tealDark,
        }}
      >
        {cleanLabel}:
      </span>
    </div>
  );
};

export const HierarchyParagraph: React.FC<{
  text: string;
  className?: string;
}> = ({ text, className = '' }) => {
  const { colors, scalePx } = useTheme();
  const trimmed = (text || '').trim();
  const isDisplayMath =
    (trimmed.startsWith('$$') && trimmed.endsWith('$$')) ||
    (trimmed.startsWith('\\[') && trimmed.endsWith('\\]'));

  if (isDisplayMath) {
    return (
      <div
        className={`px-3 py-2 rounded-lg border font-mono text-xs overflow-x-auto ${className}`}
        style={{
          backgroundColor: colors.blueLight,
          borderColor: colors.border,
          color: colors.tealDark,
        }}
      >
        <LatexText text={trimmed} />
      </div>
    );
  }

  const colonSplit = extractColonHeadingOrLead(trimmed, true);
  if (colonSplit && colonSplit.isStandaloneHeading) {
    return <SubheadingBanner label={colonSplit.label} className={className} />;
  }

  if (colonSplit && !colonSplit.label.includes('$')) {
    return (
      <div
        className={`leading-relaxed ${className}`}
        style={{ fontSize: scalePx(13.5), color: colors.ink }}
      >
        <span
          className="font-bold underline decoration-1 underline-offset-2 mr-1.5"
          style={{
            fontFamily: "'Plus Jakarta Sans', 'Inter', sans-serif",
            color: colors.tealDark,
          }}
        >
          {colonSplit.label.trim().replace(/:+$/, '')}:
        </span>
        <LatexText text={colonSplit.body} />
      </div>
    );
  }

  return (
    <div
      className={`leading-relaxed ${className}`}
      style={{ fontSize: scalePx(13.5), color: colors.ink }}
    >
      <LatexText text={text} />
    </div>
  );
};

export const HierarchyBulletRow: React.FC<{
  level: number;
  text: string;
}> = ({ level, text }) => {
  const { colors, scalePx } = useTheme();
  const clampedLevel = Math.max(1, Math.min(3, level));
  const indentPx = (clampedLevel - 1) * 14;
  const split = extractColonHeadingOrLead(text.trim(), false);
  const hasLead = Boolean(split && split.body.trim().length > 0 && !split.label.includes('$'));

  return (
    <div
      className="flex items-start gap-2 leading-relaxed"
      style={{
        paddingLeft: `${indentPx}px`,
        fontSize: scalePx(13),
        color: colors.ink,
      }}
    >
      <span className="font-bold flex-shrink-0 select-none" style={{ color: colors.teal }}>
        {clampedLevel <= 1 ? '•' : '◦'}
      </span>
      <div className="flex-1 min-w-0">
        {hasLead && split ? (
          <>
            <strong className="font-bold mr-1.5" style={{ color: colors.inkBold }}>
              {split.label.trim().replace(/:+$/, '')}:
            </strong>
            <LatexText text={split.body} />
          </>
        ) : (
          <LatexText text={text} />
        )}
      </div>
    </div>
  );
};

type MultiLinerBlock = Extract<StudyNoteBlock, { kind: 'multi_liner_card' }>;

export const RichStudyCardSections: React.FC<{
  block: MultiLinerBlock;
  hideExtras?: boolean;
}> = ({ block, hideExtras = false }) => {
  const { colors, scalePx } = useTheme();
  const sections: StudyNoteCardSection[] | undefined =
    block.richSections && block.richSections.length > 0 ? block.richSections : undefined;

  return (
    <div className="space-y-2 text-left">
      {sections ? (
        sections.map((sec, idx) => {
          if (sec.kind === 'subheading') {
            return <SubheadingBanner key={idx} label={sec.text} />;
          }
          if (sec.kind === 'paragraph') {
            return <HierarchyParagraph key={idx} text={sec.text} />;
          }
          if (sec.kind === 'table') {
            return (
              <MarkdownTableCard
                key={idx}
                table={{ headers: sec.headers, rows: sec.rows }}
              />
            );
          }
          if (hideExtras) return null;
          if (sec.kind === 'bullet') {
            return <HierarchyBulletRow key={idx} level={sec.level} text={sec.text} />;
          }
          if (sec.kind === 'callout') {
            return <SemanticCalloutBox key={idx} label={sec.label} body={sec.body} />;
          }
          if (sec.kind === 'formula') {
            return (
              <div
                key={idx}
                className="px-3 py-2 rounded-lg border font-mono overflow-x-auto"
                style={{
                  backgroundColor: colors.blueLight,
                  borderColor: colors.border,
                  color: colors.tealDark,
                  fontSize: scalePx(12.5),
                }}
              >
                <span
                  className="block text-[0.625rem] font-extrabold uppercase tracking-wider mb-0.5"
                  style={{ color: colors.tealDark }}
                >
                  Formula
                </span>
                <LatexText text={sec.text} />
              </div>
            );
          }
          return null;
        })
      ) : (
        <>
          {block.paragraphs.map((p, idx) => (
            <HierarchyParagraph key={idx} text={p} />
          ))}
          {!hideExtras && block.formula && (
            <div
              className="px-3 py-2 rounded-lg border font-mono overflow-x-auto"
              style={{
                backgroundColor: colors.blueLight,
                borderColor: colors.border,
                color: colors.tealDark,
                fontSize: scalePx(12.5),
              }}
            >
              <strong className="mr-1.5">Formula:</strong>
              <LatexText text={block.formula} />
            </div>
          )}
          {!hideExtras && block.nestedBullets.length > 0 && (
            <div className="space-y-1 pt-0.5">
              {block.nestedBullets.map((nb, idx) => (
                <HierarchyBulletRow key={idx} level={nb.level} text={nb.text} />
              ))}
            </div>
          )}
        </>
      )}

      {!hideExtras && block.keyTakeaway && (
        <SemanticCalloutBox label="Key Takeaway" body={block.keyTakeaway} />
      )}
    </div>
  );
};

export default RichStudyCardSections;
