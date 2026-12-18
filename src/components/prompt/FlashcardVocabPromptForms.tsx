import React from 'react';
import { ListChecks } from 'lucide-react';
import { useTheme } from '../../theme/ThemeProvider';
import { FolderItem } from '../../types/exam';
import {
  FlashcardPromptConfig,
  FlashcardPromptStyle,
  VocabularyLevelCode,
  VocabularyPromptConfig,
  VocabularyUtilityTier,
} from '../../types/phase4';
import { createFlashcardDeckStatsLabel } from '../../utils/studyNoteParser';
import { getLevelDescriptor, PROMPT_LEVEL_CODES } from '../../utils/vocabularyEngine';
import { UserFolderDropdownInput } from '../UserFolderDropdown';

interface FlashcardPromptFormProps {
  fCfg: FlashcardPromptConfig;
  setFCfg: (next: FlashcardPromptConfig) => void;
  folders: FolderItem[];
}

export const FlashcardPromptForm: React.FC<FlashcardPromptFormProps> = ({
  fCfg,
  setFCfg,
  folders,
}) => {
  const { colors } = useTheme();
  return (
    <div className="space-y-3">
      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Card Presentation Style
        </label>
        <div className="es-adaptive-cols-2">
          {(
            [
              'QA_RETRIEVAL',
              'TERM_DEFINITION',
              'CLOZE_SCENARIO',
              'FORMULA_TRAP',
            ] as FlashcardPromptStyle[]
          ).map((st) => {
            const active = fCfg.cardStyle === st;
            return (
              <button
                key={st}
                type="button"
                onClick={() => setFCfg({ ...fCfg, cardStyle: st })}
                className="p-2 rounded-lg border text-left font-bold text-[0.6875rem] transition"
                style={
                  active
                    ? {
                        backgroundColor: colors.primaryButtonBg,
                        color: colors.primaryButtonText,
                        borderColor: colors.primaryButtonBg,
                      }
                    : {
                        backgroundColor: colors.surfaceVariant,
                        color: colors.ink,
                        borderColor: colors.border,
                      }
                }
              >
                {createFlashcardDeckStatsLabel(st)}
              </button>
            );
          })}
        </div>
      </div>

      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Target Exam
          </label>
          <UserFolderDropdownInput
            value={fCfg.examTarget}
            onChange={(next) => setFCfg({ ...fCfg, examTarget: next })}
            onSelectEntry={(entry) => {
              const segs = entry.fullPath.split('>').map((s) => s.trim()).filter(Boolean);
              const parentExam = segs[0] || entry.leafName;
              const childPath = segs.length > 1 ? segs.slice(1).join(' > ') : fCfg.subject;
              setFCfg({ ...fCfg, examTarget: parentExam, subject: childPath });
            }}
            folders={folders}
            placeholder="e.g., USMLE, AP Biology, University Finals"
            buttonAriaLabel="Choose Target Exam from your folders"
            inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Subject
          </label>
          <UserFolderDropdownInput
            value={fCfg.subject}
            onChange={(next) => setFCfg({ ...fCfg, subject: next })}
            onSelectEntry={(entry) => setFCfg({ ...fCfg, subject: entry.fullPath })}
            folders={folders}
            placeholder="e.g., Neuroanatomy, Linear Algebra"
            buttonAriaLabel="Choose Subject from your folders"
            inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Deck Topics
        </label>
        <textarea
          value={fCfg.topic}
          onChange={(e) => setFCfg({ ...fCfg, topic: e.target.value })}
          rows={3}
          placeholder="Enter flashcard deck topics or syllabus modules..."
          className="w-full px-3 py-2 rounded-lg border min-h-[4.5rem] resize-y"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Card Count
          </label>
          <select
            value={fCfg.cardCount}
            onChange={(e) => setFCfg({ ...fCfg, cardCount: Number(e.target.value) })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {[10, 15, 20, 30, 40, 60].map((n) => (
              <option key={n} value={n}>
                {n} Flashcards
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Language
          </label>
          <input
            type="text"
            value={fCfg.language}
            onChange={(e) => setFCfg({ ...fCfg, language: e.target.value })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      </div>

      <div className="es-adaptive-cols-2 pt-1">
        {[
          { key: 'atomicSrsMode', label: 'Atomic SRS (<= 22 words)' },
          { key: 'includeExamTraps', label: 'Include Exam Trap' },
          { key: 'includeMnemonics', label: 'Include Mnemonics' },
          { key: 'includeLatexMath', label: 'LaTeX Equations' },
          { key: 'includeExamples', label: 'Brief Examples' },
        ].map((chk) => (
          <label key={chk.key} className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={Boolean((fCfg as unknown as Record<string, unknown>)[chk.key])}
              onChange={(e) => setFCfg({ ...fCfg, [chk.key]: e.target.checked })}
            />
            <span style={{ color: colors.ink }}>{chk.label}</span>
          </label>
        ))}
      </div>
    </div>
  );
};

interface VocabularyPromptFormProps {
  vCfg: VocabularyPromptConfig;
  setVCfg: (next: VocabularyPromptConfig) => void;
  isVocabEnglish: boolean;
  savedWordsForTargetLang: string[];
}

export const VocabularyPromptForm: React.FC<VocabularyPromptFormProps> = ({
  vCfg,
  setVCfg,
  isVocabEnglish,
  savedWordsForTargetLang,
}) => {
  const { colors } = useTheme();
  return (
    <div className="space-y-3">
      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Target Language
          </label>
          <input
            type="text"
            value={vCfg.language}
            onChange={(e) => setVCfg({ ...vCfg, language: e.target.value })}
            className="w-full px-3 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
          <div className="es-scroll-row min-w-0 max-w-full gap-1 mt-1">
            {['English', 'Japanese', 'Korean', 'French', 'German', 'Spanish'].map((lng) => (
              <button
                key={lng}
                type="button"
                onClick={() => setVCfg({ ...vCfg, language: lng })}
                className="px-1.5 py-0.5 rounded text-[0.625rem] border font-semibold"
                style={
                  vCfg.language.toLowerCase() === lng.toLowerCase()
                    ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                    : { backgroundColor: colors.surfaceVariant, color: colors.ink, borderColor: colors.border }
                }
              >
                {lng}
              </button>
            ))}
          </div>
        </div>

        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Proficiency Level
          </label>
          <select
            value={vCfg.levelCode}
            onChange={(e) => setVCfg({ ...vCfg, levelCode: e.target.value as VocabularyLevelCode })}
            className="w-full px-3 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {PROMPT_LEVEL_CODES.map((code) => (
              <option key={code} value={code}>
                {getLevelDescriptor(code, vCfg.language, vCfg.customLevelLabel).title}
              </option>
            ))}
          </select>
        </div>
      </div>

      {isVocabEnglish && (
        <div
          className="p-2.5 rounded-lg border flex items-center justify-between gap-2"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
        >
          <span className="font-semibold" style={{ color: colors.ink }}>
            English Variant:
          </span>
          <div className="flex gap-1">
            {(['UK', 'US', 'Neutral'] as const).map((vr) => (
              <button
                key={vr}
                type="button"
                onClick={() => setVCfg({ ...vCfg, languageVariant: vr })}
                className="px-2.5 py-1 rounded-md text-[0.6875rem] font-bold border"
                style={
                  vCfg.languageVariant.toUpperCase() === vr.toUpperCase()
                    ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                    : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }
                }
              >
                {vr}
              </button>
            ))}
          </div>
        </div>
      )}

      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Domain / Exam
          </label>
          <input
            type="text"
            value={vCfg.domain}
            onChange={(e) => setVCfg({ ...vCfg, domain: e.target.value })}
            className="w-full px-3 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Bridge Translation Language
          </label>
          <input
            type="text"
            value={vCfg.translationLanguage}
            onChange={(e) => setVCfg({ ...vCfg, translationLanguage: e.target.value })}
            placeholder="Optional (e.g., Spanish, Arabic, French)"
            className="w-full px-3 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Topic Focus
        </label>
        <input
          type="text"
          value={vCfg.topic}
          onChange={(e) => setVCfg({ ...vCfg, topic: e.target.value })}
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div className="es-adaptive-cols-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Words
          </label>
          <select
            value={vCfg.wordCount}
            onChange={(e) => setVCfg({ ...vCfg, wordCount: Number(e.target.value) })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {[10, 15, 20, 25, 40].map((n) => (
              <option key={n} value={n}>
                {n} words
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Examples / Word
          </label>
          <select
            value={vCfg.examplesPerWord}
            onChange={(e) => setVCfg({ ...vCfg, examplesPerWord: Number(e.target.value) })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {[1, 2, 3].map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Format
          </label>
          <select
            value={vCfg.outputFormat}
            onChange={(e) =>
              setVCfg({ ...vCfg, outputFormat: e.target.value as 'Strict JSON' | 'Structured Text' })
            }
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            <option value="Strict JSON">Strict JSON</option>
            <option value="Structured Text">Structured Text</option>
          </select>
        </div>
      </div>

      {/* Headword Stage-1 Toggle + Exclusion */}
      <div
        className="p-2.5 rounded-lg border space-y-2"
        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
      >
        <label className="flex items-center justify-between gap-2 cursor-pointer font-bold">
          <span className="flex items-center gap-1.5" style={{ color: colors.inkBold }}>
            <ListChecks className="w-3.5 h-3.5" style={{ color: colors.teal }} />
            Stage-1 Headword Index-Only Mode
          </span>
          <input
            type="checkbox"
            checked={vCfg.isHeadwordIndexOnly}
            onChange={(e) => setVCfg({ ...vCfg, isHeadwordIndexOnly: e.target.checked })}
          />
        </label>
        {vCfg.isHeadwordIndexOnly && (
          <select
            value={vCfg.utilityTier}
            onChange={(e) => setVCfg({ ...vCfg, utilityTier: e.target.value as VocabularyUtilityTier })}
            className="w-full px-2 py-1 rounded border"
            style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
          >
            <option value="EXAM_EDITORIAL">Competitive Exam Editorial Tier</option>
            <option value="DAILY_HIGH_FREQUENCY">Daily High-Frequency Tier</option>
            <option value="LITERARY_PRECISION">Literary & Formal Precision Tier</option>
            <option value="GENERAL_BALANCED">Balanced High-Yield Mix</option>
          </select>
        )}

        <label className="flex items-center gap-2 cursor-pointer">
          <input
            type="checkbox"
            checked={vCfg.excludeAlreadySavedWords}
            onChange={(e) => setVCfg({ ...vCfg, excludeAlreadySavedWords: e.target.checked })}
          />
          <span style={{ color: colors.ink }}>
            Exclude {savedWordsForTargetLang.length} already-saved {vCfg.language} word(s)
          </span>
        </label>
      </div>

      {!vCfg.isHeadwordIndexOnly && (
        <div className="es-adaptive-cols-2">
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={vCfg.includePronunciation}
              onChange={(e) => setVCfg({ ...vCfg, includePronunciation: e.target.checked })}
            />
            <span style={{ color: colors.ink }}>IPA / Reading</span>
          </label>
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={vCfg.includeSynonymsAndCollocations}
              onChange={(e) => setVCfg({ ...vCfg, includeSynonymsAndCollocations: e.target.checked })}
            />
            <span style={{ color: colors.ink }}>Synonyms &amp; Collocations</span>
          </label>
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={vCfg.includeUsageNote}
              onChange={(e) => setVCfg({ ...vCfg, includeUsageNote: e.target.checked })}
            />
            <span style={{ color: colors.ink }}>Usage / Exam Traps</span>
          </label>
        </div>
      )}
    </div>
  );
};
