import type { StudyDocumentRecord } from '../types/studyDocs';

/**
 * User-controlled folders for PDF Studio documents (Chunk 4B-2d).
 * A folder is the document's `linkedSubject` tag: no schema change or migration. Folders are only ever
 * created, renamed, merged or emptied by an explicit user action; nothing is filed automatically.
 */
export type StudyDocSortMode = 'RECENT' | 'TITLE' | 'FOLDER' | 'PAGES';

export const UNFILED_FILTER = '__UNFILED__';
export const ALL_FOLDERS_FILTER = 'ALL';

export interface StudyDocFolderSummary {
  name: string;
  count: number;
}

export function normalizeFolderName(raw: string): string {
  return raw.replace(/\s+/g, ' ').trim();
}

export function listFolders(docs: readonly StudyDocumentRecord[]): StudyDocFolderSummary[] {
  const counts = new Map<string, number>();
  docs.forEach((d) => {
    const name = normalizeFolderName(d.linkedSubject || '');
    if (name) counts.set(name, (counts.get(name) ?? 0) + 1);
  });
  return Array.from(counts.entries())
    .map(([name, count]) => ({ name, count }))
    .sort((a, b) => a.name.localeCompare(b.name));
}

export function matchesFolderFilter(doc: StudyDocumentRecord, filter: string): boolean {
  const folder = normalizeFolderName(doc.linkedSubject || '');
  if (filter === ALL_FOLDERS_FILTER) return true;
  if (filter === UNFILED_FILTER) return folder === '';
  return folder === filter;
}

export interface FolderRenamePlan {
  valid: boolean;
  /** Documents whose folder tag must change. */
  ids: string[];
  /** Final folder name (reuses the existing spelling when merging into another folder). */
  target: string;
  mergesIntoExisting: boolean;
}

export function planFolderRename(
  docs: readonly StudyDocumentRecord[],
  oldName: string,
  newNameRaw: string
): FolderRenamePlan {
  const from = normalizeFolderName(oldName);
  const requested = normalizeFolderName(newNameRaw);
  if (!from || !requested) return { valid: false, ids: [], target: '', mergesIntoExisting: false };
  const existingTarget = listFolders(docs).find(
    (f) => f.name.toLowerCase() === requested.toLowerCase() && f.name !== from
  );
  const target = existingTarget ? existingTarget.name : requested;
  if (target === from) return { valid: false, ids: [], target, mergesIntoExisting: false };
  const ids = docs.filter((d) => normalizeFolderName(d.linkedSubject || '') === from).map((d) => d.id);
  return { valid: ids.length > 0, ids, target, mergesIntoExisting: Boolean(existingTarget) };
}

export function sortStudyDocs<T extends StudyDocumentRecord>(docs: readonly T[], mode: StudyDocSortMode): T[] {
  const copy = [...docs];
  switch (mode) {
    case 'TITLE':
      return copy.sort((a, b) => a.title.localeCompare(b.title));
    case 'PAGES':
      return copy.sort((a, b) => b.pageCount - a.pageCount || a.title.localeCompare(b.title));
    case 'FOLDER':
      return copy.sort((a, b) => {
        const fa = normalizeFolderName(a.linkedSubject || '');
        const fb = normalizeFolderName(b.linkedSubject || '');
        if (!fa && fb) return 1; // unfiled last
        if (fa && !fb) return -1;
        return fa.localeCompare(fb) || a.title.localeCompare(b.title);
      });
    case 'RECENT':
    default:
      return copy.sort((a, b) => b.updatedAt - a.updatedAt);
  }
}
