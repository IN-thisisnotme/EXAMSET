import test from 'node:test';
import assert from 'node:assert/strict';
import {
  UNFILED_FILTER,
  listFolders,
  matchesFolderFilter,
  normalizeFolderName,
  planFolderRename,
  sortStudyDocs,
} from '../src/utils/studyDocFolders';
import type { StudyDocumentRecord } from '../src/types/studyDocs';

const doc = (id: string, title: string, subject: string, pages = 10, updatedAt = 1): StudyDocumentRecord =>
  ({ id, title, linkedSubject: subject, pageCount: pages, updatedAt } as unknown as StudyDocumentRecord);

const docs = [
  doc('a', 'Polity Notes', 'Polity', 30, 5),
  doc('b', 'Laxmikant', 'Polity', 80, 9),
  doc('c', 'Geography Atlas', 'Geography', 50, 7),
  doc('d', 'Loose Scan', '', 5, 8),
];

test('listFolders counts and sorts folders, ignoring unfiled documents', () => {
  assert.deepEqual(listFolders(docs), [
    { name: 'Geography', count: 1 },
    { name: 'Polity', count: 2 },
  ]);
});

test('normalizeFolderName collapses whitespace', () => {
  assert.equal(normalizeFolderName('  Indian   Polity '), 'Indian Polity');
});

test('matchesFolderFilter supports ALL, UNFILED and a named folder', () => {
  assert.equal(matchesFolderFilter(docs[3], UNFILED_FILTER), true);
  assert.equal(matchesFolderFilter(docs[0], UNFILED_FILTER), false);
  assert.equal(matchesFolderFilter(docs[0], 'Polity'), true);
  assert.equal(matchesFolderFilter(docs[2], 'Polity'), false);
  assert.equal(matchesFolderFilter(docs[2], 'ALL'), true);
});

test('planFolderRename retags only the folder\'s documents', () => {
  const plan = planFolderRename(docs, 'Polity', 'Indian Polity');
  assert.equal(plan.valid, true);
  assert.deepEqual(plan.ids, ['a', 'b']);
  assert.equal(plan.target, 'Indian Polity');
  assert.equal(plan.mergesIntoExisting, false);
});

test('planFolderRename merges into an existing folder using its spelling', () => {
  const plan = planFolderRename(docs, 'Polity', 'geography');
  assert.equal(plan.valid, true);
  assert.equal(plan.target, 'Geography');
  assert.equal(plan.mergesIntoExisting, true);
});

test('planFolderRename rejects empty or unchanged names', () => {
  assert.equal(planFolderRename(docs, 'Polity', '   ').valid, false);
  assert.equal(planFolderRename(docs, 'Polity', 'Polity').valid, false);
  assert.equal(planFolderRename(docs, 'Missing', 'X').valid, false);
});

test('sortStudyDocs orders by recent, title, folder (unfiled last) and pages', () => {
  assert.deepEqual(sortStudyDocs(docs, 'RECENT').map((d) => d.id), ['b', 'd', 'c', 'a']);
  assert.deepEqual(sortStudyDocs(docs, 'TITLE').map((d) => d.id), ['c', 'b', 'd', 'a']);
  assert.deepEqual(sortStudyDocs(docs, 'FOLDER').map((d) => d.id), ['c', 'b', 'a', 'd']);
  assert.deepEqual(sortStudyDocs(docs, 'PAGES').map((d) => d.id), ['b', 'c', 'a', 'd']);
});
