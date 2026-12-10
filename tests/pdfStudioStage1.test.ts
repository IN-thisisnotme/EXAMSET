import test from 'node:test';
import assert from 'node:assert/strict';

import {
  checkImportPreflight,
  commitQuotaUsageBytes,
  getMonthPeriodKey,
  getPdfImportQuotaState,
  getPresetLimitBytes,
  getRemainingMonthlyBytes,
  resetMonthlyQuotaUsage,
  rolloverQuotaIfNeeded,
  savePdfImportQuotaState,
} from '../src/utils/pdfImportPolicy';
import {
  ADVANCED_IMPORT_LIMIT_BYTES,
  DEFAULT_STANDARD_IMPORT_LIMIT_BYTES,
  LARGE_IMPORT_LIMIT_BYTES,
  computeFocalZoomScroll,
  getAppearanceFilterCss,
  getTwoPageSpreadPairs,
  parseDirectPageInput,
  rotateNormPoint,
  unrotateNormPoint,
  type ImportQuotaState,
} from '../src/types/studyDocs';
import { PageRenderLruCache } from '../src/utils/pageRenderCache';
import { StudyDocsIdbStore } from '../src/data/studyDocsIdbStore';

test('PDF import policy presets, month rollover, preflight lock, and transactional commit behave strictly', () => {
  const defaultNow = new Date(2026, 10, 10).getTime();
  const initial = getPdfImportQuotaState(defaultNow);
  assert.equal(
    getPresetLimitBytes(initial.policyPreset, initial.customPerFileLimitBytes),
    DEFAULT_STANDARD_IMPORT_LIMIT_BYTES
  );
  assert.equal(getPresetLimitBytes('LARGE', 0), LARGE_IMPORT_LIMIT_BYTES);
  assert.equal(getPresetLimitBytes('ADVANCED', 0), ADVANCED_IMPORT_LIMIT_BYTES);

  const novState: ImportQuotaState = {
    policyPreset: 'CUSTOM',
    customPerFileLimitBytes: 40 * 1024 * 1024,
    monthlyBudgetEnabled: true,
    monthlyBudgetBytes: 100 * 1024 * 1024,
    monthlyLockEnabled: true,
    monthlyUsedBytes: 85 * 1024 * 1024,
    periodKey: '2026-11',
  };
  savePdfImportQuotaState(novState);
  assert.equal(
    getPresetLimitBytes(novState.policyPreset, novState.customPerFileLimitBytes),
    40 * 1024 * 1024
  );
  assert.equal(getRemainingMonthlyBytes(novState), 15 * 1024 * 1024);

  // Per-file cap rejection
  const perFileExceeded = checkImportPreflight({
    fileName: 'BigBook.pdf',
    fileSizeBytes: 50 * 1024 * 1024,
    quotaState: novState,
    availableStorageBytes: 2 * 1024 * 1024 * 1024,
  });
  assert.equal(perFileExceeded.ok, false);
  if (!perFileExceeded.ok) {
    assert.equal(perFileExceeded.details.reason, 'PER_FILE_CAP');
    assert.equal(perFileExceeded.details.canOneTimeOverride, true);
  }

  // Monthly budget lock check
  const monthlyLocked = checkImportPreflight({
    fileName: 'Part2.pdf',
    fileSizeBytes: 20 * 1024 * 1024,
    quotaState: novState,
    availableStorageBytes: 2 * 1024 * 1024 * 1024,
  });
  assert.equal(monthlyLocked.ok, false);
  if (!monthlyLocked.ok) {
    assert.equal(monthlyLocked.details.reason, 'MONTHLY_BUDGET_LOCKED');
    assert.equal(monthlyLocked.details.canOneTimeOverride, true);
  }

  // Insufficient device/browser storage cannot be overridden
  const noStorage = checkImportPreflight({
    fileName: 'Huge.pdf',
    fileSizeBytes: 20 * 1024 * 1024,
    quotaState: novState,
    availableStorageBytes: 10 * 1024 * 1024,
  });
  assert.equal(noStorage.ok, false);
  if (!noStorage.ok) {
    assert.equal(noStorage.details.reason, 'INSUFFICIENT_STORAGE');
    assert.equal(noStorage.details.canOneTimeOverride, false);
  }

  // Crossing to December resets monthlyUsedBytes cleanly
  const decDateMs = new Date(2026, 11, 5).getTime();
  assert.equal(getMonthPeriodKey(decDateMs), '2026-12');
  const decState = rolloverQuotaIfNeeded(novState, decDateMs);
  assert.equal(decState.periodKey, '2026-12');
  assert.equal(decState.monthlyUsedBytes, 0);

  // Commit + Reset persisted state
  savePdfImportQuotaState(decState);
  const afterCommit = commitQuotaUsageBytes(25 * 1024 * 1024, decDateMs);
  assert.equal(afterCommit.monthlyUsedBytes, 25 * 1024 * 1024);
  const afterReset = resetMonthlyQuotaUsage(decDateMs);
  assert.equal(afterReset.monthlyUsedBytes, 0);
});

