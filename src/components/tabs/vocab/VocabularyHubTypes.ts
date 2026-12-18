import { VocabularyDeck, VocabularyFolder } from '../../../types/phase4';

export type VocabCollectionSlug = 'mixed' | 'due' | 'tag';

export type HubView =
  | { kind: 'LANGUAGES' }
  | { kind: 'LEVELS'; language: string }
  | { kind: 'TOPICS'; language: string }
  | { kind: 'RECENT_AND_SAVED'; language: string; mode: 'RECENT' | 'FAVOURITES' }
  | { kind: 'DECK_DETAIL'; language: string; deckId: string }
  | { kind: 'FOLDER_DETAIL'; language: string; folderId: string; includeSubfolders: boolean }
  | { kind: 'WORD_DETAIL'; language: string; deckId: string; entryId: string }
  | {
      kind: 'VIRTUAL_COLLECTION';
      title: string;
      subtitle: string;
      decks: VocabularyDeck[];
      backLanguage?: string;
      slug?: VocabCollectionSlug;
      tagFilter?: string;
    };

export const DEFAULT_APP_TITLE = 'ExamSet — Exam Paper, Study & Vocabulary Studio';

export function getVocabRouteKey(view: HubView, deckSubTab: 'WORDS' | 'RECALL'): string {
  switch (view.kind) {
    case 'LANGUAGES':
      return 'vocab:LANGUAGES';
    case 'LEVELS':
      return `vocab:LEVELS:${view.language}`;
    case 'TOPICS':
      return `vocab:TOPICS:${view.language}`;
    case 'RECENT_AND_SAVED':
      return `vocab:${view.mode}:${view.language}`;
    case 'DECK_DETAIL':
      return `vocab:DECK:${view.deckId}:${deckSubTab}`;
    case 'FOLDER_DETAIL':
      return `vocab:FOLDER:${view.folderId}:${view.includeSubfolders ? 'tree' : 'direct'}:${deckSubTab}`;
    case 'WORD_DETAIL':
      return `vocab:WORD:${view.deckId}:${view.entryId}`;
    case 'VIRTUAL_COLLECTION':
      return `vocab:VIRTUAL:${view.backLanguage || 'all'}:${view.title}:${deckSubTab}`;
  }
}

