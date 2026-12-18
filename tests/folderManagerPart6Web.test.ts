import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

function readProjectFile(relPath: string): string {
  return fs.readFileSync(path.resolve(process.cwd(), relPath), 'utf8');
}

/** Strip /* ... *\/ and // comments so [DEPRECATED] notes never satisfy or break assertions. */
function stripComments(src: string): string {
  return src.replace(/\{\/\*[\s\S]*?\*\/\}/g, '').replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '');
}

test('Chunk 4B-2e Part 6 (Web): FolderManagerTab no longer uses window.confirm, the native move select, or the inline create bar', () => {
  const src = stripComments(readProjectFile('src/components/tabs/FolderManagerTab.tsx'));
  assert.equal(/window\.confirm\(/.test(src), false);
  // The category filter <select> is intentionally untouched; only the move-target select is retired.
  assert.equal(/Move to: \{f\.name\}/.test(src), false);
  assert.equal(/moveTargetFolderId/.test(src), false);
  assert.equal(/handleCreateSubfolder\s*=\s*\(e:\s*React\.FormEvent/.test(src), false);
  assert.match(src, /<CreateFolderSheet/);
  assert.match(src, /<MoveToFolderSheet/);
  assert.equal((src.match(/<IosConfirmAlert/g) ?? []).length, 2);
});

test('Chunk 4B-2e Part 6 (Web): Back handler closes sheets and alerts before navigating folders', () => {
  const src = readProjectFile('src/components/tabs/FolderManagerTab.tsx');
  const handler = src.slice(src.indexOf('registerBackHandler(() => {'));
  const order = ['folderPendingDelete', 'isBulkDeleteConfirmOpen', 'isMoveSheetOpen', 'isCreatingFolder', 'searchQuery.trim()'].map(
    (needle) => handler.indexOf(needle)
  );
  assert.ok(order.every((i) => i >= 0));
  assert.deepEqual([...order].sort((a, b) => a - b), order);
});

test('Chunk 4B-2e Part 6 (Web): folder sheets use iOS primitives, >=44px targets and a11y roles', () => {
  const src = readProjectFile('src/components/tabs/FolderManagerSheets.tsx');
  assert.match(src, /from '\.\.\/IosPrimitives'/);
  for (const testId of ['folder-create-sheet', 'folder-move-sheet']) assert.ok(src.includes(testId), testId);
  assert.match(src, /role="alertdialog"/);
  assert.match(src, /aria-modal="true"/);
  assert.match(src, /role="radiogroup"/);
  assert.match(src, /w-11 h-11/);
  assert.match(src, /e\.key === 'Escape'/);
  assert.match(src, /createPortal/);
  assert.match(src, /colors\.red/);
});

test('Chunk 4B-2e Part 6 (Web): Create sheet ignores blank names and always trims', () => {
  const src = readProjectFile('src/components/tabs/FolderManagerSheets.tsx');
  assert.match(src, /const trimmed = name\.trim\(\)/);
  assert.match(src, /if \(!canCreate\) return;/);
  assert.match(src, /disabled=\{!canCreate\}/);
  const tab = readProjectFile('src/components/tabs/FolderManagerTab.tsx');
  assert.match(tab, /onCreateFolder\(name\.trim\(\), color, activeFolderId\)/);
});

test('Chunk 4B-2e Part 6 (Web): collapsed HUD stays icon-only with >=44px targets (audit, unchanged)', () => {
  const src = readProjectFile('src/components/pdfstudio/PdfStudioCollapsedCornerHud.tsx');
  const buttons = src.match(/<button\b[\s\S]*?<\/button>/g) ?? [];
  assert.ok(buttons.length >= 6);
  for (const b of buttons) {
    assert.match(b, /aria-label=/);
    assert.match(b, /w-11 h-11/);
  }
});
