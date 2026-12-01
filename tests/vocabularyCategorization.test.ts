import test from 'node:test';
import assert from 'node:assert/strict';

import {
  DEFAULT_BRAIN_LAB_SETTINGS,
  DEFAULT_POMODORO_CONFIG,
  EMPTY_BRAIN_LAB_STATS,
} from '../src/types/phase5';
import {
  DEFAULT_DICTATION_CONFIG,
  type VocabularyCategorizationExclusion,
  type VocabularyDeck,
  type VocabularyEntry,
  type VocabularyEntryFolderLink,
  type VocabularyFolder,
} from '../src/types/phase4';
import { VocabularyCategorizationEngine } from '../src/utils/vocabularyCategorizationEngine';
import {
  compileCustomFolderVocabularyDeck,
  compileVocabularyFolderTree,
  ensureFolderPath,
} from '../src/utils/vocabularyFolderTree';
import {
  addVocabTags,
  extractVocabTags,
  MIN_SUBFOLDER_WORDS_THRESHOLD,
  normalizeVocabTag,
  removeVocabTag,
} from '../src/utils/vocabularyFolderUtils';
import {
  applyVaultRestoreToState,
  buildAndroidZipVaultArchive,
  buildVaultArchive,
  inspectVaultArchiveBytes,
  inspectVaultArchiveText,
  type WorkspaceBackupState,
} from '../src/utils/vaultArchiveEngine';

function makeEntry(
  id: string,
  word: string,
  partOfSpeech = 'Noun',
  levelCode: VocabularyDeck['levelCode'] = 'A1',
  categoryLabel = '',
  domain = ''
): VocabularyEntry {
  return {
    id,
    word,
    pronunciation: '',
    partOfSpeech,
    levelCode,
    customLevelLabel: '',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    meaning: `Definition of ${word}`,
    translation: '',
    examples: [],
    synonyms: [],
    antonyms: [],
    collocations: [],
    usageNote: '',
    isBookmarked: false,
    ...(categoryLabel || domain
      ? {
          glossaryDetails: {
            ...(categoryLabel ? { categoryLabel } : {}),
            ...(domain ? { domain } : {}),
          },
        }
      : {}),
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };
}

function makeWorkspace(
  vocabDecks: VocabularyDeck[],
  vocabFolders: VocabularyFolder[] = [],
  vocabEntryFolderLinks: VocabularyEntryFolderLink[] = [],
  vocabCategorizationExclusions: VocabularyCategorizationExclusion[] = []
): WorkspaceBackupState {
  return {
    papers: [],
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
    vocabDecks,
    vocabFolders,
    vocabEntryFolderLinks,
    vocabCategorizationExclusions,
    vocabSrs: {},
    englishVariant: 'UK',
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
    colorPreset: 'NORDIC_SLATE',
    fontScaleMode: 'STANDARD_FIXED',
  };
}