test('Direct page jump validation, cover-first 2-page spreads, rotation, focal zoom, and appearance filters', () => {
  assert.deepEqual(getTwoPageSpreadPairs(5), [
    { leftPage: 0, rightPage: null },
    { leftPage: 1, rightPage: 2 },
    { leftPage: 3, rightPage: 4 },
  ]);
  assert.deepEqual(getTwoPageSpreadPairs(1), [{ leftPage: 0, rightPage: null }]);

  const p1 = parseDirectPageInput('1', 20);
  assert.equal(p1.valid, true);
  if (p1.valid) assert.equal(p1.pageIndex, 0);

  const p20 = parseDirectPageInput('20', 20);
  assert.equal(p20.valid, true);
  if (p20.valid) assert.equal(p20.pageIndex, 19);

  assert.equal(parseDirectPageInput('0', 20).valid, false);
  assert.equal(parseDirectPageInput('21', 20).valid, false);
  assert.equal(parseDirectPageInput('xyz', 20).valid, false);

  const pt = { x: 0.31, y: 0.82 };
  for (const deg of [0, 90, 180, 270] as const) {
    const r = rotateNormPoint(pt, deg);
    const back = unrotateNormPoint(r, deg);
    assert.ok(Math.abs(back.x - pt.x) < 1e-6);
    assert.ok(Math.abs(back.y - pt.y) < 1e-6);
  }

  // Focal zoom test
  assert.equal(computeFocalZoomScroll(100, 300, 1.0, 2.0), 500);

  // Appearances
  assert.equal(getAppearanceFilterCss('LIGHT', 1, 1), 'none');
  assert.ok(getAppearanceFilterCss('DARK', 1, 1).includes('invert'));
  assert.ok(getAppearanceFilterCss('SEPIA', 1, 1).includes('sepia'));
});

test('PageRenderLruCache pins active window and trims down to byte target cleanly', () => {
  const evicted: string[] = [];
  const cache = new PageRenderLruCache<{ width: number; height: number }>(
    1200,
    (_val, key) => {
      evicted.push(key);
    }
  );

  cache.set('doc1:0:1080', { width: 10, height: 10 }, 400);
  cache.set('doc1:1:1080', { width: 10, height: 10 }, 400);
  cache.set('doc1:2:1080', { width: 10, height: 10 }, 400);
  cache.pinWindow(['doc1:0:1080', 'doc1:1:1080']);
  cache.set('doc1:3:1080', { width: 10, height: 10 }, 400);

  assert.ok(cache.currentBytes <= 1200);
  assert.ok(evicted.includes('doc1:2:1080'));
  assert.ok(cache.get('doc1:0:1080'));
  assert.ok(cache.get('doc1:1:1080'));

  cache.trimToBytes(0);
  assert.equal(cache.currentBytes, 0);
});

test('StudyDocsIdbStore stores >2MB blobs losslessly, records reading history, and cascade-deletes cleanly', async () => {
  await StudyDocsIdbStore.clearHeadlessStateForTests();

  // Construct 5.2 MB PDF buffer
  const totalSize = 5 * 1024 * 1024 + 200 * 1024;
  const bigPdf = new Uint8Array(totalSize);
  const header = new TextEncoder().encode('%PDF-1.7\n% Large Chunked Doc\n');
  bigPdf.set(header, 0);
  for (let i = header.length; i < totalSize; i++) {
    bigPdf[i] = (i * 31) & 0x7f;
  }

  const imported = await StudyDocsIdbStore.importDocumentBytes({
    bytes: bigPdf,
    fileName: 'Atlas_5MB.pdf',
    declaredMimeType: 'application/pdf',
    pageCount: 120,
    linkedSubject: 'Geography & Maps',
  });
  assert.equal(imported.status, 'IMPORTED');
  if (imported.status !== 'IMPORTED') return;

  const restored = await StudyDocsIdbStore.getDocumentBlob(imported.record.storageRef);
  assert.ok(restored);
  assert.equal(restored.bytes.byteLength, totalSize);
  assert.equal(restored.bytes[totalSize - 1], bigPdf[totalSize - 1]);

  await StudyDocsIdbStore.recordReadingHistory({
    documentId: imported.record.id,
    documentTitle: imported.record.title,
    pageNumber: 14,
  });
  const hist = await StudyDocsIdbStore.listReadingHistory(20);
  assert.equal(hist.length, 1);
  assert.equal(hist[0].pageNumber, 14);

  await StudyDocsIdbStore.deleteDocumentCascade(imported.record.id);
  assert.equal(await StudyDocsIdbStore.getDocumentBlob(imported.record.storageRef), null);
  assert.equal((await StudyDocsIdbStore.listReadingHistory(20)).length, 0);
});
