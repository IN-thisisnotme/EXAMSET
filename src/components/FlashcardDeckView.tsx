import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  Eye,
  EyeOff,
  Flame,
  Layers,
  RotateCcw,
  Shuffle,
  Sparkles,
  Star,
} from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../theme/colors';
import {
  FlashcardSrsState,
  SrsRating,
  StudyNoteBlock,
  StudyNoteRecord,
} from '../types/phase4';
import { SpacedRepetitionEngine } from '../utils/spacedRepetitionEngine';
import { LatexText } from './LatexText';
import { RichStudyCardSections } from './RichStudyCardSections';

interface FlashcardDeckViewProps {
  note: StudyNoteRecord;
  blocks: StudyNoteBlock[];
  onUpdateSrsStates: (nextStates: Record<number, FlashcardSrsState>) => void;
  onToggleBookmark: (blockIndex: number) => void;
  activeRecall?: boolean;
  onActiveRecallChange?: (next: boolean) => void;
  selectedBlockIndex?: number | null;
  onFocusBlockIndex?: (blockIndex: number) => void;
  onToggleMastered?: (blockIndex: number) => void;
}

type StudyCardBlock = Extract<StudyNoteBlock, { kind: 'one_liner' | 'multi_liner_card' }>;

export const FlashcardDeckView: React.FC<FlashcardDeckViewProps> = ({
  note,
  blocks,
  onUpdateSrsStates,
  onToggleBookmark,
  activeRecall,
  onActiveRecallChange,
  selectedBlockIndex = null,
  onFocusBlockIndex,
  onToggleMastered,
}) => {
  const { colors, tokens, isDark } = useTheme();
  const readableAccent = isDark ? colors.inkBold : colors.tealDark;
  const readingLineHeight = tokens.distractionFreeReading ? 1.72 : 1.55;
  const [internalActiveRecall, setInternalActiveRecall] = useState<boolean>(false);
  const isActiveRecall = activeRecall ?? internalActiveRecall;
  const setActiveRecall = useCallback(
    (next: boolean) => {
      onActiveRecallChange?.(next);
      if (activeRecall === undefined) {
        setInternalActiveRecall(next);
      }
    },
    [activeRecall, onActiveRecallChange]
  );

  // Browse Deck Mode states
  const [browseIndex, setBrowseIndex] = useState<number>(0);
  const [browseMaskAnswer, setBrowseMaskAnswer] = useState<boolean>(false);
  const [browsePeeked, setBrowsePeeked] = useState<boolean>(false);

  // Active Recall (SM-2) states
  const [cramAll, setCramAll] = useState<boolean>(false);
  const [shuffleSeed, setShuffleSeed] = useState<number>(0);
  const [reverseSides, setReverseSides] = useState<boolean>(false);
  const [isFlipped, setIsFlipped] = useState<boolean>(false);
  const [queue, setQueue] = useState<StudyCardBlock[]>([]);
  const [currentIdx, setCurrentIdx] = useState<number>(0);
  const [reviewedInSession, setReviewedInSession] = useState<number>(0);
  const [confirmReset, setConfirmReset] = useState<boolean>(false);

  const studyCards = useMemo(
    () =>
      blocks.filter(
        (b): b is StudyCardBlock => b.kind === 'one_liner' || b.kind === 'multi_liner_card'
      ),
    [blocks]
  );

  const srsStringKeyMap = useMemo(() => {
    const m: Record<string, FlashcardSrsState | undefined> = {};
    for (const [k, v] of Object.entries(note.srsStates || {})) {
      m[String(k)] = v;
    }
    return m;
  }, [note.srsStates]);

  const deckStats = useMemo(
    () => SpacedRepetitionEngine.computeDeckStats(studyCards, (c) => c.blockIndex, srsStringKeyMap),
    [studyCards, srsStringKeyMap]
  );

  const bookmarkedSet = useMemo(() => new Set(note.bookmarkedIndices || []), [note.bookmarkedIndices]);
  const masteredSet = useMemo(() => new Set(note.masteredIndices || []), [note.masteredIndices]);

  // Sync Browse index with selectedBlockIndex (Horizontal Index Strip / Navigator)
  useEffect(() => {
    if (isActiveRecall || studyCards.length === 0) return;
    if (selectedBlockIndex !== null && selectedBlockIndex !== undefined) {
      const foundIdx = studyCards.findIndex((c) => c.blockIndex === selectedBlockIndex);
      if (foundIdx >= 0 && foundIdx !== browseIndex) {
        setBrowseIndex(foundIdx);
        setBrowsePeeked(false);
      }
    }
  }, [selectedBlockIndex, studyCards, isActiveRecall, browseIndex]);

  // Keep browseIndex clamped when studyCards count shrinks
  useEffect(() => {
    if (studyCards.length === 0) {
      setBrowseIndex(0);
    } else if (browseIndex >= studyCards.length) {
      setBrowseIndex(studyCards.length - 1);
    }
  }, [studyCards.length, browseIndex]);

  const goToBrowseIndex = useCallback(
    (nextIdx: number) => {
      if (studyCards.length === 0) return;
      const clamped = Math.max(0, Math.min(studyCards.length - 1, nextIdx));
      setBrowseIndex(clamped);
      setBrowsePeeked(false);
      const card = studyCards[clamped];
      if (card) onFocusBlockIndex?.(card.blockIndex);
    },
    [studyCards, onFocusBlockIndex]
  );

  // Build / rebuild study queue when Active Recall settings change
  const rebuildQueue = useCallback(
    (useCram: boolean, seed: number) => {
      const built = SpacedRepetitionEngine.buildStudyQueue(
        studyCards,
        (c) => c.blockIndex,
        srsStringKeyMap,
        { cramAll: useCram, prioritizeDue: true, shuffleSeed: seed }
      );
      setQueue(built);
      setCurrentIdx(0);
      setIsFlipped(false);
    },
    [studyCards, srsStringKeyMap]
  );

  useEffect(() => {
    if (!isActiveRecall) return;
    rebuildQueue(cramAll, shuffleSeed);
    setReviewedInSession(0);
    // Only reset session queue automatically when note id, recall activation, filter mode, or shuffle changes
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [note.id, isActiveRecall, cramAll, shuffleSeed, studyCards.length]);

  const activeCard = queue[currentIdx] || null;
  const activeSrs = activeCard ? note.srsStates?.[activeCard.blockIndex] : undefined;

  const intervalPreviews = useMemo(
    () => SpacedRepetitionEngine.previewNextIntervalLabels(activeSrs),
    [activeSrs]
  );

  const handleRate = useCallback(
    (rating: SrsRating) => {
      if (!activeCard) return;
      const nextState = SpacedRepetitionEngine.computeNextState(
        activeSrs,
        activeCard.blockIndex,
        rating
      );
      const nextMap: Record<number, FlashcardSrsState> = {
        ...(note.srsStates || {}),
        [activeCard.blockIndex]: nextState,
      };
      onUpdateSrsStates(nextMap);
      setReviewedInSession((c) => c + 1);

      let workingQueue = queue;
      if (rating === 'AGAIN') {
        workingQueue = SpacedRepetitionEngine.reinsertCardSoon(queue, currentIdx, activeCard);
        setQueue(workingQueue);
      }

      setCurrentIdx((idx) => idx + 1);
      setIsFlipped(false);
    },
    [activeCard, activeSrs, note.srsStates, onUpdateSrsStates, queue, currentIdx]
  );

  // Keyboard shortcuts for Browse Deck & Active Recall
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;

      if (!isActiveRecall) {
        if (e.key === 'ArrowLeft') {
          e.preventDefault();
          goToBrowseIndex(browseIndex - 1);
        } else if (e.key === 'ArrowRight') {
          e.preventDefault();
          goToBrowseIndex(browseIndex + 1);
        } else if ((e.code === 'Space' || e.key === 'Enter') && browseMaskAnswer) {
          e.preventDefault();
          setBrowsePeeked((p) => !p);
        }
        return;
      }

      if (!activeCard) return;
      if (e.code === 'Space' || e.key === 'Enter') {
        e.preventDefault();
        setIsFlipped((f) => !f);
      } else if (isFlipped) {
        if (e.key === '1') handleRate('AGAIN');
        else if (e.key === '2') handleRate('HARD');
        else if (e.key === '3') handleRate('GOOD');
        else if (e.key === '4') handleRate('EASY');
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [isActiveRecall, browseIndex, browseMaskAnswer, goToBrowseIndex, activeCard, isFlipped, handleRate]);

  if (studyCards.length === 0) {
    return (
      <div
        className="p-8 text-center space-y-2"
        style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
      >
        <Layers className="w-8 h-8 mx-auto" style={{ color: colors.muted }} />
        <p className="text-sm font-bold" style={{ color: colors.inkBold }}>
          No flashcards or recall items extracted from this note yet.
        </p>
        <p className="text-xs" style={{ color: colors.muted }}>
          Add numbered facts (`1. **Term** -&gt; Detail`) or `Q: ... / A: ...` lines to browse cards or practice Active Recall.
        </p>
      </div>
    );
  }

  const renderCardFront = (card: StudyCardBlock) => {
    if (card.kind === 'one_liner') {
      const prompt = reverseSides ? card.detail : card.leadTerm || 'Recall Fact';
      return (
        <div className="space-y-2 text-center">
          <span
            className="inline-block px-2.5 py-0.5 rounded-full text-[0.625rem] font-bold border"
            style={{ backgroundColor: colors.tealLight, color: readableAccent, borderColor: colors.teal }}
          >
            Item #{card.displayIndex} • {reverseSides ? 'Reverse Clue' : 'Front Prompt'}
          </span>
          <div
            className="text-lg sm:text-xl font-bold leading-snug"
            style={{
              fontFamily: "var(--es-font-heading, 'Inter', sans-serif)",
              color: colors.inkBold,
            }}
          >
            <LatexText text={prompt} />
          </div>
        </div>
      );
    }

    const promptTitle = card.title;
    return (
      <div className="space-y-3 text-center">
        <div className="es-scroll-row min-w-0 max-w-full justify-center gap-1.5">
          <span
            className="px-2.5 py-0.5 rounded-full text-[0.625rem] font-bold border"
            style={{ backgroundColor: colors.tealLight, color: readableAccent, borderColor: colors.teal }}
          >
            {card.displayIndex} • {card.questionType || 'Concept Card'}
          </span>
          {card.statusTag && (
            <span
              className="px-2 py-0.5 rounded-full text-[0.625rem] font-bold"
              style={{ backgroundColor: colors.redLight, color: colors.red }}
            >
              {card.statusTag}
            </span>
          )}
        </div>
        <div
          className="text-base sm:text-lg font-bold leading-snug"
          style={{
            fontFamily: "var(--es-font-heading, 'Inter', sans-serif)",
            color: colors.inkBold,
          }}
        >
          <LatexText text={promptTitle} />
        </div>
        {card.optionsList.length > 0 && (
          <div className="text-left max-w-xl mx-auto space-y-1 pt-2 text-xs" style={{ color: colors.ink }}>
            {card.optionsList.map((o) => (
              <div key={o.label}>
                <strong>({o.label})</strong> <LatexText text={o.text} />
              </div>
            ))}
          </div>
        )}
      </div>
    );
  };

  const renderCardBack = (card: StudyCardBlock, headingText: string) => {
    if (card.kind === 'one_liner') {
      const back = reverseSides ? card.leadTerm || card.detail : card.detail;
      return (
        <div className="space-y-2 text-left">
          <div className="text-[0.6875rem] font-bold uppercase tracking-wider" style={{ color: colors.teal }}>
            {headingText}
          </div>
          <div className="text-sm sm:text-base" style={{ color: colors.inkBold, lineHeight: readingLineHeight }}>
            <LatexText text={back} />
          </div>
        </div>
      );
    }

    return (
      <div className="space-y-2.5 text-left">
        <div className="text-[0.6875rem] font-bold uppercase tracking-wider" style={{ color: colors.teal }}>
          {headingText}
        </div>
        {card.correctAnswer && (
          <div
            className="px-3 py-1.5 rounded-lg border text-xs font-bold"
            style={{ backgroundColor: colors.greenLight, borderColor: colors.green, color: colors.greenDark }}
          >
            Correct Answer: <LatexText text={card.correctAnswer} />
          </div>
        )}
        <RichStudyCardSections block={card} />
      </div>
    );
  };

  // --- BROWSE DECK MODE (DEFAULT WHEN ENTERING DECK) ---
  if (!isActiveRecall) {
    const browseCard = studyCards[Math.max(0, Math.min(browseIndex, studyCards.length - 1))];
    const isStarred = bookmarkedSet.has(browseCard.blockIndex);
    const isMastered = masteredSet.has(browseCard.blockIndex);
    const answerVisible = !browseMaskAnswer || browsePeeked;

    return (
      <div className="space-y-3">
        {/* Clean Browse Header + Opt-in Active Recall Trigger */}
        <div
          className="p-3 flex flex-col md:flex-row md:items-center justify-between gap-2.5 es-landscape-reader-bar"
          style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
        >
          <div className="flex items-center gap-2 flex-wrap">
            <span
              className="px-2.5 py-1 border text-xs font-black font-mono tabular-nums"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.pillRadiusPx}px`,
              }}
            >
              Browse Deck • {browseIndex + 1} / {studyCards.length}
            </span>
            <span className="text-[0.6875rem] font-semibold es-landscape-hide" style={{ color: colors.muted }}>
              {deckStats.dueCount > 0
                ? `${deckStats.dueCount} due • ${deckStats.newCount} new`
                : `${deckStats.masteredCount}/${deckStats.totalCount} mastered`}
            </span>
          </div>

          <div className="es-scroll-row min-w-0 max-w-full gap-1.5 text-xs">
            <button
              type="button"
              onClick={() => {
                setBrowseMaskAnswer((m) => !m);
                setBrowsePeeked(false);
              }}
              className="min-h-[44px] flex items-center gap-1 px-2.5 py-1.5 border font-bold whitespace-nowrap"
              style={{
                borderRadius: `${tokens.controlRadiusPx}px`,
                ...(browseMaskAnswer
                  ? { backgroundColor: colors.amberLight, color: colors.badgeWarningText, borderColor: colors.amber }
                  : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }),
              }}
            >
              {browseMaskAnswer ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
              {browseMaskAnswer ? 'Answers Hidden' : 'Hide Answers'}
            </button>

            <button
              type="button"
              onClick={() => setReverseSides((r) => !r)}
              className="min-h-[44px] px-2.5 py-1.5 border font-bold whitespace-nowrap"
              style={{
                borderRadius: `${tokens.controlRadiusPx}px`,
                ...(reverseSides
                  ? { backgroundColor: colors.tealLight, color: readableAccent, borderColor: colors.teal }
                  : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }),
              }}
            >
              {reverseSides ? 'Reverse Sides' : 'Standard Sides'}
            </button>

            <button
              type="button"
              onClick={() => setActiveRecall(true)}
              className="min-h-[44px] flex items-center gap-1.5 px-3 py-1.5 text-xs font-black shadow-sm whitespace-nowrap"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <Sparkles className="w-3.5 h-3.5" />
              Active Recall (SM-2)
            </button>
          </div>
        </div>

        {/* Browsable Flashcard Stage */}
        <div
          className="p-4 sm:p-6 space-y-3.5 es-landscape-deck-stage"
          style={{
            ...resolveCardSurfaceCss(colors, tokens, {
              selected: isMastered || isStarred,
              highlightColor: isMastered ? colors.green : colors.amber,
            }),
            backgroundColor: isMastered ? colors.greenLight : colors.surface,
          }}
        >
          {/* Card Progress & Status Actions */}
          <div className="flex items-center justify-between gap-2 text-xs">
            <span className="font-mono font-bold tabular-nums" style={{ color: readableAccent }}>
              Card #{browseIndex + 1} • SRS: {SpacedRepetitionEngine.statusOf(note.srsStates?.[browseCard.blockIndex])}
            </span>
            <div className="flex items-center gap-1.5">
              {onToggleMastered && (
                <button
                  type="button"
                  onClick={() => onToggleMastered(browseCard.blockIndex)}
                  className="flex items-center gap-1 px-2.5 py-1.5 min-h-[44px] border font-bold whitespace-nowrap"
                  style={{
                    backgroundColor: isMastered ? colors.green : colors.surfaceVariant,
                    borderColor: isMastered ? colors.green : colors.border,
                    color: isMastered ? '#ffffff' : colors.ink,
                    borderRadius: `${tokens.controlRadiusPx}px`,
                  }}
                >
                  <CheckCircle2 className="w-3.5 h-3.5" />
                  {isMastered ? 'Mastered' : 'Master'}
                </button>
              )}
              <button
                type="button"
                onClick={() => onToggleBookmark(browseCard.blockIndex)}
                className="flex items-center gap-1 px-2.5 py-1.5 min-h-[44px] border font-bold whitespace-nowrap"
                style={{
                  backgroundColor: isStarred ? colors.amberLight : colors.surfaceVariant,
                  borderColor: isStarred ? colors.amber : colors.border,
                  color: isStarred ? colors.badgeWarningText : colors.muted,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Star
                  className="w-3.5 h-3.5"
                  style={{
                    color: isStarred ? colors.amber : colors.muted,
                    fill: isStarred ? colors.amber : 'none',
                  }}
                />
                {isStarred ? 'Starred' : 'Star'}
              </button>
            </div>
          </div>

          <div className="w-full h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
            <div
              className="h-full transition-all"
              style={{
                width: `${Math.round(((browseIndex + 1) / Math.max(1, studyCards.length)) * 100)}%`,
                backgroundColor: colors.teal,
                transitionDuration: `${tokens.motionMs(200)}ms`,
              }}
            />
          </div>

          {/* Front Prompt */}
          <div
            className="min-h-[104px] flex items-center justify-center p-4 border es-landscape-deck-prompt"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.borderLight,
              borderRadius: `${tokens.cardRadiusPx}px`,
            }}
          >
            {renderCardFront(browseCard)}
          </div>

          {/* Answer Body or Self-Peek Gate */}
          {answerVisible ? (
            <div
              className="p-4 sm:p-5 border es-landscape-deck-answer"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.teal,
                borderRadius: `${tokens.cardRadiusPx}px`,
              }}
            >
              {renderCardBack(browseCard, 'Full Breakdown & Hierarchy')}
            </div>
          ) : (
            <div className="flex justify-center py-2">
              <button
                type="button"
                onClick={() => setBrowsePeeked(true)}
                className="min-h-[44px] flex items-center gap-2 px-5 py-2 text-xs font-black shadow-sm"
                style={{
                  backgroundColor: colors.primaryButtonBg,
                  color: colors.primaryButtonText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                <Eye className="w-4 h-4" />
                Reveal Answer (Space)
              </button>
            </div>
          )}

          {/* Bottom Prev / Self-Peek / Next Compact Dock */}
          <div className="pt-2 border-t flex items-center justify-between gap-2 min-h-[44px]" style={{ borderColor: colors.borderLight }}>
            <button
              type="button"
              disabled={browseIndex <= 0}
              onClick={() => goToBrowseIndex(browseIndex - 1)}
              className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-1.5 border text-xs font-bold disabled:opacity-40"
              style={{
                backgroundColor: colors.surfaceVariant,
                borderColor: colors.border,
                color: colors.inkBold,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              Prev
            </button>

            <span className="text-[0.6875rem] font-mono tabular-nums font-semibold es-landscape-hide" style={{ color: colors.muted }}>
              Use ← / → or Index strip
            </span>

            <button
              type="button"
              disabled={browseIndex >= studyCards.length - 1}
              onClick={() => goToBrowseIndex(browseIndex + 1)}
              className="min-h-[44px] flex items-center gap-1.5 px-3.5 py-1.5 border text-xs font-bold disabled:opacity-40"
              style={{
                backgroundColor: colors.tealLight,
                borderColor: colors.teal,
                color: readableAccent,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Next
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>
    );
  }

  // --- ACTIVE RECALL MODE (SM-2 ONLY RUNS HERE) ---
  return (
    <div className="space-y-4">
      {/* SRS Stats & Controls Header */}
      <div
        className="p-3.5 flex flex-col md:flex-row md:items-center justify-between gap-2.5 es-landscape-reader-bar"
        style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
      >
        <div className="es-scroll-row min-w-0 max-w-full gap-1.5 text-xs">
          <button
            type="button"
            onClick={() => setActiveRecall(false)}
            className="min-h-[36px] flex items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold whitespace-nowrap"
            style={{ backgroundColor: colors.surface, borderColor: colors.teal, color: readableAccent }}
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            Browse Deck
          </button>
          <span
            className="px-2.5 py-1 rounded-lg font-bold font-mono tabular-nums border"
            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
          >
            Total: {deckStats.totalCount}
          </span>
          <span
            className="px-2.5 py-1 rounded-lg font-bold font-mono tabular-nums"
            style={{ backgroundColor: colors.redLight, color: colors.red }}
          >
            Due: {deckStats.dueCount}
          </span>
          <span
            className="px-2.5 py-1 rounded-lg font-bold font-mono tabular-nums"
            style={{ backgroundColor: colors.blueLight, color: colors.inkBold }}
          >
            New: {deckStats.newCount}
          </span>
          {/* [DEPRECATED 2026-12-01] Reason: Replaced amber-on-amberLight with high-contrast badgeWarningBg/badgeWarningText. Restore if: theme token mapping reverts. */}
          <span
            className="px-2.5 py-1 rounded-lg font-bold font-mono tabular-nums"
            style={{ backgroundColor: colors.badgeWarningBg, color: colors.badgeWarningText }}
          >
            Learning: {deckStats.learningCount}
          </span>
          <span
            className="px-2.5 py-1 rounded-lg font-bold font-mono tabular-nums"
            style={{ backgroundColor: colors.greenLight, color: colors.greenDark }}
          >
            Mastered: {deckStats.masteredCount}
          </span>
          {deckStats.retentionPercent > 0 && (
            <span className="text-[0.6875rem] font-bold font-mono tabular-nums es-landscape-hide" style={{ color: colors.teal }}>
              Retention: {deckStats.retentionPercent}%
            </span>
          )}
        </div>

        <div className="es-scroll-row min-w-0 max-w-full gap-1.5 text-xs">
          <button
            type="button"
            onClick={() => setCramAll((v) => !v)}
            className="min-h-[44px] flex items-center gap-1 px-2.5 py-1.5 border font-bold whitespace-nowrap"
            style={{
              borderRadius: `${tokens.controlRadiusPx}px`,
              ...(cramAll
                ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText, borderColor: colors.primaryButtonBg }
                : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }),
            }}
          >
            <Flame className="w-3.5 h-3.5" />
            {cramAll ? 'Cramming All' : 'Due & New Only'}
          </button>

          <button
            type="button"
            onClick={() => setReverseSides((r) => !r)}
            className="min-h-[44px] px-2.5 py-1.5 border font-bold whitespace-nowrap focus-visible:outline-none focus-visible:ring-2"
            style={{
              borderRadius: `${tokens.controlRadiusPx}px`,
              ...(reverseSides
                ? { backgroundColor: colors.tealLight, color: readableAccent, borderColor: colors.teal }
                : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }),
            }}
          >
            {reverseSides ? 'Reverse Sides' : 'Standard Sides'}
          </button>

          <button
            type="button"
            onClick={() => setShuffleSeed((s) => (s === 0 ? Date.now() : s + 1))}
            className="min-h-[44px] flex items-center gap-1 px-2.5 py-1.5 border font-bold whitespace-nowrap focus-visible:outline-none focus-visible:ring-2"
            style={{
              backgroundColor: colors.surface,
              borderColor: colors.border,
              color: colors.ink,
              borderRadius: `${tokens.controlRadiusPx}px`,
            }}
          >
            <Shuffle className="w-3.5 h-3.5" />
            Shuffle
          </button>

          {confirmReset ? (
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => {
                  onUpdateSrsStates({});
                  setConfirmReset(false);
                }}
                className="min-h-[44px] px-2.5 py-1.5 font-bold text-white whitespace-nowrap focus-visible:outline-none focus-visible:ring-2"
                style={{ backgroundColor: colors.red, borderRadius: `${tokens.controlRadiusPx}px` }}
              >
                Confirm Reset
              </button>
              <button
                type="button"
                onClick={() => setConfirmReset(false)}
                className="min-h-[44px] px-2.5 py-1.5 border font-semibold whitespace-nowrap focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  color: colors.muted,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
              >
                Cancel
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => setConfirmReset(true)}
              className="min-h-[44px] flex items-center gap-1 px-2.5 py-1.5 border font-bold whitespace-nowrap focus-visible:outline-none focus-visible:ring-2"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.red,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              <RotateCcw className="w-3.5 h-3.5" />
              Reset SRS
            </button>
          )}
        </div>
      </div>

      {/* Main Flashcard Stage */}
      {!activeCard ? (
        <div
          className="p-8 text-center space-y-4"
          style={{ ...resolveCardSurfaceCss(colors, tokens), backgroundColor: colors.surfaceVariant }}
        >
          <CheckCircle2 className="w-12 h-12 mx-auto" style={{ color: colors.green }} />
          <div>
            <h4 className="text-base font-black" style={{ color: colors.inkBold }}>
              {reviewedInSession > 0
                ? `Session Complete! Reviewed ${reviewedInSession} card(s).`
                : 'No cards due right now!'}
            </h4>
            <p className="text-xs mt-1" style={{ color: colors.muted }}>
              All due and new cards in this deck are caught up. Enable Cram All to practice mastered cards early, or return to Browse Deck.
            </p>
          </div>
          <div className="es-scroll-row min-w-0 max-w-full justify-center gap-2">
            <button
              type="button"
              onClick={() => setCramAll(true)}
              className="px-4 py-2 min-h-[44px] text-xs font-bold flex-shrink-0"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Practice All Cards (Cram Mode)
            </button>
            <button
              type="button"
              onClick={() => rebuildQueue(cramAll, shuffleSeed)}
              className="px-4 py-2 min-h-[44px] border text-xs font-bold flex-shrink-0"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.border,
                color: colors.ink,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Reload Queue
            </button>
            <button
              type="button"
              onClick={() => setActiveRecall(false)}
              className="px-4 py-2 min-h-[44px] border text-xs font-bold flex-shrink-0"
              style={{
                backgroundColor: colors.surface,
                borderColor: colors.teal,
                color: readableAccent,
                borderRadius: `${tokens.controlRadiusPx}px`,
              }}
            >
              Back to Browse Deck
            </button>
          </div>
        </div>
      ) : (
        <div
          className="p-5 sm:p-7 space-y-4 es-landscape-deck-stage"
          style={resolveCardSurfaceCss(colors, tokens)}
        >
          {/* Progress + Bookmark Bar */}
          <div className="flex items-center justify-between text-xs" style={{ color: colors.muted }}>
            <span className="font-bold font-mono tabular-nums">
              Card {Math.min(currentIdx + 1, queue.length)} of {queue.length}
              {reviewedInSession > 0 ? ` • Reviewed: ${reviewedInSession}` : ''}
            </span>
            <div className="flex items-center gap-2">
              <span className="text-[0.6875rem] font-mono tabular-nums">
                Status: {SpacedRepetitionEngine.statusOf(activeSrs)}
              </span>
              <button
                type="button"
                onClick={() => onToggleBookmark(activeCard.blockIndex)}
                className="p-1.5 border min-w-[44px] min-h-[44px] flex items-center justify-center focus-visible:outline-none focus-visible:ring-2"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.border,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                }}
                title="Bookmark Card"
                aria-label="Bookmark Card"
              >
                <Star
                  className="w-4 h-4"
                  style={{
                    color: bookmarkedSet.has(activeCard.blockIndex) ? colors.amber : colors.muted,
                    fill: bookmarkedSet.has(activeCard.blockIndex) ? colors.amber : 'none',
                  }}
                />
              </button>
            </div>
          </div>

          <div className="w-full h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: colors.surfaceVariant }}>
            <div
              className="h-full transition-all"
              style={{
                width: `${Math.round(((currentIdx + 1) / Math.max(1, queue.length)) * 100)}%`,
                backgroundColor: colors.teal,
                transitionDuration: `${tokens.motionMs(200)}ms`,
              }}
            />
          </div>

          {/* Front Content */}
          <div
            className="min-h-[120px] flex items-center justify-center p-4 border es-landscape-deck-prompt"
            style={{
              backgroundColor: colors.surfaceVariant,
              borderColor: colors.borderLight,
              borderRadius: `${tokens.cardRadiusPx}px`,
            }}
          >
            {renderCardFront(activeCard)}
          </div>

          {/* Reveal / Back Content */}
          {!isFlipped ? (
            <div className="flex flex-col items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => setIsFlipped(true)}
                className="min-h-[44px] flex items-center gap-2 px-6 py-2.5 text-sm font-black shadow transition"
                style={{
                  backgroundColor: colors.primaryButtonBg,
                  color: colors.primaryButtonText,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(150)}ms`,
                }}
              >
                <Eye className="w-4 h-4" />
                Reveal Answer (Space)
              </button>
            </div>
          ) : (
            <div className="space-y-3">
              <div
                className="p-4 sm:p-5 border es-landscape-deck-answer"
                style={{
                  backgroundColor: colors.surfaceVariant,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.cardRadiusPx}px`,
                }}
              >
                {renderCardBack(activeCard, 'Active Recall Answer')}
              </div>

              {/* 4 SM-2 Rating Buttons */}
              {/* [DEPRECATED 2026-12-01] Reason: Replaced Hard(2) amber-on-amberLight with high-contrast badgeWarningText on badgeWarningBg. Restore if: theme token mapping reverts. */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                {(
                  [
                    { rating: 'AGAIN' as SrsRating, label: 'Again (1)', bg: colors.redLight, fg: colors.red, bd: colors.red },
                    { rating: 'HARD' as SrsRating, label: 'Hard (2)', bg: colors.badgeWarningBg, fg: colors.badgeWarningText, bd: colors.amber },
                    { rating: 'GOOD' as SrsRating, label: 'Good (3)', bg: colors.tealLight, fg: readableAccent, bd: colors.teal },
                    { rating: 'EASY' as SrsRating, label: 'Easy (4)', bg: colors.greenLight, fg: colors.greenDark, bd: colors.green },
                  ]
                ).map((btn) => (
                  <button
                    key={btn.rating}
                    type="button"
                    onClick={() => handleRate(btn.rating)}
                    className="p-3 border text-center min-h-[48px] transition hover:opacity-90 focus-visible:outline-none focus-visible:ring-2"
                    style={{
                      backgroundColor: btn.bg,
                      borderColor: btn.bd,
                      color: btn.fg,
                      borderRadius: `${tokens.controlRadiusPx}px`,
                      transitionDuration: `${tokens.motionMs(150)}ms`,
                    }}
                  >
                    <div className="text-xs font-black">{btn.label}</div>
                    <div className="text-[0.6875rem] font-bold font-mono tabular-nums opacity-85 mt-0.5">
                      Next: {intervalPreviews[btn.rating]}
                    </div>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export default FlashcardDeckView;
