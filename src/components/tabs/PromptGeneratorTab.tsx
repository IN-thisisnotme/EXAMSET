import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  BookOpen,
  Check,
  Copy,
  FileText,
  Languages,
  Layers,
  Sliders,
  Sparkles,
} from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import { resolveCardSurfaceCss } from '../../theme/colors';
import {
  FlashcardPromptConfig,
  KnowledgeCollectionType,
  KnowledgePromptConfig,
  PromptPreset,
  PromptPresetMode,
  QuestionPromptConfig,
  VocabularyDeck,
  VocabularyPromptConfig,
} from '../../types/phase4';
import { StudyNoteParser } from '../../utils/studyNoteParser';
import { VocabularyEngine, VocabularyVariants } from '../../utils/vocabularyEngine';
import { FolderItem } from '../../types/exam';
import { PromptPresetBar } from '../PromptPresetBar';
import {
  buildQuestionPrompt,
  DEFAULT_FLASHCARD_CFG,
  DEFAULT_KNOWLEDGE_CFG,
  DEFAULT_QUESTION_CFG,
  DEFAULT_VOCAB_CFG,
  resolveEffectiveExplanationLanguage,
} from '../../utils/promptGeneratorBuilders';
import {
  KnowledgePromptForm,
  QuestionPromptForm,
} from '../prompt/QuestionKnowledgePromptForms';
import {
  FlashcardPromptForm,
  VocabularyPromptForm,
} from '../prompt/FlashcardVocabPromptForms';

interface PromptGeneratorTabProps {
  presets: PromptPreset[];
  onSavePresets: (next: PromptPreset[]) => void;
  vocabDecks: VocabularyDeck[];
  folders?: FolderItem[];
  defaultEnglishVariant?: string;
  onSendToCreator?: (text: string) => void;
  onNavigateToCreator?: () => void;
  onNavigateToKnowledge?: () => void;
  onCreateStudyNoteFromPrompt?: (collectionType: KnowledgeCollectionType, subject: string, topic: string) => void;
  onOpenVocabImport?: () => void;
  onOpenHeadwordInbox?: () => void;
}