test('compileVocabularyFolderTree tracks direct vs cumulative counts and direct/tree decks', () => {
  const apple = makeEntry('e-apple', 'Apple', 'Noun', 'A1', 'Fruit');
  const banana = makeEntry('e-banana', 'Banana', 'Noun', 'A1', 'Fruit');
  const lemon = makeEntry('e-lemon', 'Lemon', 'Noun', 'A1', 'Citrus Fruit');
  const carrot = makeEntry('e-carrot', 'Carrot', 'Noun', 'A1', 'Vegetable');

  const deck: VocabularyDeck = {
    id: 'deck-a1',
    title: 'A1 Core',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries: [apple, banana, lemon, carrot],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const r1 = ensureFolderPath('English', 'Food & Drink > Fruits', [])!;
  const r2 = ensureFolderPath('English', 'Food & Drink > Fruits > Citrus', r1.folders)!;
  const r3 = ensureFolderPath('English', 'Food & Drink > Vegetables', r2.folders)!;
  const folders = r3.folders;

  const foodId = folders.find((f) => f.name === 'Food & Drink')!.id;
  const fruitsId = folders.find((f) => f.name === 'Fruits')!.id;
  const citrusId = r2.targetFolder.id;
  const vegId = r3.targetFolder.id;

  const links: VocabularyEntryFolderLink[] = [
    { entryId: apple.id, folderId: fruitsId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: banana.id, folderId: fruitsId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: lemon.id, folderId: citrusId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: carrot.id, folderId: vegId, isPrimary: true, assignedAt: 1_700_000_000_000 },
  ];

  const tree = compileVocabularyFolderTree(
    'English',
    [deck],
    folders,
    links,
    {
      'deck-a1': {
        [apple.id]: {
          blockIndex: 0,
          repetitions: 4,
          easeFactor: 2.6,
          intervalDays: 30,
          dueAtMillis: 9_999_999_999_999,
          lastReviewedAtMillis: 1_700_000_000_000,
          lapses: 0,
          lastRating: 'EASY',
          reviewCount: 4,
          correctCount: 4,
        },
      },
    },
    1_700_000_500_000
  );

  assert.equal(tree.nodeById.get(foodId)!.directUniqueWords, 0);
  assert.equal(tree.nodeById.get(foodId)!.cumulativeUniqueWords, 4);
  assert.equal(tree.nodeById.get(fruitsId)!.directUniqueWords, 2);
  assert.equal(tree.nodeById.get(fruitsId)!.cumulativeUniqueWords, 3);
  assert.equal(tree.nodeById.get(fruitsId)!.masteredCount, 1);
  assert.equal(tree.nodeById.get(fruitsId)!.dueCount, 2);
  assert.equal(tree.unlinkedUniqueWords, 0);

  const directDeck = compileCustomFolderVocabularyDeck('English', fruitsId, [deck], folders, links, {}, false);
  assert.deepEqual(
    directDeck.virtualDeck.entries.map((e) => e.word),
    ['Apple', 'Banana']
  );

  const treeDeck = compileCustomFolderVocabularyDeck('English', fruitsId, [deck], folders, links, {}, true);
  assert.deepEqual(
    treeDeck.virtualDeck.entries.map((e) => e.word),
    ['Apple', 'Banana', 'Lemon']
  );
});

test('resolveFolderPathsPreview folds plurals and truncates prompt context above 100 folders', () => {
  const initial = ensureFolderPath('English', 'Food & Drink > Fruits', [])!;
  const resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
    ['Food & Drink > Fruit', 'Misc', 'Food & Drink > Fruits > Berries'],
    'English',
    initial.folders
  );

  assert.equal(resolved.length, 2);
  assert.equal(resolved[0].willCreateNew, false);
  assert.equal(resolved[0].displayPath, 'Food & Drink > Fruits');
  assert.equal(resolved[1].willCreateNew, true);
  assert.equal(resolved[1].displayPath, 'Food & Drink > Fruits > Berries');

  let manyFolders: VocabularyFolder[] = [];
  for (let i = 1; i <= 115; i++) {
    manyFolders = ensureFolderPath(
      'English',
      `Domain${Math.floor(i / 10)} > Topic${Math.floor(i / 4)} > Leaf${i}`,
      manyFolders
    )!.folders;
  }
  const tree = compileVocabularyFolderTree('English', [], manyFolders, [], {});
  const prompt = VocabularyCategorizationEngine.buildCategorizationPrompt(
    'English',
    [makeEntry('e1', 'Mango')],
    tree.allNodesOrdered
  );
  assert.match(prompt, /priority branches out of \d+ total folders/);
});

test('parseCategorizationResponse matches multi-signal IDs/keys and salvages truncated JSON', () => {
  const e1 = makeEntry('id-1', 'Apple');
  const e2 = makeEntry('id-2', 'Café');
  const e3 = makeEntry('id-3', 'Psycho-pathic', 'Adjective');
  const e4 = makeEntry('id-4', 'Mango');
  const e5 = makeEntry('id-5', 'Although', 'Conjunction');
  const batch = [e1, e2, e3, e4, e5];
  const existing = ensureFolderPath('English', 'Food & Drink > Fruits', [])!.folders;

  const truncatedRaw = `
    \`\`\`json
    {"items":[
      {"index":1,"entryId":"id-1","word":"Apple","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruit"],"categoryLabel":"Fruit","domain":"Food"},
      {"entryId":"wrong-id","word":"cafe","status":"CATEGORIZED","folderPaths":["Food & Drink > Places"],"categoryLabel":"Venue"},
      {"word":"psychopathic","status":"CATEGORIZED","folderPaths":["Psychology > Traits"],"categoryLabel":"Trait"},
      {"index":4,"entryId":"stale-id","word":"Mango","status":"CATEGORIZED","folderPaths":["Food & Drink > Fruits"]},
      {"index":5,"entryId":"id-5","word":"Although","status":"UNCATEGORIZABLE","folderPaths":[
  `;

  const preview = VocabularyCategorizationEngine.parseCategorizationResponse(
    truncatedRaw,
    batch,
    'English',
    existing
  );

  assert.equal(preview.wasTruncatedSalvage, true);
  assert.equal(preview.totalRawObjectsParsed, 4);
  assert.deepEqual(
    preview.categorizedItems.map((i) => i.entry.id),
    ['id-1', 'id-2', 'id-3', 'id-4']
  );
  assert.equal(preview.categorizedItems[0].matchSource, 'entryId');
  assert.equal(preview.categorizedItems[0].resolvedPaths[0].willCreateNew, false);
  assert.equal(preview.categorizedItems[0].resolvedPaths[0].displayPath, 'Food & Drink > Fruits');
  assert.equal(preview.categorizedItems[1].matchSource, 'wordKey');
  assert.equal(preview.categorizedItems[2].matchSource, 'canonicalSpelling');
  assert.equal(preview.categorizedItems[3].matchSource, 'index');
  assert.deepEqual(
    preview.missingBatchEntries.map((e) => e.id),
    ['id-5']
  );
});

