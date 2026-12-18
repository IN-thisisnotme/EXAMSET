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

test('Chunk 4B-2e Part 5 enforces native iOS Home Shell, Side Panel, Dashboard Customize, and Sheet parity across Web & Android', () => {
  const iosPrimitivesTsx = readProjectFile('src/components/IosPrimitives.tsx');
  assert.match(iosPrimitivesTsx, /export const IosSheetModal/);
  assert.match(iosPrimitivesTsx, /export const IosSheetHeader/);
  assert.match(iosPrimitivesTsx, /export const IosInsetGroupCard/);
  assert.match(iosPrimitivesTsx, /export const IosGreenSwitch/);
  assert.match(iosPrimitivesTsx, /export function IosSegmentedControl/);
  assert.match(iosPrimitivesTsx, /export const IosDisclosureRow/);

  const css = readProjectFile('src/index.css');
  const activeCss = css.replace(/\/\*[\s\S]*?\*\//g, '');
  assert.match(activeCss, /\.es-landscape-bottom-nav-btn[\s\S]*min-height:\s*44px/);
  assert.equal(/\.es-landscape-bottom-nav-btn[\s\S]{0,120}min-height:\s*40px/.test(activeCss), false);

  const navChrome = readProjectFile('src/components/AppNavigationChrome.tsx');
  assert.match(navChrome, /IosInsetGroupCard/);
  assert.match(navChrome, /IosGreenSwitch/);
  assert.match(navChrome, /IosDisclosureRow/);
  assert.match(navChrome, /backdrop-blur-xl/);
  assert.match(navChrome, /rounded-r-\[18px\]/);

  const dashboardPanel = readProjectFile('src/components/tabs/DashboardWorkspacePanel.tsx');
  assert.match(dashboardPanel, /data-testid="dashboard-customize-sheet"|testId="dashboard-customize-sheet"/);
  assert.match(dashboardPanel, /IosSheetModal/);
  assert.match(dashboardPanel, /IosInsetGroupCard/);
  assert.match(dashboardPanel, /IosGreenSwitch/);

  const modalsHost = readProjectFile('src/components/AppModalsHost.tsx');
  assert.match(modalsHost, /testId="in-app-countdown-alert-sheet"/);
  assert.match(modalsHost, /IosSheetModal/);
  assert.match(modalsHost, /IosInsetGroupCard/);

  const folderTab = readProjectFile('src/components/tabs/FolderManagerTab.tsx');
  assert.match(folderTab, /IosSegmentedControl/);

  // Verify Android Chunk 4B-2e Part 5 parity source markers
  const androidHome = readProjectFile('app/src/main/java/com/example/ui/screens/HomeScreen.kt');
  const topBarStart = androidHome.indexOf('topBar = {');
  const topBarEnd = androidHome.indexOf('floatingActionButton = {');
  const topBarSlice = androidHome.slice(topBarStart, topBarEnd);
  // Active TopBar no longer renders Exam Date chip outside the DEPRECATED comment
  const nonCommentTopBar = topBarSlice
    .split('\n')
    .filter((line) => !line.trim().startsWith('//'))
    .join('\n');
  assert.equal(nonCommentTopBar.includes('topbar_exam_countdowns_button'), false);
  assert.equal(nonCommentTopBar.includes('Exam Date'), false);

  const androidDrawer = readProjectFile('app/src/main/java/com/example/ui/screens/HomeNavigationDrawerSection.kt');
  assert.match(androidDrawer, /IosInsetGroupCard/);
  assert.match(androidDrawer, /IosGreenSwitch/);
  assert.match(androidDrawer, /IosGroupNavigationRow/);
});

