import React from 'react';
import { useTheme } from '../../theme/ThemeProvider';
import { FolderItem } from '../../types/exam';
import {
  KNOWLEDGE_COLLECTION_META,
  KnowledgeCollectionType,
  KnowledgeDepth,
  KnowledgeLayerOrder,
  KnowledgePromptConfig,
  QuestionPromptConfig,
} from '../../types/phase4';
import { UserFolderDropdownInput } from '../UserFolderDropdown';

interface QuestionPromptFormProps {
  qCfg: QuestionPromptConfig;
  setQCfg: (next: QuestionPromptConfig) => void;
  folders: FolderItem[];
}

export const QuestionPromptForm: React.FC<QuestionPromptFormProps> = ({
  qCfg,
  setQCfg,
  folders,
}) => {
  const { colors } = useTheme();
  return (
    <div className="space-y-3">
      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Target Examination
        </label>
        <UserFolderDropdownInput
          value={qCfg.examType}
          onChange={(next) => setQCfg({ ...qCfg, examType: next })}
          onSelectEntry={(entry) => {
            const segs = entry.fullPath.split('>').map((s) => s.trim()).filter(Boolean);
            const parentExam = segs[0] || entry.leafName;
            const childPath = segs.length > 1 ? segs.slice(1).join(' > ') : qCfg.subject;
            setQCfg({ ...qCfg, examType: parentExam, subject: childPath });
          }}
          folders={folders}
          placeholder="e.g., GRE, SAT, Bar Exam, University Finals"
          buttonAriaLabel="Choose Target Examination from your folders"
          inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Subject / User Folder Path
        </label>
        <UserFolderDropdownInput
          value={qCfg.subject}
          onChange={(next) => setQCfg({ ...qCfg, subject: next })}
          onSelectEntry={(entry) => setQCfg({ ...qCfg, subject: entry.fullPath })}
          folders={folders}
          placeholder="e.g., Organic Chemistry or Parent > Child > Sub-Child"
          buttonAriaLabel="Choose Subject from your folders"
          inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Module / Paper Code (Optional)
        </label>
        <input
          type="text"
          value={qCfg.moduleCode || ''}
          onChange={(e) => setQCfg({ ...qCfg, moduleCode: e.target.value })}
          placeholder="e.g., Paper I, Course-101, Unit 3"
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Specific Topics
        </label>
        <textarea
          value={qCfg.topic}
          onChange={(e) => setQCfg({ ...qCfg, topic: e.target.value })}
          rows={2}
          placeholder="e.g., Electrostatics, Gauss's Law, Capacitors..."
          className="w-full min-h-[4.5rem] resize-y px-3 py-2 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div
        className="p-3 rounded-lg border space-y-2.5"
        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
      >
        <div className="flex items-center justify-between">
          <span className="font-semibold" style={{ color: colors.ink }}>
            Target Format
          </span>
          <div className="flex gap-1">
            {([4, 5] as const).map((optN) => (
              <button
                key={optN}
                type="button"
                onClick={() => setQCfg({ ...qCfg, optionCount: optN })}
                className="px-2 py-0.5 rounded text-[0.625rem] font-bold border"
                style={
                  qCfg.optionCount === optN
                    ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                    : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }
                }
              >
                {optN} Opts
              </button>
            ))}
          </div>
        </div>

        <div className="es-adaptive-cols-3">
          {(['JSON', 'Text', 'Table'] as const).map((fmt) => (
            <button
              key={fmt}
              type="button"
              onClick={() => setQCfg({ ...qCfg, targetOutputFormat: fmt })}
              className="px-2 py-1.5 rounded-md font-bold border transition"
              style={
                qCfg.targetOutputFormat === fmt
                  ? { backgroundColor: colors.primaryButtonBg, color: colors.primaryButtonText, borderColor: colors.primaryButtonBg }
                  : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }
              }
            >
              {fmt}
            </button>
          ))}
        </div>

        <div className="flex items-center justify-between pt-1 border-t" style={{ borderColor: colors.borderLight }}>
          <span className="text-[0.6875rem]" style={{ color: colors.muted }}>
            Prompt Length:
          </span>
          <div className="flex gap-1">
            {(['Concise', 'Comprehensive'] as const).map((d) => (
              <button
                key={d}
                type="button"
                onClick={() => setQCfg({ ...qCfg, promptDensity: d })}
                className="px-2 py-0.5 rounded text-[0.625rem] font-bold"
                style={
                  qCfg.promptDensity === d
                    ? { backgroundColor: colors.navyBanner, color: colors.navyBannerText }
                    : { backgroundColor: colors.surface, color: colors.muted }
                }
              >
                {d}
              </button>
            ))}
          </div>
        </div>
      </div>

      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Question Count
          </label>
          <select
            value={qCfg.questionCount}
            onChange={(e) => setQCfg({ ...qCfg, questionCount: Number(e.target.value) })}
            className="w-full px-3 py-2 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {[10, 20, 30, 50, 100].map((n) => (
              <option key={n} value={n}>
                {n} Questions
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Difficulty / Style
          </label>
          <select
            value={qCfg.difficulty}
            onChange={(e) => setQCfg({ ...qCfg, difficulty: e.target.value })}
            className="w-full px-3 py-2 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            <option value="Mixed">Mixed Standard</option>
            <option value="Standard">Standard / Moderate</option>
            <option value="Hard">Advanced / Hard</option>
            <option value="Assertion-Reason">Assertion–Reason</option>
            <option value="MSQ">Multiple-Select (MSQ)</option>
          </select>
        </div>
      </div>

      <div
        className="p-3 rounded-lg border space-y-2.5"
        style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border }}
      >
        <label className="block font-semibold" style={{ color: colors.ink }}>
          Question Language
        </label>
        <input
          type="text"
          value={qCfg.questionLanguage}
          onChange={(e) => setQCfg({ ...qCfg, questionLanguage: e.target.value })}
          placeholder="Any language (e.g., English, Spanish, French, Arabic...)"
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
        />
        <div className="es-scroll-row min-w-0 max-w-full gap-1">
          {['English', 'Spanish', 'French', 'German', 'Arabic', 'Japanese', 'Hindi'].map((lng) => (
            <button
              key={lng}
              type="button"
              onClick={() => setQCfg({ ...qCfg, questionLanguage: lng })}
              className="px-1.5 py-0.5 rounded text-[0.625rem] border font-semibold"
              style={
                qCfg.questionLanguage.toLowerCase() === lng.toLowerCase()
                  ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                  : { backgroundColor: colors.surface, color: colors.ink, borderColor: colors.border }
              }
            >
              {lng}
            </button>
          ))}
        </div>

        <div className="es-adaptive-cols-2 pt-2 border-t" style={{ borderColor: colors.borderLight }}>
          <div>
            <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
              Explanation Language
            </label>
            <select
              value={qCfg.explanationChoice}
              onChange={(e) => setQCfg({ ...qCfg, explanationChoice: e.target.value })}
              className="w-full px-2 py-1.5 rounded-lg border"
              style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
            >
              <option value="Same as Question">Same as Question</option>
              <option value="English">English</option>
              <option value="Bilingual">
                {(qCfg.questionLanguage.trim() || 'English').toLowerCase() === 'english'
                  ? qCfg.customExplanationLanguage.trim()
                    ? `Bilingual (Eng & ${qCfg.customExplanationLanguage.trim()})`
                    : 'Bilingual (Dual)'
                  : `Bilingual (Eng & ${qCfg.questionLanguage.trim()})`}
              </option>
              <option value="Custom">Custom...</option>
            </select>
            {(qCfg.explanationChoice === 'Custom' ||
              (qCfg.explanationChoice === 'Bilingual' &&
                (qCfg.questionLanguage.trim() || 'English').toLowerCase() === 'english')) && (
              <input
                type="text"
                value={qCfg.customExplanationLanguage}
                onChange={(e) => setQCfg({ ...qCfg, customExplanationLanguage: e.target.value })}
                placeholder={
                  qCfg.explanationChoice === 'Bilingual'
                    ? 'Second language (e.g., Spanish, French)...'
                    : 'Language (e.g., Spanish, Arabic)...'
                }
                className="w-full mt-1 px-2 py-1 rounded border"
                style={{ backgroundColor: colors.surface, borderColor: colors.border, color: colors.inkBold }}
              />
            )}
          </div>

          <div className="space-y-1.5 pt-4">
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={qCfg.includeExplanations}
                onChange={(e) => setQCfg({ ...qCfg, includeExplanations: e.target.checked })}
              />
              <span className="font-semibold" style={{ color: colors.ink }}>
                Include Solutions
              </span>
            </label>
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={qCfg.includeFormulasAndDiagrams}
                onChange={(e) => setQCfg({ ...qCfg, includeFormulasAndDiagrams: e.target.checked })}
              />
              <span className="font-semibold" style={{ color: colors.ink }}>
                LaTeX Math
              </span>
            </label>
          </div>
        </div>
      </div>
    </div>
  );
};