test('discard exclusion lock skips future batches unless explicit recheck IDs unlock it', () => {
  const apple = makeEntry('e-apple', 'Apple');
  const although = makeEntry('e-although', 'Although', 'Conjunction');
  const mango = makeEntry('e-mango', 'Mango');
  const deck: VocabularyDeck = {
    id: 'deck-1',
    title: 'A1 Core',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries: [apple, although, mango],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const batch1 = VocabularyCategorizationEngine.buildCategorizationBatch(
    'English',
    [deck],
    [],
    [],
    [],
    25
  );
  assert.equal(batch1.batchEntries.length, 3);

  const parsed1 = VocabularyCategorizationEngine.parseCategorizationResponse(
    JSON.stringify({
      items: [
        {
          entryId: apple.id,
          word: 'Apple',
          status: 'CATEGORIZED',
          folderPaths: ['Food & Drink > Fruits'],
          categoryLabel: 'Fruit',
        },
        {
          entryId: although.id,
          word: 'Although',
          status: 'UNCATEGORIZABLE',
          folderPaths: [],
          reason: 'Grammatical conjunction',
        },
      ],
    }),
    batch1.batchEntries,
    'English',
    []
  );

  const applied1 = VocabularyCategorizationEngine.applyCategorizationPlan({
    language: 'English',
    decks: [deck],
    folders: [],
    links: [],
    exclusions: [],
    acceptedAssignments: parsed1.categorizedItems,
    acceptedDiscards: parsed1.discardedItems,
    nowMillis: 1_700_001_000_000,
  });

  // Discarded word stays inside original CEFR deck untouched
  assert.equal(applied1.updatedDecks[0].entries.length, 3);
  assert.equal(applied1.updatedExclusions.length, 1);
  assert.equal(applied1.updatedExclusions[0].recheckCount, 0);

  // Skipped in next batch
  const batch2 = VocabularyCategorizationEngine.buildCategorizationBatch(
    'English',
    applied1.updatedDecks,
    applied1.updatedFolders,
    applied1.updatedLinks,
    applied1.updatedExclusions,
    25
  );
  assert.deepEqual(
    batch2.batchEntries.map((e) => e.id),
    [mango.id]
  );
  assert.equal(batch2.skippedExcludedCount, 1);

  // Unlocked via explicit recheck approval
  const approved = new Set([although.id]);
  const batch3 = VocabularyCategorizationEngine.buildCategorizationBatch(
    'English',
    applied1.updatedDecks,
    applied1.updatedFolders,
    applied1.updatedLinks,
    applied1.updatedExclusions,
    25,
    approved
  );
  assert.deepEqual(
    batch3.batchEntries.map((e) => e.id),
    [although.id, mango.id]
  );

  const reParsed = VocabularyCategorizationEngine.parseCategorizationResponse(
    JSON.stringify({
      items: [
        {
          entryId: although.id,
          word: 'Although',
          status: 'UNCATEGORIZABLE',
          folderPaths: [],
          reason: 'Still grammatical',
        },
      ],
    }),
    batch3.batchEntries,
    'English',
    applied1.updatedFolders,
    applied1.updatedExclusions
  );

  const reApplied = VocabularyCategorizationEngine.applyCategorizationPlan({
    language: 'English',
    decks: applied1.updatedDecks,
    folders: applied1.updatedFolders,
    links: applied1.updatedLinks,
    exclusions: applied1.updatedExclusions,
    acceptedAssignments: [],
    acceptedDiscards: reParsed.discardedItems,
    recheckApprovedEntryIds: approved,
    nowMillis: 1_700_002_000_000,
  });
  assert.equal(reApplied.updatedExclusions[0].recheckCount, 1);
});

test('subcategorization auto-prepends parent breadcrumb and unlinks direct parent links', () => {
  const orange = makeEntry('e-orange', 'Orange');
  const strawberry = makeEntry('e-strawberry', 'Strawberry');
  const apple = makeEntry('e-apple', 'Apple');
  const deck: VocabularyDeck = {
    id: 'deck-fruits',
    title: 'A1 Fruits',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'Food',
    entries: [orange, strawberry, apple],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const ensured = ensureFolderPath('English', 'Food & Drink > Fruits', [])!;
  const fruitsFolderId = ensured.targetFolder.id;
  const links: VocabularyEntryFolderLink[] = [
    { entryId: orange.id, folderId: fruitsFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: strawberry.id, folderId: fruitsFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: apple.id, folderId: fruitsFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
  ];

  const subBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
    'English',
    fruitsFolderId,
    [deck],
    ensured.folders,
    links,
    25
  )!;
  assert.equal(subBatch.batchEntries.length, 3);

  const subPrompt = VocabularyCategorizationEngine.buildSubcategorizationPrompt(
    'English',
    subBatch.parentNode,
    subBatch.existingChildFolders,
    subBatch.batchEntries
  );
  assert.ok(subPrompt.includes('Food & Drink > Fruits >'));

  const parsed = VocabularyCategorizationEngine.parseCategorizationResponse(
    JSON.stringify({
      items: [
        { entryId: orange.id, word: 'Orange', status: 'CATEGORIZED', folderPaths: ['Citrus'], categoryLabel: 'Citrus Fruit' },
        { entryId: strawberry.id, word: 'Strawberry', status: 'CATEGORIZED', folderPaths: ['Food & Drink > Fruits > Berries'], categoryLabel: 'Berry' },
        { entryId: apple.id, word: 'Apple', status: 'CATEGORIZED', folderPaths: ['Food & Drink > Fruits'], categoryLabel: 'Pome Fruit' },
      ],
    }),
    subBatch.batchEntries,
    'English',
    ensured.folders,
    [],
    subBatch.parentNode
  );
  assert.equal(parsed.categorizedItems[0].resolvedPaths[0].displayPath, 'Food & Drink > Fruits > Citrus');

  const applied = VocabularyCategorizationEngine.applyCategorizationPlan({
    language: 'English',
    decks: [deck],
    folders: ensured.folders,
    links,
    exclusions: [],
    acceptedAssignments: parsed.categorizedItems,
    acceptedDiscards: [],
    subcategorizeParentFolderId: fruitsFolderId,
    nowMillis: 1_700_005_000_000,
  });

  assert.equal(applied.movedFromParentCount, 2);
  const treeAfter = compileVocabularyFolderTree(
    'English',
    applied.updatedDecks,
    applied.updatedFolders,
    applied.updatedLinks,
    {}
  );
  const fruitsAfter = treeAfter.nodeById.get(fruitsFolderId)!;
  assert.equal(fruitsAfter.directUniqueWords, 1);
  assert.equal(fruitsAfter.directEntryIds.has(apple.id), true);
  assert.equal(fruitsAfter.cumulativeUniqueWords, 3);
  assert.equal(fruitsAfter.childCount, 2);
});

test('Web v5 vault JSON and Android ZIP vault preserve vocabFolders, links, and exclusions', async () => {
  const apple = makeEntry('e-apple', 'Apple', 'Noun', 'A1', 'Fruit');
  const whereas = makeEntry('e-whereas', 'Whereas', 'Conjunction', 'B2');
  const deck: VocabularyDeck = {
    id: 'deck-vault',
    title: 'Vault Deck',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries: [apple, whereas],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };
  const ensured = ensureFolderPath('English', 'Food & Drink > Fruits', [])!;
  const links: VocabularyEntryFolderLink[] = [
    { entryId: apple.id, folderId: ensured.targetFolder.id, isPrimary: true, assignedAt: 1_700_000_000_000 },
  ];
  const exclusions: VocabularyCategorizationExclusion[] = [
    {
      id: 'ex-1',
      entryId: whereas.id,
      language: 'English',
      wordKey: 'whereas',
      word: 'Whereas',
      reason: 'Grammatical conjunction',
      discardedAt: 1_700_000_123_000,
      recheckCount: 2,
    },
  ];

  const workspace = makeWorkspace([deck], ensured.folders, links, exclusions);

  // 1. Web v5 JSON vault round-trip
  const { rawJson } = buildVaultArchive(workspace, 'Web Test', 1_700_010_000_000);
  const jsonPreview = inspectVaultArchiveText(rawJson, 'vault.examset.json');
  assert.equal(jsonPreview.checksumVerified, true);

  const emptyWorkspace = makeWorkspace([], [], [], []);
  const restoredJson = applyVaultRestoreToState(
    emptyWorkspace,
    jsonPreview,
    'FULL_REPLACE',
    emptyWorkspace.folders[0]
  );
  assert.equal(restoredJson.vocabFolders?.length, 2);
  assert.equal(restoredJson.vocabEntryFolderLinks?.length, 1);
  assert.equal(restoredJson.vocabCategorizationExclusions?.length, 1);
  assert.equal(restoredJson.vocabCategorizationExclusions?.[0].recheckCount, 2);

  // 2. Android ZIP vault round-trip via androidZipVaultBridge
  const { bytes } = await buildAndroidZipVaultArchive(workspace, 'Web Bridge Test', 1_700_010_000_000);
  const zipPreview = await inspectVaultArchiveBytes(bytes, 'bridge.examset.zip');
  assert.equal(zipPreview.checksumVerified, true);

  const restoredZip = applyVaultRestoreToState(
    emptyWorkspace,
    zipPreview,
    'FULL_REPLACE',
    emptyWorkspace.folders[0]
  );
  assert.equal(restoredZip.vocabFolders?.length, 2);
  assert.equal(restoredZip.vocabEntryFolderLinks?.length, 1);
  assert.equal(restoredZip.vocabCategorizationExclusions?.length, 1);
  assert.equal(restoredZip.vocabCategorizationExclusions?.[0].wordKey, 'whereas');
  assert.equal(restoredZip.vocabCategorizationExclusions?.[0].recheckCount, 2);
});

test('vocab tag helpers normalize, deduplicate, and remove case-insensitively', () => {
  assert.equal(normalizeVocabTag('  #Formal   Register '), 'Formal Register');
  const g1 = addVocabTags(undefined, ['#Formal', 'formal', 'Editorial', 'academic']);
  assert.deepEqual(extractVocabTags(g1), ['Formal', 'Editorial', 'academic']);
  const g2 = addVocabTags(g1, ['ACADEMIC', 'literary']);
  assert.deepEqual(extractVocabTags(g2), ['Formal', 'Editorial', 'academic', 'literary']);
  const g3 = removeVocabTag(g2, '#editorial');
  assert.deepEqual(extractVocabTags(g3), ['Formal', 'academic', 'literary']);
});

test('categorization engine parses tags, attaches them, and consolidates micro-folders under 10 words', () => {
  assert.equal(MIN_SUBFOLDER_WORDS_THRESHOLD, 10);

  // Build 12 words in A1 deck: 10 in Communication > General (>=10 kept), 2 in Communication > Manner of Speaking (<10 consolidated),
  // plus 1 in depth-0 small root RootTiny (depth 0 must remain untouched)
  const keptWords = Array.from({ length: 10 }, (_, idx) =>
    makeEntry(`e-keep-${idx}`, `SpeechWord${idx}`, 'Noun', 'A1')
  );
  const whisper = makeEntry('e-whisper', 'Whisper', 'Verb', 'A1');
  const murmur = makeEntry('e-murmur', 'Murmur', 'Verb', 'A1');
  const tinyRootWord = makeEntry('e-tiny-root', 'Solitude', 'Noun', 'B2');

  const deck: VocabularyDeck = {
    id: 'deck-consolidate',
    title: 'A1 Communication',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries: [...keptWords, whisper, murmur, tinyRootWord],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  // Parse & apply tags on Whisper and Murmur into Communication > Manner of Speaking
  const prompt = VocabularyCategorizationEngine.buildCategorizationPrompt(
    'English',
    [whisper, murmur],
    []
  );
  assert.match(prompt, /max 2 levels/i);
  assert.match(prompt, /fewer than 10 words/i);
  assert.match(prompt, /"tags"/);

  const parsed = VocabularyCategorizationEngine.parseCategorizationResponse(
    JSON.stringify({
      items: [
        {
          entryId: whisper.id,
          word: 'Whisper',
          status: 'CATEGORIZED',
          folderPaths: ['Communication > Manner of Speaking'],
          categoryLabel: 'Soft Speech',
          tags: ['#soft-speech', 'Literary', 'literary'],
        },
        {
          entryId: murmur.id,
          word: 'Murmur',
          status: 'CATEGORIZED',
          folderPaths: ['Communication > Manner of Speaking'],
          tags: ['poetic'],
        },
      ],
    }),
    [whisper, murmur],
    'English',
    []
  );
  assert.deepEqual(parsed.categorizedItems[0].tags, ['soft-speech', 'Literary']);

  const rKept = ensureFolderPath('English', 'Communication > Rhetoric & Debate', [])!;
  const rRootTiny = ensureFolderPath('English', 'Solitary States', rKept.folders)!;

  const applied = VocabularyCategorizationEngine.applyCategorizationPlan({
    language: 'English',
    decks: [deck],
    folders: rRootTiny.folders,
    links: [
      ...keptWords.map((w) => ({
        entryId: w.id,
        folderId: rKept.targetFolder.id,
        isPrimary: true,
        assignedAt: 1_700_000_000_000,
      })),
      {
        entryId: tinyRootWord.id,
        folderId: rRootTiny.targetFolder.id,
        isPrimary: true,
        assignedAt: 1_700_000_000_000,
      },
    ],
    exclusions: [],
    acceptedAssignments: parsed.categorizedItems,
    acceptedDiscards: [],
    nowMillis: 1_700_010_000_000,
  });

  assert.equal(applied.tagsAttachedCount, 3);
  const appliedWhisper = applied.updatedDecks[0].entries.find((e) => e.id === whisper.id)!;
  assert.deepEqual(extractVocabTags(appliedWhisper.glossaryDetails), ['soft-speech', 'Literary']);

  const preview = VocabularyCategorizationEngine.previewMicroFolderConsolidation(
    'English',
    applied.updatedDecks,
    applied.updatedFolders,
    applied.updatedLinks
  );
  // Only "Manner of Speaking" (depth 1, 2 words < 10) should be consolidated; "Rhetoric & Debate" has 10 words, "Solitary States" is depth 0
  assert.equal(preview.totalFoldersToConsolidate, 1);
  assert.equal(preview.items[0].folderName, 'Manner of Speaking');
  assert.equal(preview.items[0].targetAncestorDisplay, 'Communication');
  assert.equal(preview.items[0].tagName, 'Manner of Speaking');

  const outcome = VocabularyCategorizationEngine.consolidateMicroFoldersToTags({
    language: 'English',
    decks: applied.updatedDecks,
    folders: applied.updatedFolders,
    links: applied.updatedLinks,
    nowMillis: 1_700_020_000_000,
  });

  assert.equal(outcome.consolidatedFoldersCount, 1);
  assert.equal(outcome.taggedEntriesCount, 2);
  // All 13 original words stay inside the deck untouched
  assert.equal(outcome.updatedDecks[0].entries.length, 13);

  const commRoot = outcome.updatedFolders.find(
    (f) => f.name === 'Communication' && f.parentFolderId === null
  )!;
  assert.ok(commRoot);
  assert.equal(
    outcome.updatedFolders.some((f) => f.name === 'Manner of Speaking'),
    false
  );
  assert.equal(
    outcome.updatedFolders.some((f) => f.name === 'Rhetoric & Debate'),
    true
  );
  assert.equal(
    outcome.updatedFolders.some((f) => f.name === 'Solitary States'),
    true
  );

  // Whisper is now linked to Communication root AND retains existing tags + new #Manner of Speaking tag
  assert.equal(
    outcome.updatedLinks.some((l) => l.entryId === whisper.id && l.folderId === commRoot.id),
    true
  );
  const consolidatedWhisper = outcome.updatedDecks[0].entries.find((e) => e.id === whisper.id)!;
  assert.deepEqual(extractVocabTags(consolidatedWhisper.glossaryDetails), [
    'soft-speech',
    'Literary',
    'Manner of Speaking',
  ]);
});

