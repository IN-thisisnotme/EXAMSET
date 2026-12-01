import { VocabularyDeck } from '../../../types/phase4';

export type HubView =
  | { kind: 'LANGUAGES' }
  | { kind: 'LEVELS'; language: string }
  | { kind: 'DECK_DETAIL'; language: string; deckId: string }
  | { kind: 'FOLDER_DETAIL'; language: string; folderId: string; includeSubfolders: boolean }
  | {
      kind: 'VIRTUAL_COLLECTION';
      title: string;
      subtitle: string;
      decks: VocabularyDeck[];
      backLanguage?: string;
    };

export function getVocabRouteKey(view: HubView, deckSubTab: 'WORDS' | 'RECALL'): string {
  switch (view.kind) {
    case 'LANGUAGES':
      return 'vocab:LANGUAGES';
    case 'LEVELS':
      return `vocab:LEVELS:${view.language}`;
    case 'DECK_DETAIL':
      return `vocab:DECK:${view.deckId}:${deckSubTab}`;
    case 'FOLDER_DETAIL':
      return `vocab:FOLDER:${view.folderId}:${view.includeSubfolders ? 'tree' : 'direct'}:${deckSubTab}`;
    case 'VIRTUAL_COLLECTION':
      return `vocab:VIRTUAL:${view.backLanguage || 'all'}:${view.title}:${deckSubTab}`;
  }
}