export function isOAuthOrRestrictedUrl(): boolean {
  if (typeof window === 'undefined') return true;
  const search = window.location.search || '';
  const hash = window.location.hash || '';
  return (
    /(^|[?&])(code|error)=/.test(search) ||
    /(^|[?#&])(access_token|error)=/.test(hash)
  );
}

function safeDecodeSegment(raw: string): string {
  try {
    return decodeURIComponent(raw).trim();
  } catch {
    return raw.trim();
  }
}

function resolveCanonicalLanguage(
  rawLang: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[]
): string | null {
  const target = rawLang.trim().toLowerCase();
  if (!target) return null;
  for (const d of decks) {
    const lang = (d.language || 'English').trim();
    if (lang.toLowerCase() === target) return lang;
  }
  for (const f of folders) {
    const lang = (f.language || 'English').trim();
    if (lang.toLowerCase() === target) return lang;
  }
  return decks.length === 0 && folders.length === 0 ? rawLang.trim() : null;
}

export function vocabViewToHash(view: HubView): string {
  const enc = (val: string) => encodeURIComponent(val.trim());
  switch (view.kind) {
    case 'LANGUAGES':
      return '#/vocab';
    case 'LEVELS':
      return `#/vocab/${enc(view.language)}`;
    case 'TOPICS':
      return `#/vocab/${enc(view.language)}/topics`;
    case 'RECENT_AND_SAVED':
      return `#/vocab/${enc(view.language)}/${view.mode === 'FAVOURITES' ? 'favourites' : 'recent'}`;
    case 'DECK_DETAIL':
      return `#/vocab/${enc(view.language)}/deck/${enc(view.deckId)}`;
    case 'FOLDER_DETAIL':
      return `#/vocab/${enc(view.language)}/topic/${enc(view.folderId)}${
        view.includeSubfolders ? '' : '/direct'
      }`;
    case 'WORD_DETAIL':
      return `#/vocab/${enc(view.language)}/word/${enc(view.deckId)}/${enc(view.entryId)}`;
    case 'VIRTUAL_COLLECTION':
      // [DEPRECATED 2026-12-05] Reason: Tag-filtered virtual collection route retired with tag filter removal. Restore if: #tag hash URLs are desired.
      // if (view.slug === 'tag' && view.backLanguage && view.tagFilter) {
      //   return `#/vocab/${enc(view.backLanguage)}/tag/${enc(view.tagFilter)}`;
      // }
      if (view.backLanguage) {
        return `#/vocab/${enc(view.backLanguage)}/mixed`;
      }
      return '#/vocab/all/due';
  }
}

export interface ParsedVocabHashResult {
  view: HubView;
  nextSubTab?: 'WORDS' | 'RECALL';
  tagFilter?: string;
}

export function parseVocabHashToView(
  hash: string,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[]
): ParsedVocabHashResult {
  const cleanHash = (hash || '').trim();
  if (!cleanHash.startsWith('#/vocab')) {
    return { view: { kind: 'LANGUAGES' } };
  }
  const rest = cleanHash.slice('#/vocab'.length).replace(/^\/+/, '');
  if (!rest) {
    return { view: { kind: 'LANGUAGES' } };
  }
  const segments = rest
    .split('/')
    .map((s) => safeDecodeSegment(s))
    .filter(Boolean);
  if (segments.length === 0) {
    return { view: { kind: 'LANGUAGES' } };
  }

  const firstLower = segments[0].toLowerCase();
  if (firstLower === 'all' && segments[1]?.toLowerCase() === 'due') {
    return {
      view: {
        kind: 'VIRTUAL_COLLECTION',
        title: 'Cross-Language Active Recall',
        subtitle: `Due & new words across ${decks.length} deck(s)`,
        decks,
        slug: 'due',
      },
      nextSubTab: 'RECALL',
    };
  }

  const canonicalLang = resolveCanonicalLanguage(segments[0], decks, folders);
  if (!canonicalLang) {
    return { view: { kind: 'LANGUAGES' } };
  }

  if (segments.length === 1) {
    return { view: { kind: 'LEVELS', language: canonicalLang } };
  }

  const langDecks = decks.filter(
    (d) => (d.language.trim() || 'English').toLowerCase() === canonicalLang.toLowerCase()
  );
  const section = segments[1].toLowerCase();

  if (section === 'topics') {
    return { view: { kind: 'TOPICS', language: canonicalLang } };
  }

  if (section === 'recent') {
    return { view: { kind: 'RECENT_AND_SAVED', language: canonicalLang, mode: 'RECENT' } };
  }

  if (section === 'favourites' || section === 'favorites') {
    return { view: { kind: 'RECENT_AND_SAVED', language: canonicalLang, mode: 'FAVOURITES' } };
  }

  if (section === 'mixed') {
    return {
      view: {
        kind: 'VIRTUAL_COLLECTION',
        title: `${canonicalLang} — Mixed Compilation`,
        subtitle: `All ${langDecks.reduce((s, d) => s + d.entries.length, 0)} words across ${canonicalLang} levels`,
        decks: langDecks,
        backLanguage: canonicalLang,
        slug: 'mixed',
      },
      nextSubTab: 'RECALL',
    };
  }

  // [DEPRECATED 2026-12-05] Reason: Retired tag-filter collection route; fallback safely to language levels view. Restore if: #tag hash URLs are desired.
  // if (section === 'tag' && segments[2]) { ... }
  if (section === 'tag') {
    return { view: { kind: 'LEVELS', language: canonicalLang } };
  }

  if (section === 'deck' && segments[2]) {
    const deckId = segments[2];
    if (decks.length === 0 || langDecks.some((d) => d.id === deckId)) {
      return { view: { kind: 'DECK_DETAIL', language: canonicalLang, deckId } };
    }
    return { view: { kind: 'LEVELS', language: canonicalLang } };
  }

  if ((section === 'topic' || section === 'folder') && segments[2]) {
    const folderId = segments[2];
    const includeSubfolders = segments[3]?.toLowerCase() !== 'direct';
    const langFolders = folders.filter(
      (f) => (f.language.trim() || 'English').toLowerCase() === canonicalLang.toLowerCase()
    );
    if (folders.length === 0 || langFolders.some((f) => f.id === folderId)) {
      return {
        view: {
          kind: 'FOLDER_DETAIL',
          language: canonicalLang,
          folderId,
          includeSubfolders,
        },
        nextSubTab: 'WORDS',
      };
    }
    return { view: { kind: 'LEVELS', language: canonicalLang } };
  }

  if (section === 'word' && segments[2] && segments[3]) {
    const deckId = segments[2];
    const entryId = segments[3];
    const deckMatch = langDecks.find((d) => d.id === deckId) || decks.find((d) => d.id === deckId);
    if (decks.length === 0) {
      return { view: { kind: 'WORD_DETAIL', language: canonicalLang, deckId, entryId } };
    }
    if (deckMatch) {
      const entryExists = deckMatch.entries.some((e) => e.id === entryId);
      if (entryExists) {
        return {
          view: {
            kind: 'WORD_DETAIL',
            language: (deckMatch.language || canonicalLang).trim() || canonicalLang,
            deckId,
            entryId,
          },
        };
      }
      return { view: { kind: 'DECK_DETAIL', language: canonicalLang, deckId } };
    }
    return { view: { kind: 'LEVELS', language: canonicalLang } };
  }

  return { view: { kind: 'LEVELS', language: canonicalLang } };
}

export function getVocabDocumentTitle(
  view: HubView,
  decks: VocabularyDeck[],
  folders: VocabularyFolder[]
): string {
  const clamp = (s: string) => s.replace(/[\r\n]+/g, ' ').trim().slice(0, 80);
  switch (view.kind) {
    case 'LANGUAGES':
      return 'Vocabulary Hub — ExamSet';
    case 'LEVELS':
      return `${clamp(view.language)} Vocabulary — ExamSet`;
    case 'TOPICS':
      return `${clamp(view.language)} Topics — ExamSet`;
    case 'RECENT_AND_SAVED':
      return `${clamp(view.language)} ${view.mode === 'FAVOURITES' ? 'Favourites' : 'Recent Words'} — ExamSet`;
    case 'DECK_DETAIL': {
      const deck = decks.find((d) => d.id === view.deckId);
      return `${clamp(deck?.title || view.language)} — Vocabulary — ExamSet`;
    }
    case 'FOLDER_DETAIL': {
      const folder = folders.find((f) => f.id === view.folderId);
      return `${clamp(folder?.name || 'Topic')} (${clamp(view.language)}) — ExamSet`;
    }
    case 'WORD_DETAIL': {
      const deck = decks.find((d) => d.id === view.deckId);
      const entry = deck?.entries.find((e) => e.id === view.entryId);
      return `${clamp(entry?.word || 'Word')} — ${clamp(view.language)} — ExamSet`;
    }
    case 'VIRTUAL_COLLECTION':
      return `${clamp(view.title)} — Vocabulary — ExamSet`;
  }
}

export function pushOrReplaceVocabHash(nextHash: string, replace: boolean = false): void {
  if (typeof window === 'undefined' || isOAuthOrRestrictedUrl()) return;
  try {
    if ((window.location.hash || '') === nextHash) return;
    if (replace) {
      window.history.replaceState({ vocabHash: nextHash }, '', nextHash);
    } else {
      window.history.pushState({ vocabHash: nextHash }, '', nextHash);
    }
  } catch {
    try {
      window.location.hash = nextHash;
    } catch {
      // Ignore restricted environments
    }
  }
}
