import test from 'node:test';
import assert from 'node:assert/strict';

import {
  Fraction,
  resolvePaperMarking,
  scorePaperExact,
} from '../src/utils/rationalMath';
import {
  DEFAULT_STANDARD_IMPORT_LIMIT_BYTES,
  detectAndValidateDocumentSignature,
  sanitizeDocumentTitle,
  sanitizeZipEntryPath,
} from '../src/types/studyDocs';
import {
  StudyDocsIdbStore,
  computeSha256Hex,
} from '../src/data/studyDocsIdbStore';
import {
  buildZipArchive,
  readZipEntries,
} from '../src/utils/zipArchiveHelper';
import {
  applyVaultRestoreToState,
  buildAndroidZipVaultArchive,
  buildVaultArchive,
  inspectVaultArchiveBytes,
  inspectVaultArchiveText,
  type WorkspaceBackupState,
} from '../src/utils/vaultArchiveEngine';
import { DEFAULT_DICTATION_CONFIG } from '../src/types/phase4';
import {
  DEFAULT_BRAIN_LAB_SETTINGS,
  DEFAULT_POMODORO_CONFIG,
  EMPTY_BRAIN_LAB_STATS,
} from '../src/types/phase5';
import { createDefaultUpscProfileState } from '../src/types/upsc';
import type { QuestionItem } from '../src/types/exam';

function makeQuestion(num: number, correctAnswer = 'A', isNeutralized = false): QuestionItem {
  return {
    num,
    question: `Question ${num}`,
    options: { a: 'Opt A', b: 'Opt B', c: 'Opt C', d: 'Opt D' },
    correctAnswer,
    explanation: '',
    isNeutralized,
  };
}

function makeBaseBackupState(): WorkspaceBackupState {
  return {
    papers: [
      {
        metadata: {
          id: 'p-upsc-1',
          title: 'GS Prelims 2024 Mock',
          subject: 'Indian Polity & Governance',
          topic: 'Parliament',
          setNumber: '01',
          targetExam: 'UPSC CSE',
          rollNumber: '0000000001',
          bookletNumber: '0000001',
          durationMinutes: 120,
          positiveMarks: 2,
          negativeMarks: 2 / 3,
          unattendedMarks: 0,
          markingScheme: 'UPSC_GS_I',
          msqScoringPolicy: 'ALL_OR_NOTHING',
          folderId: 'default',
          createdAt: 1_700_000_000_000,
          updatedAt: 1_700_000_005_000,
        },
        questions: [
          makeQuestion(1, 'A'),
          makeQuestion(2, 'B'),
          makeQuestion(3, 'C'),
          makeQuestion(4, 'D'),
        ],
      },
    ],
    folders: [
      {
        id: 'default',
        name: 'My Question Papers',
        color: '#177E89',
        parentId: null,
        createdAt: 1_700_000_000_000,
      },
    ],
    attempts: [],
    activeSessions: {},
    countdowns: [],
    studyNotes: [],
    knowledgeCourses: {},
    vocabDecks: [],
    vocabSrs: {},
    englishVariant: 'IN',
    headwordInbox: [],
    dismissedHeadwords: [],
    wotdStates: {},
    promptPresets: [],
    dictationConfig: DEFAULT_DICTATION_CONFIG,
    studyTodos: [],
    pomodoroConfig: DEFAULT_POMODORO_CONFIG,
    dailyAnalytics: {},
    brainLabStats: EMPTY_BRAIN_LAB_STATS,
    brainLabSettings: DEFAULT_BRAIN_LAB_SETTINGS,
    dismissedTips: [],
    themeMode: 'LIGHT',
    colorPreset: 'MINIMAL',
    fontScaleMode: 'STANDARD_FIXED',
    examMode: 'UPSC_CSE',
    upscProfileState: {
      ...createDefaultUpscProfileState(),
      targetYear: 2027,
      preferredPaper: 'CSAT_PAPER_II',
      resolvedMistakeKeys: ['p-upsc-1:2'],
      bookmarkedQuestionKeys: ['p-upsc-1:1'],
    },
  };
}