export const PromptGeneratorTab: React.FC<PromptGeneratorTabProps> = ({
  presets,
  onSavePresets,
  vocabDecks,
  folders = [],
  defaultEnglishVariant = 'UK',
  onSendToCreator,
  onNavigateToCreator,
  onNavigateToKnowledge,
  onCreateStudyNoteFromPrompt,
  onOpenVocabImport,
  onOpenHeadwordInbox,
}) => {
  const { colors, tokens } = useTheme();
  const [mode, setMode] = useState<PromptPresetMode>('QUESTION_SET');
  const [activePresetIds, setActivePresetIds] = useState<Record<PromptPresetMode, string | null>>({
    QUESTION_SET: null,
    KNOWLEDGE_SET: null,
    FLASHCARD_SET: null,
    VOCABULARY: null,
  });

  const [qCfg, setQCfg] = useState<QuestionPromptConfig>(DEFAULT_QUESTION_CFG);
  const [kCfg, setKCfg] = useState<KnowledgePromptConfig>(DEFAULT_KNOWLEDGE_CFG);
  const [fCfg, setFCfg] = useState<FlashcardPromptConfig>(DEFAULT_FLASHCARD_CFG);
  const [vCfg, setVCfg] = useState<VocabularyPromptConfig>(() => ({
    ...DEFAULT_VOCAB_CFG,
    languageVariant: defaultEnglishVariant || 'UK',
  }));
  const [copied, setCopied] = useState<boolean>(false);

  const savedWordsForTargetLang = useMemo(() => {
    const langLower = vCfg.language.trim().toLowerCase();
    const out: string[] = [];
    for (const d of vocabDecks) {
      if (d.language.trim().toLowerCase() === langLower) {
        for (const e of d.entries) {
          out.push(e.word);
        }
      }
    }
    return Array.from(new Set(out));
  }, [vocabDecks, vCfg.language]);

  const effectiveExplanationLang = useMemo(
    () => resolveEffectiveExplanationLanguage(qCfg),
    [qCfg]
  );

  const questionPrompt = useMemo(
    () => buildQuestionPrompt(qCfg, effectiveExplanationLang),
    [qCfg, effectiveExplanationLang]
  );

  const generatedPrompt = useMemo(() => {
    switch (mode) {
      case 'QUESTION_SET':
        return questionPrompt;
      case 'KNOWLEDGE_SET':
        return StudyNoteParser.compileKnowledgePrompt(kCfg);
      case 'FLASHCARD_SET':
        return StudyNoteParser.compileFlashcardPrompt(fCfg);
      case 'VOCABULARY':
        return VocabularyEngine.compileVocabularyPrompt(vCfg, savedWordsForTargetLang);
    }
  }, [mode, questionPrompt, kCfg, fCfg, vCfg, savedWordsForTargetLang]);

  const handleCopyPrompt = () => {
    navigator.clipboard?.writeText(generatedPrompt);
    setCopied(true);
    setTimeout(() => setCopied(false), 2400);
  };

  // Preset Handlers
  const handleSelectPreset = (preset: PromptPreset) => {
    setActivePresetIds((prev) => ({ ...prev, [preset.mode]: preset.id }));
    if (preset.mode === 'QUESTION_SET' && preset.questionConfig) setQCfg(preset.questionConfig);
    if (preset.mode === 'KNOWLEDGE_SET' && preset.knowledgeConfig) setKCfg(preset.knowledgeConfig);
    if (preset.mode === 'FLASHCARD_SET' && preset.flashcardConfig) setFCfg(preset.flashcardConfig);
    if (preset.mode === 'VOCABULARY' && preset.vocabularyConfig) setVCfg(preset.vocabularyConfig);
  };

  const handleSaveNewPreset = (name: string) => {
    const now = Date.now();
    const newPreset: PromptPreset = {
      id: `preset-${now}-${Math.random().toString(36).slice(2, 6)}`,
      name,
      mode,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
      lastUsedAt: now,
      ...(mode === 'QUESTION_SET' ? { questionConfig: qCfg } : {}),
      ...(mode === 'KNOWLEDGE_SET' ? { knowledgeConfig: kCfg } : {}),
      ...(mode === 'FLASHCARD_SET' ? { flashcardConfig: fCfg } : {}),
      ...(mode === 'VOCABULARY' ? { vocabularyConfig: vCfg } : {}),
    };
    const next = [newPreset, ...presets];
    onSavePresets(next);
    setActivePresetIds((prev) => ({ ...prev, [mode]: newPreset.id }));
  };

  const handleUpdateActivePreset = () => {
    const id = activePresetIds[mode];
    if (!id) return;
    const now = Date.now();
    const next = presets.map((p) =>
      p.id === id
        ? {
            ...p,
            updatedAt: now,
            lastUsedAt: now,
            ...(mode === 'QUESTION_SET' ? { questionConfig: qCfg } : {}),
            ...(mode === 'KNOWLEDGE_SET' ? { knowledgeConfig: kCfg } : {}),
            ...(mode === 'FLASHCARD_SET' ? { flashcardConfig: fCfg } : {}),
            ...(mode === 'VOCABULARY' ? { vocabularyConfig: vCfg } : {}),
          }
        : p
    );
    onSavePresets(next);
  };

  const handleRenamePreset = (id: string, newName: string) => {
    onSavePresets(presets.map((p) => (p.id === id ? { ...p, name: newName, updatedAt: Date.now() } : p)));
  };

  const handleDuplicatePreset = (id: string) => {
    const orig = presets.find((p) => p.id === id);
    if (!orig) return;
    const now = Date.now();
    const copy: PromptPreset = {
      ...orig,
      id: `preset-${now}-${Math.random().toString(36).slice(2, 6)}`,
      name: `${orig.name} (Copy)`,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
    };
    onSavePresets([copy, ...presets]);
    setActivePresetIds((prev) => ({ ...prev, [orig.mode]: copy.id }));
  };

  const handleTogglePinPreset = (id: string) => {
    onSavePresets(presets.map((p) => (p.id === id ? { ...p, isPinned: !p.isPinned } : p)));
  };

  const handleDeletePreset = (id: string) => {
    onSavePresets(presets.filter((p) => p.id !== id));
    if (activePresetIds[mode] === id) {
      setActivePresetIds((prev) => ({ ...prev, [mode]: null }));
    }
  };

  const MODE_TABS: { id: PromptPresetMode; label: string; sub: string; icon: React.ReactNode }[] = [
    { id: 'QUESTION_SET', label: 'Question Set', sub: 'McqParser JSON/Text', icon: <FileText className="w-4 h-4" /> },
    { id: 'KNOWLEDGE_SET', label: 'Knowledge Set', sub: 'Notes, Codex, Tables', icon: <BookOpen className="w-4 h-4" /> },
    { id: 'FLASHCARD_SET', label: 'Flashcard Set', sub: 'Atomic SM-2 Cards', icon: <Layers className="w-4 h-4" /> },
    { id: 'VOCABULARY', label: 'Vocabulary Hub', sub: 'Lexicon & Headwords', icon: <Languages className="w-4 h-4" /> },
  ];

  const isVocabEnglish = VocabularyVariants.isEnglish(vCfg.language);

  return (
    <div className="space-y-5">
      {/* Header Banner + Mode Switcher */}
      <div
        className="space-y-4"
        style={{
          ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
          background: colors.heroGradient,
          borderRadius: `${tokens.dialogRadiusPx}px`,
        }}
      >
        <div className="es-hero-bar">
          <div className="min-w-0">
            <h3 className="text-base font-black flex items-center gap-2 tracking-tight" style={{ color: colors.navyBannerText }}>
              <Sparkles className="w-5 h-5 flex-shrink-0" style={{ color: colors.amber }} />
              <span className="es-clamp-2">Multi-Mode AI Prompt Architect</span>
            </h3>
            <p className="text-xs mt-1 leading-relaxed" style={{ color: colors.navyBannerText, opacity: 0.85 }}>
              Zero-drift prompt blueprints synced with ExamSet Question Parser, Knowledge Studio, SM-2 Flashcards, and Vocabulary Hub.
            </p>
          </div>

          <div className="es-wrap-actions">
            {mode === 'QUESTION_SET' && onSendToCreator && (
              <button
                type="button"
                onClick={() => onSendToCreator(generatedPrompt)}
                className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
              >
                <ArrowRight className="w-3.5 h-3.5" />
                Open in Paper Importer
              </button>
            )}
            {mode === 'KNOWLEDGE_SET' && onCreateStudyNoteFromPrompt && (
              <button
                type="button"
                onClick={() => onCreateStudyNoteFromPrompt(kCfg.collectionType, kCfg.subject, kCfg.topic)}
                className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
              >
                <ArrowRight className="w-3.5 h-3.5" />
                Create Study Note
              </button>
            )}
            {mode === 'FLASHCARD_SET' && onCreateStudyNoteFromPrompt && (
              <button
                type="button"
                onClick={() => onCreateStudyNoteFromPrompt('FLASHCARDS', fCfg.subject, fCfg.topic)}
                className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
              >
                <ArrowRight className="w-3.5 h-3.5" />
                Create Flashcard Deck
              </button>
            )}
            {mode === 'VOCABULARY' && (vCfg.isHeadwordIndexOnly ? onOpenHeadwordInbox : onOpenVocabImport) && (
              <button
                type="button"
                onClick={() => (vCfg.isHeadwordIndexOnly ? onOpenHeadwordInbox?.() : onOpenVocabImport?.())}
                className="min-h-[44px] flex items-center gap-1.5 px-3 py-2 text-xs font-bold border transition flex-shrink-0"
                style={{
                  backgroundColor: colors.tealLight,
                  color: colors.tealDark,
                  borderColor: colors.teal,
                  borderRadius: `${tokens.controlRadiusPx}px`,
                  transitionDuration: `${tokens.motionMs(180)}ms`,
                }}
              >
                <ArrowRight className="w-3.5 h-3.5" />
                {vCfg.isHeadwordIndexOnly ? 'Open Headword Inbox' : 'Import Vocabulary JSON'}
              </button>
            )}

            <button
              type="button"
              onClick={handleCopyPrompt}
              className="min-h-[44px] flex items-center gap-1.5 px-4 py-2 text-xs font-bold shadow-sm transition flex-shrink-0"
              style={{
                backgroundColor: colors.primaryButtonBg,
                color: colors.primaryButtonText,
                borderRadius: `${tokens.controlRadiusPx}px`,
                transitionDuration: `${tokens.motionMs(180)}ms`,
              }}
            >
              {copied ? <Check className="w-4 h-4 text-emerald-300" /> : <Copy className="w-4 h-4" />}
              <span>{copied ? 'Copied!' : 'Copy Prompt'}</span>
            </button>
          </div>
        </div>

        {/* 4-Mode Selector Grid */}
        <div className="grid grid-cols-1 min-[360px]:grid-cols-2 lg:grid-cols-4 gap-2">
          {MODE_TABS.map((mt) => {
            const active = mode === mt.id;
            return (
              <button
                key={mt.id}
                type="button"
                onClick={() => setMode(mt.id)}
                className="min-h-[48px] flex items-center gap-2.5 p-2.5 border text-left transition"
                style={
                  active
                    ? {
                        backgroundColor: colors.primaryButtonBg,
                        color: colors.primaryButtonText,
                        borderColor: colors.primaryButtonBg,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                        transitionDuration: `${tokens.motionMs(180)}ms`,
                      }
                    : {
                        backgroundColor: colors.surface,
                        color: colors.ink,
                        borderColor: colors.border,
                        borderRadius: `${tokens.controlRadiusPx}px`,
                        transitionDuration: `${tokens.motionMs(180)}ms`,
                      }
                }
              >
                <div
                  className="p-2 rounded-lg"
                  style={{
                    backgroundColor: active ? 'rgba(255,255,255,0.18)' : colors.surfaceVariant,
                  }}
                >
                  {mt.icon}
                </div>
                <div className="min-w-0">
                  <div className="text-xs font-bold truncate">{mt.label}</div>
                  <div
                    className="text-[0.625rem] truncate"
                    style={{ color: active ? 'rgba(255,255,255,0.82)' : colors.muted }}
                  >
                    {mt.sub}
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Saved Presets CRUD Bar */}
      <PromptPresetBar
        mode={mode}
        presets={presets}
        activePresetId={activePresetIds[mode]}
        onSelectPreset={handleSelectPreset}
        onSaveNewPreset={handleSaveNewPreset}
        onUpdateActivePreset={handleUpdateActivePreset}
        onRenamePreset={handleRenamePreset}
        onDuplicatePreset={handleDuplicatePreset}
        onTogglePinPreset={handleTogglePinPreset}
        onDeletePreset={handleDeletePreset}
      />

      {/* Configurator + Output */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left Parameters */}
        <div className="lg:col-span-5 space-y-4">
          <div
            className="space-y-4 text-xs"
            style={resolveCardSurfaceCss(colors, tokens, { includePadding: true })}
          >
            <h4 className="font-bold uppercase tracking-wider flex items-center gap-1.5" style={{ color: colors.muted }}>
              <Sliders className="w-3.5 h-3.5" />
              {mode === 'QUESTION_SET' && 'Question Blueprint Parameters'}
              {mode === 'KNOWLEDGE_SET' && 'Knowledge Note Blueprint'}
              {mode === 'FLASHCARD_SET' && 'SM-2 Flashcard Blueprint'}
              {mode === 'VOCABULARY' && 'Lexicon & Proficiency Parameters'}
            </h4>

            {mode === 'QUESTION_SET' && (
              <QuestionPromptForm qCfg={qCfg} setQCfg={setQCfg} folders={folders} />
            )}

            {mode === 'KNOWLEDGE_SET' && (
              <KnowledgePromptForm kCfg={kCfg} setKCfg={setKCfg} folders={folders} />
            )}

            {mode === 'FLASHCARD_SET' && (
              <FlashcardPromptForm fCfg={fCfg} setFCfg={setFCfg} folders={folders} />
            )}

            {mode === 'VOCABULARY' && (
              <VocabularyPromptForm
                vCfg={vCfg}
                setVCfg={setVCfg}
                isVocabEnglish={isVocabEnglish}
                savedWordsForTargetLang={savedWordsForTargetLang}
              />
            )}
          </div>

          <div
            className="text-xs space-y-1.5"
            style={{
              ...resolveCardSurfaceCss(colors, tokens, { includePadding: true }),
              backgroundColor: colors.tealLight,
              color: colors.ink,
            }}
          >
            <div className="font-bold flex items-center gap-1.5" style={{ color: colors.tealDark }}>
              <BookOpen className="w-4 h-4" />
              Next Step After Running in AI
            </div>
            <p className="leading-relaxed" style={{ lineHeight: tokens.distractionFreeReading ? 1.7 : 1.55 }}>
              {mode === 'QUESTION_SET' && (
                <>
                  Paste the AI output into{' '}
                  <button onClick={() => onNavigateToCreator?.()} className="underline font-bold" style={{ color: colors.tealDark }}>
                    Exam Workbench
                  </button>{' '}
                  or the Paper Importer.
                </>
              )}
              {(mode === 'KNOWLEDGE_SET' || mode === 'FLASHCARD_SET') && (
                <>
                  Paste the structured markdown into{' '}
                  <button onClick={() => onNavigateToKnowledge?.()} className="underline font-bold" style={{ color: colors.tealDark }}>
                    Knowledge Studio
                  </button>{' '}
                  for Active Recall masking, Dictation, or SM-2 review.
                </>
              )}
              {mode === 'VOCABULARY' && (
                <>
                  Paste the result into{' '}
                  <button
                    onClick={() => (vCfg.isHeadwordIndexOnly ? onOpenHeadwordInbox?.() : onOpenVocabImport?.())}
                    className="underline font-bold"
                    style={{ color: colors.tealDark }}
                  >
                    {vCfg.isHeadwordIndexOnly ? 'Headword Inbox' : 'Vocabulary Hub Importer'}
                  </button>{' '}
                  for deduplicated storage &amp; SM-2 training.
                </>
              )}
            </p>
          </div>
        </div>

        {/* Right Output Box */}
        <div className="lg:col-span-7 min-w-0">
          <div
            className="bg-slate-900 p-4 sm:p-5 shadow-lg border border-slate-800 flex flex-col h-full min-h-[300px] lg:min-h-[500px]"
            style={{ borderRadius: `${tokens.cardRadiusPx}px` }}
          >
            <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-slate-800 mb-3 text-xs text-slate-400">
              <span className="font-mono text-slate-200 flex items-center gap-2 min-w-0 break-words">
                <span className="w-2.5 h-2.5 rounded-full bg-emerald-400 flex-shrink-0" />
                Ready-to-Run LLM Prompt ({mode.replace('_', ' ')})
              </span>
              <span className="tabular-nums flex-shrink-0">{generatedPrompt.length} chars</span>
            </div>

            <textarea
              readOnly
              value={generatedPrompt}
              className="flex-1 w-full bg-transparent text-slate-200 font-mono text-xs leading-relaxed border-0 resize-none focus:outline-none"
            />

            <div className="pt-4 border-t border-slate-800 flex flex-wrap items-center justify-between gap-2">
              <span className="text-[0.6875rem] text-slate-400">
                Engineered for zero-drift offline parsing
              </span>
              <button
                type="button"
                onClick={handleCopyPrompt}
                className="min-h-[44px] flex items-center gap-1.5 px-4 py-2 text-xs font-bold bg-teal-600 hover:bg-teal-500 text-white transition shadow"
                style={{ borderRadius: `${tokens.controlRadiusPx}px` }}
              >
                {copied ? <Check className="w-4 h-4 text-emerald-200" /> : <Copy className="w-4 h-4" />}
                <span>{copied ? 'Copied' : 'Copy Prompt'}</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default PromptGeneratorTab;