interface KnowledgePromptFormProps {
  kCfg: KnowledgePromptConfig;
  setKCfg: (next: KnowledgePromptConfig) => void;
  folders: FolderItem[];
}

export const KnowledgePromptForm: React.FC<KnowledgePromptFormProps> = ({
  kCfg,
  setKCfg,
  folders,
}) => {
  const { colors } = useTheme();
  return (
    <div className="space-y-3">
      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Knowledge Collection Type
        </label>
        <select
          value={kCfg.collectionType}
          onChange={(e) =>
            setKCfg({ ...kCfg, collectionType: e.target.value as KnowledgeCollectionType })
          }
          className="w-full px-3 py-2 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        >
          {(Object.keys(KNOWLEDGE_COLLECTION_META) as KnowledgeCollectionType[]).map((key) => (
            <option key={key} value={key}>
              {KNOWLEDGE_COLLECTION_META[key].label}
            </option>
          ))}
        </select>
        <p className="text-[0.6875rem] mt-1" style={{ color: colors.muted }}>
          {KNOWLEDGE_COLLECTION_META[kCfg.collectionType].description}
        </p>
      </div>

      {kCfg.collectionType === 'CUSTOM' && (
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Custom Collection Name
          </label>
          <input
            type="text"
            value={kCfg.customCollectionLabel}
            onChange={(e) => setKCfg({ ...kCfg, customCollectionLabel: e.target.value })}
            placeholder="e.g., Case Law Briefs"
            className="w-full px-3 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      )}

      <div className="es-adaptive-cols-2 gap-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Target Exam
          </label>
          <UserFolderDropdownInput
            value={kCfg.examTarget}
            onChange={(next) => setKCfg({ ...kCfg, examTarget: next })}
            onSelectEntry={(entry) => {
              const segs = entry.fullPath.split('>').map((s) => s.trim()).filter(Boolean);
              const parentExam = segs[0] || entry.leafName;
              const childPath = segs.length > 1 ? segs.slice(1).join(' > ') : kCfg.subject;
              setKCfg({ ...kCfg, examTarget: parentExam, subject: childPath });
            }}
            folders={folders}
            placeholder="e.g., MCAT, Bar Exam, Finals"
            buttonAriaLabel="Choose Target Exam from your folders"
            inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Subject
          </label>
          <UserFolderDropdownInput
            value={kCfg.subject}
            onChange={(next) => setKCfg({ ...kCfg, subject: next })}
            onSelectEntry={(entry) => setKCfg({ ...kCfg, subject: entry.fullPath })}
            folders={folders}
            placeholder="e.g., Cell Biology, Macroeconomics"
            buttonAriaLabel="Choose Subject from your folders"
            inputStyle={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Module / Paper Code (Optional)
        </label>
        <input
          type="text"
          value={kCfg.moduleCode || ''}
          onChange={(e) => setKCfg({ ...kCfg, moduleCode: e.target.value })}
          placeholder="e.g., Paper I, Course-101, Unit 3"
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Chapter / Topic Scope
        </label>
        <textarea
          value={kCfg.topic}
          onChange={(e) => setKCfg({ ...kCfg, topic: e.target.value })}
          rows={2}
          placeholder="e.g., Enzyme Kinetics, Constitutional Law, Thermodynamics..."
          className="w-full min-h-[4.5rem] resize-y px-3 py-2 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>

      <div className="es-adaptive-cols-3">
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Item Count
          </label>
          <select
            value={kCfg.itemCount}
            onChange={(e) => setKCfg({ ...kCfg, itemCount: Number(e.target.value) })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            {[8, 12, 15, 20, 30, 50].map((n) => (
              <option key={n} value={n}>
                {n} items
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Depth
          </label>
          <select
            value={kCfg.depth}
            onChange={(e) => setKCfg({ ...kCfg, depth: e.target.value as KnowledgeDepth })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          >
            <option value="CRISP">Crisp</option>
            <option value="BALANCED">Balanced</option>
            <option value="DEEP">Deep Codex</option>
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Language
          </label>
          <input
            type="text"
            value={kCfg.language}
            onChange={(e) => setKCfg({ ...kCfg, language: e.target.value })}
            className="w-full px-2 py-1.5 rounded-lg border"
            style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
          />
        </div>
      </div>

      {kCfg.collectionType === 'LONG_ANSWER' && (
        <div>
          <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
            Response Word-Limit
          </label>
          <div className="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-4 gap-1.5">
            {[
              { value: '', label: 'Auto (By Depth)' },
              { value: '~150 words', label: 'Short (~150w)' },
              { value: '~250 words', label: 'Standard (~250w)' },
              { value: '~500 words', label: 'Extended (~500w)' },
            ].map((opt) => {
              const isSel = (kCfg.answerWordTarget || '') === opt.value;
              return (
                <button
                  key={opt.label}
                  type="button"
                  onClick={() => setKCfg({ ...kCfg, answerWordTarget: opt.value })}
                  className="min-h-[44px] px-2 py-1.5 rounded-md font-bold border text-[0.6875rem] transition"
                  style={
                    isSel
                      ? { backgroundColor: colors.teal, color: colors.onAccentText, borderColor: colors.teal }
                      : { backgroundColor: colors.surfaceVariant, color: colors.ink, borderColor: colors.border }
                  }
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>
      )}

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Layer / Line Order
        </label>
        <select
          value={kCfg.layerOrder}
          onChange={(e) => setKCfg({ ...kCfg, layerOrder: e.target.value as KnowledgeLayerOrder })}
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        >
          <option value="TERM_FIRST">Term First (**Term** -&gt; Detail)</option>
          <option value="BACKWARDS_ANSWER_FIRST">Scenario Clue First (Clue -&gt; **Target**)</option>
          <option value="QA_SEPARATE_LINES">Q / A Separate Lines (Q: ... / A: ...)</option>
          <option value="AUTO_DETECT">Auto-Detect Best Order</option>
        </select>
      </div>

      <div className="es-adaptive-cols-2 pt-1">
        {[
          { key: 'includeLatexMath', label: 'LaTeX Equations ($...$)' },
          { key: 'includeCallouts', label: 'Exam Tip Callouts (> ...)' },
          { key: 'includeComparisonTable', label: 'Comparison Table' },
          { key: 'includePyqTags', label: '[PYQ Focus] Badges' },
          { key: 'includeBilingualTerms', label: 'English Term Glossary' },
          { key: 'preserveNestedBullets', label: 'Nested Sub-Points' },
        ].map((chk) => (
          <label key={chk.key} className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={Boolean((kCfg as unknown as Record<string, unknown>)[chk.key])}
              onChange={(e) => setKCfg({ ...kCfg, [chk.key]: e.target.checked })}
            />
            <span style={{ color: colors.ink }}>{chk.label}</span>
          </label>
        ))}
      </div>

      <div>
        <label className="block font-semibold mb-1" style={{ color: colors.ink }}>
          Custom Instruction (Optional)
        </label>
        <input
          type="text"
          value={kCfg.customInstruction}
          onChange={(e) => setKCfg({ ...kCfg, customInstruction: e.target.value })}
          placeholder="e.g., Include primary citations or worked numerical steps..."
          className="w-full px-3 py-1.5 rounded-lg border"
          style={{ backgroundColor: colors.surfaceVariant, borderColor: colors.border, color: colors.inkBold }}
        />
      </div>
    </div>
  );
};
