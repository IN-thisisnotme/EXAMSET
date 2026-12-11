export type ActiveTab =
  | 'upsc_workspace'
  | 'creator'
  | 'master'
  | 'print'
  | 'student_portal'
  | 'folders'
  | 'knowledge_studio'
  | 'pdf_studio'
  | 'dictation'
  | 'vocabulary_hub'
  | 'prompt_generator'
  | 'study_planner'
  | 'brain_lab'
  | 'backup_vault'
  | 'share';

export type WorkspaceExamMode = 'STANDARD' | 'UPSC_CSE';

export interface CoreBottomNavTabSpec {
  id: ActiveTab;
  label: 'Sets' | 'Review' | 'Test' | 'Library';
}

export function resolveCoreBottomNavTabs(
  examMode: WorkspaceExamMode = 'STANDARD'
): CoreBottomNavTabSpec[] {
  return [
    { id: examMode === 'UPSC_CSE' ? 'upsc_workspace' : 'folders', label: 'Sets' },
    { id: 'master', label: 'Review' },
    { id: 'student_portal', label: 'Test' },
    { id: 'pdf_studio', label: 'Library' },
  ];
}

export function resolveIsGlobalWebChromeHidden(
  isPdfReaderShellActive: boolean,
  activeTab: ActiveTab,
  isActiveTestShell: boolean
): { isFullScreenTestActive: boolean; isChromeHidden: boolean } {
  const isFullScreenTestActive = activeTab === 'student_portal' && isActiveTestShell;
  return {
    isFullScreenTestActive,
    isChromeHidden: isPdfReaderShellActive || isFullScreenTestActive,
  };
}