test('RationalMath computes exact UPSC GS I (+2, -2/3) and CSAT II (+2.5, -5/6) fractions without drift', () => {
  // 3 wrong answers under GS Paper I: 3 * (-2/3) = exact -2
  const questions = Array.from({ length: 100 }, (_, i) => makeQuestion(i + 1, 'A'));
  const answers: Record<number, string> = {};
  for (let i = 1; i <= 30; i++) answers[i] = 'A'; // +60
  for (let i = 31; i <= 39; i++) answers[i] = 'B'; // -6

  const gsScore = scorePaperExact(questions, answers, 'UPSC_GS_I', 2, 0.66, 0);
  assert.equal(gsScore.netMarks.numerator, 54);
  assert.equal(gsScore.netMarks.denominator, 1);
  assert.equal(gsScore.score, 54);
  assert.equal(gsScore.maxScore, 200);
  assert.equal(gsScore.netMarks.formatExact(), '54');

  // CSAT Paper II: 40 correct (+100), 6 wrong (-5), 34 skipped => exact 95 / 200
  const csatQuestions = Array.from({ length: 80 }, (_, i) => makeQuestion(i + 1, 'C'));
  const csatAnswers: Record<number, string> = {};
  for (let i = 1; i <= 40; i++) csatAnswers[i] = 'C';
  for (let i = 41; i <= 46; i++) csatAnswers[i] = 'D';
  const csatScore = scorePaperExact(csatQuestions, csatAnswers, 'UPSC_CSAT_II', 2.5, 0.83, 0);
  assert.equal(csatScore.netMarks.numerator, 95);
  assert.equal(csatScore.netMarks.denominator, 1);
  assert.equal(csatScore.score, 95);
  assert.equal(csatScore.maxScore, 200);

  // Single wrong CSAT => -5/6 exact
  const singleWrongCsat = scorePaperExact([makeQuestion(1, 'A')], { 1: 'B' }, 'UPSC_CSAT_II', 2.5, 0.83, 0);
  assert.equal(singleWrongCsat.netMarks.numerator, -5);
  assert.equal(singleWrongCsat.netMarks.denominator, 6);
  assert.equal(singleWrongCsat.netMarks.formatExact(), '−5/6');

  // Legacy CUSTOM paper keeps 4 / -1 and exact custom decimal penalties (0.33 -> 33/100, never 1/3)
  const customResolved = resolvePaperMarking('CUSTOM', 4, 1, 0);
  assert.equal(customResolved.positive.numerator, 4);
  assert.equal(customResolved.negative.numerator, 1);
  assert.equal(Fraction.of(4, 6).formatExact(), '2/3');

  const decimalQuestions = Array.from({ length: 20 }, (_, i) => makeQuestion(i + 1, 'A'));
  const decimalAnswers: Record<number, string> = {};
  for (let i = 1; i <= 8; i++) decimalAnswers[i] = 'A';
  for (let i = 9; i <= 15; i++) decimalAnswers[i] = 'B';
  const decimalScore = scorePaperExact(decimalQuestions, decimalAnswers, 'CUSTOM', 1, 0.33, 0.10);
  assert.equal(decimalScore.netMarks.numerator, 519);
  assert.equal(decimalScore.netMarks.denominator, 100);
  assert.equal(decimalScore.score, 5.19);
});

