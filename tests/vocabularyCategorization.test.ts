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

test('compileVocabularyFolderTree tracks direct vs cumulative counts and clamps 3rd-level paths at depth 2', () => {
  const snack = makeEntry('e-snack', 'Snack', 'Noun', 'A1', 'General Food');
  const apple = makeEntry('e-apple', 'Apple', 'Noun', 'A1', 'Fruit');
  const banana = makeEntry('e-banana', 'Banana', 'Noun', 'A1', 'Fruit');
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
    entries: [snack, apple, banana, carrot],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const r0 = ensureFolderPath('English', 'Food & Drink', [])!;
  const r1 = ensureFolderPath('English', 'Food & Drink > Fruits', r0.folders)!;
  const r2 = ensureFolderPath('English', 'Food & Drink > Fruits > Citrus', r1.folders)!;
  const r3 = ensureFolderPath('English', 'Food & Drink > Vegetables', r2.folders)!;
  const folders = r3.folders;

  const foodId = folders.find((f) => f.name === 'Food & Drink')!.id;
  const fruitsId = folders.find((f) => f.name === 'Fruits')!.id;
  const vegId = r3.targetFolder.id;

  // 3rd-level creation clamps cleanly onto depth-1 Fruits without creating a child-of-child folder
  assert.equal(r2.targetFolder.id, fruitsId);
  assert.equal(r2.folders.length, r1.folders.length);

  const links: VocabularyEntryFolderLink[] = [
    { entryId: snack.id, folderId: foodId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: apple.id, folderId: fruitsId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: banana.id, folderId: fruitsId, isPrimary: true, assignedAt: 1_700_000_000_000 },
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

  assert.equal(tree.nodeById.get(foodId)!.directUniqueWords, 1);
  assert.equal(tree.nodeById.get(foodId)!.cumulativeUniqueWords, 4);
  assert.equal(tree.nodeById.get(fruitsId)!.directUniqueWords, 2);
  assert.equal(tree.nodeById.get(fruitsId)!.cumulativeUniqueWords, 2);
  assert.equal(tree.nodeById.get(fruitsId)!.masteredCount, 1);
  assert.equal(tree.nodeById.get(fruitsId)!.dueCount, 1);
  assert.equal(tree.unlinkedUniqueWords, 0);

  const directDeck = compileCustomFolderVocabularyDeck('English', foodId, [deck], folders, links, {}, false);
  assert.deepEqual(
    directDeck.virtualDeck.entries.map((e) => e.word),
    ['Snack']
  );

  const treeDeck = compileCustomFolderVocabularyDeck('English', foodId, [deck], folders, links, {}, true);
  assert.deepEqual(
    treeDeck.virtualDeck.entries.map((e) => e.word),
    ['Apple', 'Banana', 'Carrot', 'Snack']
  );
});

test('resolveFolderPathsPreview folds plurals, clamps 3rd-level paths, and truncates prompt context above 100 folders', () => {
  const initial = ensureFolderPath('English', 'Food & Drink > Fruits', [])!;
  const resolved = VocabularyCategorizationEngine.resolveFolderPathsPreview(
    ['Food & Drink > Fruit', 'Misc', 'Food & Drink > Fruits > Berries', 'Food & Drink > Vegetables'],
    'English',
    initial.folders
  );

  // "Food & Drink > Fruits > Berries" clamps onto existing "Food & Drink > Fruits" (deduped)
  assert.equal(resolved.length, 2);
  assert.equal(resolved[0].willCreateNew, false);
  assert.equal(resolved[0].displayPath, 'Food & Drink > Fruits');
  assert.equal(resolved[1].willCreateNew, true);
  assert.equal(resolved[1].displayPath, 'Food & Drink > Vegetables');

  let manyFolders: VocabularyFolder[] = [];
  for (let i = 1; i <= 115; i++) {
    manyFolders = ensureFolderPath(
      'English',
      `Domain${Math.floor(i / 10)} > Topic${i}`,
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

test('subcategorization auto-prepends parent breadcrumb, turns 3rd-level segments into tags, and blocks depth-1 nesting', () => {
  const orange = makeEntry('e-orange', 'Orange');
  const carrot = makeEntry('e-carrot', 'Carrot');
  const snack = makeEntry('e-snack', 'Snack');
  const deck: VocabularyDeck = {
    id: 'deck-food',
    title: 'A1 Food',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'Food',
    entries: [orange, carrot, snack],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };

  const ensured = ensureFolderPath('English', 'Food & Drink', [])!;
  const foodFolderId = ensured.targetFolder.id;
  const links: VocabularyEntryFolderLink[] = [
    { entryId: orange.id, folderId: foodFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: carrot.id, folderId: foodFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
    { entryId: snack.id, folderId: foodFolderId, isPrimary: true, assignedAt: 1_700_000_000_000 },
  ];

  const subBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
    'English',
    foodFolderId,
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
  assert.ok(subPrompt.includes('Food & Drink >'));

  const parsed = VocabularyCategorizationEngine.parseCategorizationResponse(
    JSON.stringify({
      items: [
        { entryId: orange.id, word: 'Orange', status: 'CATEGORIZED', folderPaths: ['Fruits'], categoryLabel: 'Fruit' },
        { entryId: carrot.id, word: 'Carrot', status: 'CATEGORIZED', folderPaths: ['Food & Drink > Vegetables > Root Veg'], categoryLabel: 'Vegetable' },
        { entryId: snack.id, word: 'Snack', status: 'CATEGORIZED', folderPaths: ['Food & Drink'], categoryLabel: 'Snack' },
      ],
    }),
    subBatch.batchEntries,
    'English',
    ensured.folders,
    [],
    subBatch.parentNode
  );
  assert.equal(parsed.categorizedItems[0].resolvedPaths[0].displayPath, 'Food & Drink > Fruits');
  assert.equal(parsed.categorizedItems[1].resolvedPaths[0].displayPath, 'Food & Drink > Vegetables');
  assert.ok(parsed.categorizedItems[1].tags.includes('Root Veg'));

  const applied = VocabularyCategorizationEngine.applyCategorizationPlan({
    language: 'English',
    decks: [deck],
    folders: ensured.folders,
    links,
    exclusions: [],
    acceptedAssignments: parsed.categorizedItems,
    acceptedDiscards: [],
    subcategorizeParentFolderId: foodFolderId,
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
  const foodAfter = treeAfter.nodeById.get(foodFolderId)!;
  assert.equal(foodAfter.directUniqueWords, 1);
  assert.equal(foodAfter.directEntryIds.has(snack.id), true);
  assert.equal(foodAfter.cumulativeUniqueWords, 3);
  assert.equal(foodAfter.childCount, 2);

  // Depth-1 child folder cannot be sub-categorized further (no child-of-child)
  const fruitsFolderId = applied.updatedFolders.find((f) => f.name === 'Fruits')!.id;
  const blockedChildBatch = VocabularyCategorizationEngine.buildSubcategorizationBatch(
    'English',
    fruitsFolderId,
    applied.updatedDecks,
    applied.updatedFolders,
    applied.updatedLinks,
    25
  );
  assert.equal(blockedChildBatch, null);
});

test('migrateSubChildFoldersToTags flattens legacy depth >= 2 folders into depth-1 ancestor and preserves tags', () => {
  const lemon = { ...makeEntry('e-lemon', 'Lemon', 'Noun', 'A1', 'Citrus'), folderIds: ['f-meyer'] };
  const deck: VocabularyDeck = {
    id: 'deck-legacy',
    title: 'A1 Legacy',
    language: 'English',
    languageVariant: 'UK',
    translationLanguage: '',
    levelCode: 'A1',
    customLevelLabel: '',
    domain: 'General',
    entries: [lemon],
    createdAt: 1_700_000_000_000,
    updatedAt: 1_700_000_000_000,
  };
  const legacyFolders: VocabularyFolder[] = [
    { id: 'f-food', language: 'English', parentId: null, name: 'Food & Drink', canonicalPathKey: 'food & drink', createdAt: 1_700_000_000_000, updatedAt: 1_700_000_000_000 },
    { id: 'f-fruits', language: 'English', parentId: 'f-food', name: 'Fruits', canonicalPathKey: 'food & drink > fruit', createdAt: 1_700_000_000_000, updatedAt: 1_700_000_000_000 },
    { id: 'f-citrus', language: 'English', parentId: 'f-fruits', name: 'Citrus', canonicalPathKey: 'food & drink > fruit > citru', createdAt: 1_700_000_000_000, updatedAt: 1_700_000_000_000 },
    { id: 'f-meyer', language: 'English', parentId: 'f-citrus', name: 'Meyer Lemon', canonicalPathKey: 'food & drink > fruit > citru > meyer lemon', createdAt: 1_700_000_000_000, updatedAt: 1_700_000_000_000 },
  ];
  const legacyLinks: VocabularyEntryFolderLink[] = [
    { entryId: lemon.id, folderId: 'f-meyer', isPrimary: true, folderNote: 'Sour yellow fruit', assignedAt: 1_700_000_000_000 },
  ];

  const outcome = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
    decks: [deck],
    folders: legacyFolders,
    links: legacyLinks,
    nowMillis: 1_700_009_000_000,
  });

  assert.equal(outcome.consolidatedFoldersCount, 2);
  assert.deepEqual(
    outcome.updatedFolders.map((f) => f.id),
    ['f-food', 'f-fruits']
  );
  assert.equal(outcome.updatedLinks.length, 1);
  assert.equal(outcome.updatedLinks[0].folderId, 'f-fruits');
  assert.equal(outcome.updatedLinks[0].folderNote, 'Sour yellow fruit');
  const migratedEntry = outcome.updatedDecks[0].entries[0];
  assert.deepEqual(migratedEntry.folderIds, ['f-fruits']);
  assert.deepEqual(extractVocabTags(migratedEntry.glossaryDetails), ['Citrus', 'Meyer Lemon']);

  // Idempotent second run produces zero changes
  const secondRun = VocabularyCategorizationEngine.migrateSubChildFoldersToTags({
    decks: outcome.updatedDecks,
    folders: outcome.updatedFolders,
    links: outcome.updatedLinks,
  });
  assert.equal(secondRun.consolidatedFoldersCount, 0);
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

