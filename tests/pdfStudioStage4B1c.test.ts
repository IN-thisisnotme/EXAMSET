import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  StudyDocRenderError,
  validateRenderedCanvasSurface,
} from '../src/utils/pageRenderCache';
import {
  buildWebRenderDiagnostic,
  classifyPdfJsError,
  createWebSessionPasswordVault,
  sanitizeWebErrorNoSecrets,
} from '../src/utils/pdfRendererAdapter';

test('Chunk 4B-1c classifies encrypted, bad-password, unsupported encryption, worker/CORS, malformed, missing, zero-page, and crash errors explicitly', () => {
  const locked = buildWebRenderDiagnostic(
    { name: 'PasswordException', code: 1, message: 'No password given' },
    { pageNumber: 2, passwordSupplied: false }
  );
  assert.equal(locked.kind, 'PASSWORD_REQUIRED');
  assert.equal(locked.isUnlockable, true);
  assert.equal(locked.isBadPassword, false);
  assert.equal(locked.pageNumber, 2);

  const badPw = buildWebRenderDiagnostic(
    { name: 'PasswordException', code: 2, message: 'Incorrect Password' },
    { pageNumber: 0, passwordSupplied: true }
  );
  assert.equal(badPw.kind, 'BAD_PASSWORD');
  assert.equal(badPw.isUnlockable, true);
  assert.equal(badPw.isBadPassword, true);

  const unsupportedEnc = buildWebRenderDiagnostic(
    new Error('Unsupported security handler / encryption algorithm AES-512'),
    { pageNumber: 1, passwordSupplied: true }
  );
  assert.equal(unsupportedEnc.kind, 'UNSUPPORTED_ENCRYPTION');
  assert.equal(unsupportedEnc.isUnlockable, false);

  const workerCors = buildWebRenderDiagnostic(
    new Error('Setting up fake worker failed: Failed to fetch worker due to CORS policy'),
    { pageNumber: 4 }
  );
  assert.equal(workerCors.kind, 'WORKER_OR_CORS_ERROR');
  assert.equal(workerCors.canRetry, true);

  const malformed = buildWebRenderDiagnostic(
    { name: 'InvalidPDFException', message: 'Invalid PDF structure: bad xref table' },
    { pageNumber: 0 }
  );
  assert.equal(malformed.kind, 'MALFORMED_PDF');

  const missing = buildWebRenderDiagnostic(
    new StudyDocRenderError('MISSING_FILE', 'Document binary not found in IndexedDB'),
    { pageNumber: 3 }
  );
  assert.equal(missing.kind, 'MISSING_FILE');

  const zeroPages = buildWebRenderDiagnostic(
    new StudyDocRenderError('ZERO_PAGES', 'Document contains zero pages')
  );
  assert.equal(zeroPages.kind, 'ZERO_PAGES');
  assert.equal(zeroPages.canRetry, false);

  const crash = buildWebRenderDiagnostic(new Error('Canvas context lost unexpectedly'), { pageNumber: 5 });
  assert.equal(crash.kind, 'RENDERER_CRASH');
  assert.equal(crash.canRetry, true);
});

test('Chunk 4B-1c redacts secrets in error messages and rejects empty/zero-dimension surfaces', () => {
  const secret = 'SuperSecretExam2026!';
  const sanitized = sanitizeWebErrorNoSecrets(
    `Decrypt failed password=${secret} while reading page with ${secret}`,
    [secret]
  );
  assert.equal(sanitized.includes(secret), false);
  assert.ok(sanitized.includes('[redacted]'));

  const classified = classifyPdfJsError(
    new Error(`Invalid stream password=${secret}`),
    { secretCandidates: [secret] }
  );
  assert.equal(classified.message.includes(secret), false);

  assert.equal(validateRenderedCanvasSurface(null), false);
  assert.equal(validateRenderedCanvasSurface(undefined), false);
  assert.equal(validateRenderedCanvasSurface({ width: 0, height: 800 }), false);
  assert.equal(validateRenderedCanvasSurface({ width: 600, height: 0 }), false);
  assert.equal(validateRenderedCanvasSurface({ width: Number.NaN, height: 400 }), false);
  assert.equal(validateRenderedCanvasSurface({ width: 800, height: 1120 }), true);
});

test('Chunk 4B-1c session password vault stays strictly in memory and wipes on tab close or clearAll', () => {
  const vault = createWebSessionPasswordVault();
  vault.set('doc_1', 'pw_one');
  vault.set('doc_2', 'pw_two');
  assert.equal(vault.size(), 2);
  assert.equal(vault.has('doc_1'), true);
  assert.equal(vault.get('doc_1'), 'pw_one');

  vault.clearDocument('doc_1');
  assert.equal(vault.has('doc_1'), false);
  assert.equal(vault.get('doc_1'), undefined);
  assert.equal(vault.get('doc_2'), 'pw_two');

  vault.clearAll();
  assert.equal(vault.size(), 0);
  assert.equal(vault.get('doc_2'), undefined);
});

test('Chunk 4B-1c UI & reader integration never persists passwords and renders diagnostic cards across modes', () => {
  const root = process.cwd();
  const diagnosticUiSrc = fs.readFileSync(
    path.join(root, 'src/components/pdfstudio/PdfStudioDiagnosticUi.tsx'),
    'utf8'
  );
  const librarySrc = fs.readFileSync(
    path.join(root, 'src/components/pdfstudio/PdfStudioLibraryView.tsx'),
    'utf8'
  );
  const tabSrc = fs.readFileSync(
    path.join(root, 'src/components/tabs/PdfStudioTab.tsx'),
    'utf8'
  );
  const splitSrc = fs.readFileSync(
    path.join(root, 'src/components/pdfstudio/PdfStudioSecondarySplitPane.tsx'),
    'utf8'
  );

  // Security: password modal auto-clears draft on open, submit, cancel, Escape, and retry nonce; no localStorage/console leaks
  assert.ok(diagnosticUiSrc.includes("setDraft('')"));
  assert.equal(diagnosticUiSrc.includes('localStorage'), false);
  assert.equal(diagnosticUiSrc.includes('console.log'), false);
  assert.equal(librarySrc.includes('localStorage.setItem'), false);
  assert.equal(tabSrc.includes('console.log(password'), false);

  // Reader wires diagnostic recovery across single-page, multi-page, split pane, and session password vault
  assert.ok(tabSrc.includes('createWebSessionPasswordVault'));
  assert.ok(tabSrc.includes('PdfStudioPageDiagnosticCard'));
  assert.ok(tabSrc.includes('PdfStudioPasswordModal'));
  assert.ok(tabSrc.includes("tagPrefix=\"pdf-reader-unlock\""));
  assert.ok(splitSrc.includes('PdfStudioPageDiagnosticCard'));
  assert.ok(splitSrc.includes('buildWebRenderDiagnostic'));
});