test('StudyDoc signature, MIME validation, configurable limits, title & Zip-Slip path sanitization work strictly', () => {
  const pdfBytes = new TextEncoder().encode('%PDF-1.5\n1 0 obj<<>>endobj\n%%EOF');
  assert.equal(detectAndValidateDocumentSignature(pdfBytes, 'application/pdf').valid, true);
  assert.equal(detectAndValidateDocumentSignature(pdfBytes, 'image/png').valid, false);

  const htmlPayload = new TextEncoder().encode('<html><script>alert(1)</script></html>');
  assert.equal(detectAndValidateDocumentSignature(htmlPayload, 'application/pdf').valid, false);

  const pngBytes = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3, 4]);
  assert.equal(detectAndValidateDocumentSignature(pngBytes, 'image/png').extension, 'png');
  assert.equal(detectAndValidateDocumentSignature(pngBytes, 'application/pdf').valid, false);

  // Larger-than-legacy-32MB header passes signature detection when stream/file size policy permits
  const overLegacy32Mb = new Uint8Array(32 * 1024 * 1024 + 1);
  overLegacy32Mb.set([0x25, 0x50, 0x44, 0x46, 0x2d], 0);
  assert.equal(
    detectAndValidateDocumentSignature(overLegacy32Mb, 'application/pdf', {
      maxBytes: DEFAULT_STANDARD_IMPORT_LIMIT_BYTES,
    }).valid,
    true
  );
  assert.equal(
    detectAndValidateDocumentSignature(overLegacy32Mb, 'application/pdf', {
      maxBytes: 16 * 1024 * 1024,
    }).valid,
    false
  );

  assert.equal(sanitizeDocumentTitle('../../dir/Polity\u0007Notes.pdf'), 'PolityNotes.pdf');
  assert.equal(sanitizeZipEntryPath('../evil.pdf'), null);
  assert.equal(sanitizeZipEntryPath('/etc/passwd'), null);
  assert.equal(sanitizeZipEntryPath('documents\\doc.pdf'), null);
  assert.equal(sanitizeZipEntryPath('C:/evil.pdf'), null);
  assert.equal(sanitizeZipEntryPath('documents/doc-123.pdf'), 'documents/doc-123.pdf');
});

test('zipArchiveHelper enforces Zip-Slip path checks on archive reads', async () => {
  const safeZip = await buildZipArchive([{ name: 'manifest.json', data: '{}' }]);
  const safeRead = await readZipEntries(safeZip);
  assert.equal(safeRead.has('manifest.json'), true);

  // Craft a raw zip with '../escape.txt' by mutating entry header bytes after building
  const maliciousZip = await buildZipArchive([{ name: 'xxx/escape.txt', data: 'bad' }]);
  const copy = new Uint8Array(maliciousZip);
  const decoder = new TextDecoder();
  const text = decoder.decode(copy);
  const idx = text.indexOf('xxx/escape.txt');
  assert.ok(idx >= 0);
  // Overwrite 'xxx' with '../' in both local header and central directory
  for (let i = 0; i < copy.length - 3; i++) {
    if (copy[i] === 0x78 && copy[i + 1] === 0x78 && copy[i + 2] === 0x78 && copy[i + 3] === 0x2f) {
      copy[i] = 0x2e;
      copy[i + 1] = 0x2e;
      copy[i + 2] = 0x2f;
    }
  }
  await assert.rejects(() => readZipEntries(copy), /Unsafe ZIP entry path/);
});

test('StudyDocsIdbStore deduplicates SHA-256 and cascade-deletes annotations & blobs without orphans', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();
  const pdfBytes = new TextEncoder().encode('%PDF-1.4\n% UPSC Polity Sample\n%%EOF');

  const first = await StudyDocsIdbStore.importDocumentBytes({
    bytes: pdfBytes,
    fileName: 'Laxmikanth_Ch1.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 14,
    linkedSubject: 'Indian Polity & Governance',
  });
  assert.equal(first.status, 'IMPORTED');
  if (first.status !== 'IMPORTED') return;

  const dup = await StudyDocsIdbStore.importDocumentBytes({
    bytes: pdfBytes,
    fileName: 'Laxmikanth_Copy.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 14,
  });
  assert.equal(dup.status, 'DUPLICATE');

  await StudyDocsIdbStore.upsertPageAnnotation({
    id: `${first.record.id}:0`,
    documentId: first.record.id,
    pageNumber: 0,
    annotations: {
      highlights: [
        {
          id: 'hl-1',
          kind: 'BOX',
          colorHex: '#FACC15',
          opacity: 0.35,
          rect: { x: 0.1, y: 0.2, width: 0.5, height: 0.04 },
          createdAt: 1000,
        },
      ],
      inkStrokes: [],
      textNotes: [],
      shapes: [],
    },
    masks: [
      {
        id: 'mask-1',
        rect: { x: 0.15, y: 0.4, width: 0.4, height: 0.08 },
        label: 'Article 110',
        colorHex: '#0F172A',
        isRevealed: false,
        createdAt: 1000,
      },
    ],
    updatedAt: 1000,
  });

  assert.equal((await StudyDocsIdbStore.getAnnotationsForDocument(first.record.id)).length, 1);
  assert.equal(await StudyDocsIdbStore.countOrphanAnnotations(), 0);

  await StudyDocsIdbStore.deleteDocumentCascade(first.record.id);
  assert.equal(await StudyDocsIdbStore.getDocumentById(first.record.id), null);
  assert.equal(await StudyDocsIdbStore.getDocumentBlob(first.record.storageRef), null);
  assert.equal((await StudyDocsIdbStore.getAnnotationsForDocument(first.record.id)).length, 0);
  assert.equal(await StudyDocsIdbStore.countOrphanAnnotations(), 0);
});

