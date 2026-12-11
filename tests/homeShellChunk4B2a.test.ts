import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  resolveCoreBottomNavTabs,
  resolveIsGlobalWebChromeHidden,
} from '../src/types/navigation';

function readProjectFile(relPath: string): string {
  return fs.readFileSync(path.resolve(process.cwd(), relPath), 'utf8');
}

test('Chunk 4B-2a resolveCoreBottomNavTabs exposes strict 4 core tabs (Sets, Review, Test, Library)', () => {
  const standardTabs = resolveCoreBottomNavTabs('STANDARD');
  assert.deepEqual(
    standardTabs.map((t) => [t.id, t.label]),
    [
      ['folders', 'Sets'],
      ['master', 'Review'],
      ['student_portal', 'Test'],
      ['pdf_studio', 'Library'],
    ]
  );

  const upscTabs = resolveCoreBottomNavTabs('UPSC_CSE');
  assert.deepEqual(
    upscTabs.map((t) => [t.id, t.label]),
    [
      ['upsc_workspace', 'Sets'],
      ['master', 'Review'],
      ['student_portal', 'Test'],
      ['pdf_studio', 'Library'],
    ]
  );

  const forbiddenLabels = new Set(['Dictate', 'Master', 'Exams', 'Docs']);
  for (const spec of [...standardTabs, ...upscTabs]) {
    assert.equal(forbiddenLabels.has(spec.label), false);
  }
});

test('Chunk 4B-2a resolveIsGlobalWebChromeHidden locks chrome on both PDF Reader and Active Test Screen', () => {
  const normalHome = resolveIsGlobalWebChromeHidden(false, 'folders', false);
  assert.equal(normalHome.isFullScreenTestActive, false);
  assert.equal(normalHome.isChromeHidden, false);

  const testOverview = resolveIsGlobalWebChromeHidden(false, 'student_portal', false);
  assert.equal(testOverview.isFullScreenTestActive, false);
  assert.equal(testOverview.isChromeHidden, false);

  const activeTest = resolveIsGlobalWebChromeHidden(false, 'student_portal', true);
  assert.equal(activeTest.isFullScreenTestActive, true);
  assert.equal(activeTest.isChromeHidden, true);

  // Stale isActiveTestShell from another tab must never hide global chrome outside student_portal
  const staleOtherTab = resolveIsGlobalWebChromeHidden(false, 'master', true);
  assert.equal(staleOtherTab.isFullScreenTestActive, false);
  assert.equal(staleOtherTab.isChromeHidden, false);

  const activePdfReader = resolveIsGlobalWebChromeHidden(true, 'pdf_studio', false);
  assert.equal(activePdfReader.isFullScreenTestActive, false);
  assert.equal(activePdfReader.isChromeHidden, true);
});

test('Chunk 4B-2a Web minimal shell chrome enforces 44px icon-only header, 54px 5-tab bottom bar, and slide-in side panel', () => {
  const navChrome = readProjectFile('src/components/AppNavigationChrome.tsx');
  assert.match(navChrome, /data-testid="app-minimal-header"/);
  assert.match(navChrome, /h-\[44px\] min-h-\[44px\]/);
  assert.match(navChrome, /data-testid="topbar-back-button"/);
  assert.match(navChrome, /data-testid="topbar-search-button"/);
  assert.match(navChrome, /data-testid="topbar-settings-button"/);
  // Side panel drawer renders outside sticky header and has top-left < Back button
  assert.match(navChrome, /data-testid="side-panel-drawer"/);
  assert.match(navChrome, /data-testid="side-panel-back-button"/);
  assert.ok(navChrome.indexOf('</header>') < navChrome.indexOf('data-testid="side-panel-drawer"'));

  // Compact bottom nav: 54px, 5 columns, uniform 10.5px labels, More tab
  assert.match(navChrome, /data-testid="mobile-bottom-nav"/);
  assert.match(navChrome, /min-h-\[54px\][^"]*text-\[10\.5px\]/);
  assert.match(navChrome, /data-testid="bottom-nav-more"/);
  assert.match(navChrome, /<span>More<\/span>/);
  assert.equal(navChrome.includes('Set 01 • A4 OMR'), false);

  // Fullscreen viewport lock and smooth transitions in index.css & App.tsx
  const css = readProjectFile('src/index.css');
  assert.match(css, /\[data-fullscreen-test-shell="true"\]/);
  assert.match(css, /\.es-stage-fade-in/);
  assert.match(css, /prefers-reduced-motion:\s*reduce/);

  const appTsx = readProjectFile('src/App.tsx');
  assert.match(appTsx, /data-fullscreen-test-shell=\{isFullScreenTestActive \? 'true' : undefined\}/);
  assert.match(appTsx, /onActiveTestChange=\{setIsActiveTestShell\}/);
  assert.match(appTsx, /showSearchModal=\{nav\.showSearchModal\}/);
});
