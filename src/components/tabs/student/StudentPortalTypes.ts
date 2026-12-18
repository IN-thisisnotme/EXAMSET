import { ExamInterfaceMode } from '../../../types/exam';

export type PortalStage = 'OVERVIEW' | 'ACTIVE' | 'RESULTS';
export type ReviewFilter = 'all' | 'correct' | 'partial' | 'incorrect' | 'unanswered' | 'marked';
export type ResultsSubTab = 'solutions' | 'diagnostics';

export interface DisplayOption {
  displayLabel: string;
  originalKey: string;
  text: string;
}

export function getPortalRouteKey(
  paperId: string | undefined,
  stage: PortalStage,
  interfaceMode: ExamInterfaceMode,
  resultsSubTab: ResultsSubTab
): string {
  if (!paperId) return 'student:empty';
  const suffix =
    stage === 'RESULTS'
      ? resultsSubTab
      : stage === 'ACTIVE'
      ? interfaceMode
      : 'overview';
  return `student:${paperId}:${stage}:${suffix}`;
}

export function seededShuffle<T>(items: T[], seed: number): T[] {
  const arr = [...items];
  let state = Math.abs(seed) || 9876543;
  for (let i = arr.length - 1; i > 0; i--) {
    state = (state * 1664525 + 1013904223) % 4294967296;
    const j = state % (i + 1);
    const tmp = arr[i];
    arr[i] = arr[j];
    arr[j] = tmp;
  }
  return arr;
}

export function formatClock(totalSeconds: number): string {
  const abs = Math.max(0, Math.floor(Math.abs(totalSeconds)));
  const hrs = Math.floor(abs / 3600);
  const mins = Math.floor((abs % 3600) / 60);
  const secs = abs % 60;
  if (hrs > 0) {
    return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