test('Backup Vault JSON and ZIP round-trip UPSC profile, markingScheme, StudyDocs binaries & annotations', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();
  const pdfBytes = new TextEncoder().encode('%PDF-1.6\n% Spectrum Modern History\n%%EOF');
  const imported = await StudyDocsIdbStore.importDocumentBytes({
    bytes: pdfBytes,
    fileName: 'Modern_History_Timeline.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 22,
    linkedSubject: 'Modern History & National Movement',
  });
  assert.equal(imported.status, 'IMPORTED');
  if (imported.status !== 'IMPORTED') return;

  const ann = {
    id: `${imported.record.id}:2`,
    documentId: imported.record.id,
    pageNumber: 2,
    annotations: {
      highlights: [],
      inkStrokes: [],
      textNotes: [
        {
          id: 'note-1',
          position: { x: 0.25, y: 0.5 },
          text: '1930 Dandi March',
          colorHex: '#F59E0B',
          createdAt: 5000,
        },
      ],
      shapes: [],
    },
    masks: [],
    updatedAt: 5000,
  };

  const state = makeBaseBackupState();
  state.studyDocuments = [imported.record];
  state.studyDocAnnotations = [ann];
  state.studyDocBlobsByRef = { [imported.record.storageRef]: pdfBytes };

  // 1. JSON v5 archive round-trip
  const { rawJson } = buildVaultArchive(state, 'Web Studio');
  const jsonPreview = inspectVaultArchiveText(rawJson, 'upsc_vault.examset.json');
  assert.equal(jsonPreview.checksumVerified, true);
  assert.equal(jsonPreview.manifest.counts.studyDocumentsCount, 1);
  assert.equal(jsonPreview.manifest.counts.documentAnnotationsCount, 1);

  // 2. Android-compatible ZIP archive round-trip (with binary PDF + SHA-256 verification)
  const { bytes: zipBytes, manifest: zipManifest } = await buildAndroidZipVaultArchive(state, 'CrossPlatform Test');
  assert.ok(zipManifest.entryChecksumsSha256[`documents/${imported.record.storageRef}`]);
  const zipPreview = await inspectVaultArchiveBytes(zipBytes, 'cross_platform.examset.zip');
  assert.equal(zipPreview.checksumVerified, true);
  assert.equal(zipPreview.manifest.counts.studyDocumentsCount, 1);
  assert.equal(zipPreview.manifest.counts.documentAnnotationsCount, 1);
  assert.ok(zipPreview.extractedDocBlobs);
  const restoredPdf = zipPreview.extractedDocBlobs?.[imported.record.storageRef];
  assert.ok(restoredPdf);
  assert.equal(await computeSha256Hex(restoredPdf), imported.record.sha256Hash);

  const emptyState: WorkspaceBackupState = {
    ...makeBaseBackupState(),
    papers: [],
    studyDocuments: [],
    studyDocAnnotations: [],
    examMode: 'STANDARD',
    upscProfileState: createDefaultUpscProfileState(),
  };
  const restored = applyVaultRestoreToState(emptyState, zipPreview, 'FULL_REPLACE', state.folders[0]);
  assert.equal(restored.papers[0].metadata.markingScheme, 'UPSC_GS_I');
  assert.equal(restored.examMode, 'UPSC_CSE');
  assert.equal(restored.upscProfileState?.targetYear, 2027);
  assert.deepEqual(restored.upscProfileState?.resolvedMistakeKeys, ['p-upsc-1:2']);
  assert.equal(restored.studyDocuments?.length, 1);
  assert.equal(restored.studyDocAnnotations?.length, 1);
  assert.equal(restored.studyDocAnnotations?.[0].annotations.textNotes[0].text, '1930 Dandi March');
});
