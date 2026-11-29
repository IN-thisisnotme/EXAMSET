import type { VocabularyEntryFolderLink, VocabularyFolder, VocabularyGlossaryDetails } from '../types/phase4';

const PATH_DELIMITER_REGEX = /\s*(?:>|»|->|\/)\s*/g;

export function parseFolderPathSegments(rawPath: string): string[] {
  const normalized = String(rawPath || '')
    .trim()
    .replace(PATH_DELIMITER_REGEX, ' > ');
  if (!normalized) return [];
  return normalized
    .split('>')
    .map((s) => s.trim().replace(/\s+/g, ' '))
    .filter(Boolean);
}

export function normalizeFolderPathDisplay(rawPath: string): string {
  return parseFolderPathSegments(rawPath).join(' > ');
}

export function foldPluralSegmentForCanonicalKey(segment: string): string {
  const lower = segment.trim().toLowerCase().replace(/\s+/g, ' ');
  if (lower.length <= 3) return lower;
  if (lower.endsWith('ies') && lower.length > 4) {
    return `${lower.slice(0, -3)}y`;
  }
  if (
    lower.endsWith('s') &&
    !lower.endsWith('ss') &&
    !lower.endsWith('us') &&
    !lower.endsWith('is') &&
    !lower.endsWith('ics') &&
    !lower.endsWith('ous')
  ) {
    return lower.slice(0, -1);
  }
  return lower;
}

export function canonicalizeFolderSegmentKey(segment: string): string {
  return foldPluralSegmentForCanonicalKey(segment);
}

export function buildCanonicalFolderPathKey(segments: string[]): string {
  return segments
    .map((s) => canonicalizeFolderSegmentKey(s))
    .filter(Boolean)
    .join(' > ');
}

export function normalizeGlossaryDetails(
  raw: VocabularyGlossaryDetails | undefined | null
): VocabularyGlossaryDetails | undefined {
  if (!raw || typeof raw !== 'object') return undefined;
  const categoryLabel = String(raw.categoryLabel || '').trim();
  const domain = String(raw.domain || '').trim();
  const attributes: Record<string, string> = {};
  if (raw.attributes && typeof raw.attributes === 'object') {
    for (const [k, v] of Object.entries(raw.attributes)) {
      const ck = String(k || '').trim();
      const cv = String(v || '').trim();
      if (ck && cv) attributes[ck] = cv;
    }
  }
  const seenRelated = new Set<string>();
  const relatedTerms: string[] = [];
  if (Array.isArray(raw.relatedTerms)) {
    for (const term of raw.relatedTerms) {
      const clean = String(term || '').trim();
      const key = clean.toLowerCase();
      if (clean && !seenRelated.has(key)) {
        seenRelated.add(key);
        relatedTerms.push(clean);
      }
    }
  }
  if (!categoryLabel && !domain && Object.keys(attributes).length === 0 && relatedTerms.length === 0) {
    return undefined;
  }
  return {
    ...(categoryLabel ? { categoryLabel } : {}),
    ...(domain ? { domain } : {}),
    ...(Object.keys(attributes).length > 0 ? { attributes } : {}),
    ...(relatedTerms.length > 0 ? { relatedTerms } : {}),
  };
}

export function mergeGlossaryDetails(
  base: VocabularyGlossaryDetails | undefined,
  incoming: VocabularyGlossaryDetails | undefined
): VocabularyGlossaryDetails | undefined {
  const b = normalizeGlossaryDetails(base);
  const inc = normalizeGlossaryDetails(incoming);
  if (!b) return inc;
  if (!inc) return b;
  const attributes: Record<string, string> = { ...(b.attributes || {}) };
  for (const [k, v] of Object.entries(inc.attributes || {})) {
    if (!attributes[k]) attributes[k] = v;
  }
  const seenRelated = new Set<string>();
  const relatedTerms: string[] = [];
  for (const t of [...(b.relatedTerms || []), ...(inc.relatedTerms || [])]) {
    const key = t.toLowerCase();
    if (!seenRelated.has(key)) {
      seenRelated.add(key);
      relatedTerms.push(t);
    }
  }
  return normalizeGlossaryDetails({
    categoryLabel: b.categoryLabel || inc.categoryLabel || '',
    domain: b.domain || inc.domain || '',
    attributes,
    relatedTerms,
  });
}

export function normalizeVocabularyFolder(raw: Partial<VocabularyFolder>): VocabularyFolder | null {
  const name = String(raw.name || '').trim().replace(/\s+/g, ' ');
  if (!name) return null;
  const id = String(raw.id || '').trim();
  if (!id) return null;
  const language = String(raw.language || 'English').trim() || 'English';
  const parentId = raw.parentId && String(raw.parentId).trim() ? String(raw.parentId).trim() : null;
  const canonicalPathKey =
    String(raw.canonicalPathKey || '').trim().toLowerCase() || canonicalizeFolderSegmentKey(name);
  const seenAliases = new Set<string>();
  const aliases: string[] = [];
  if (Array.isArray(raw.aliases)) {
    for (const a of raw.aliases) {
      const clean = String(a || '').trim();
      const k = clean.toLowerCase();
      if (clean && !seenAliases.has(k)) {
        seenAliases.add(k);
        aliases.push(clean);
      }
    }
  }
  const now = Date.now();
  return {
    id,
    language,
    parentId,
    name,
    canonicalPathKey,
    ...(aliases.length > 0 ? { aliases } : {}),
    ...(raw.description ? { description: String(raw.description).trim() } : {}),
    sortOrder: typeof raw.sortOrder === 'number' && Number.isFinite(raw.sortOrder) ? raw.sortOrder : 0,
    createdAt: typeof raw.createdAt === 'number' && raw.createdAt > 0 ? raw.createdAt : now,
    updatedAt: typeof raw.updatedAt === 'number' && raw.updatedAt > 0 ? raw.updatedAt : now,
  };
}

export function mergeVocabularyFoldersForRestore(
  existing: VocabularyFolder[],
  incoming: VocabularyFolder[],
  folderIdRemap: Map<string, string> = new Map()
): VocabularyFolder[] {
  const resultMap = new Map<string, VocabularyFolder>();
  const keyToId = new Map<string, string>();

  const normKey = (f: VocabularyFolder) =>
    `${f.language.trim().toLowerCase()}|${f.canonicalPathKey.trim().toLowerCase()}`;

  for (const raw of existing) {
    const f = normalizeVocabularyFolder(raw);
    if (!f) continue;
    resultMap.set(f.id, f);
    const k = normKey(f);
    if (!keyToId.has(k)) keyToId.set(k, f.id);
  }

  for (const raw of incoming) {
    const inc = normalizeVocabularyFolder(raw);
    if (!inc) continue;
    const k = normKey(inc);
    const matchedId = resultMap.has(inc.id) ? inc.id : keyToId.get(k);
    if (!matchedId) {
      const resolvedParent = inc.parentId ? folderIdRemap.get(inc.parentId) || inc.parentId : null;
      const inserted = { ...inc, parentId: resolvedParent };
      resultMap.set(inserted.id, inserted);
      keyToId.set(k, inserted.id);
    } else {
      folderIdRemap.set(inc.id, matchedId);
      const ex = resultMap.get(matchedId)!;
      const preferInc = inc.updatedAt > ex.updatedAt;
      const mergedAliases = Array.from(
        new Set([...(ex.aliases || []), ...(inc.aliases || [])])
      );
      resultMap.set(matchedId, {
        ...(preferInc ? inc : ex),
        id: ex.id,
        parentId: ex.parentId || (inc.parentId ? folderIdRemap.get(inc.parentId) || inc.parentId : null),
        ...(mergedAliases.length > 0 ? { aliases: mergedAliases } : {}),
        description: preferInc ? inc.description || ex.description : ex.description || inc.description,
        updatedAt: Math.max(ex.updatedAt, inc.updatedAt),
      });
    }
  }

  return Array.from(resultMap.values());
}

export function mergeEntryFolderLinksForRestore(
  existing: VocabularyEntryFolderLink[],
  incoming: VocabularyEntryFolderLink[],
  entryIdRemap: Map<string, string>,
  folderIdRemap: Map<string, string>,
  validFolderIds?: Set<string>
): VocabularyEntryFolderLink[] {
  const map = new Map<string, VocabularyEntryFolderLink>();
  const add = (link: VocabularyEntryFolderLink, remap: boolean) => {
    const entryId = (remap ? entryIdRemap.get(link.entryId) : undefined) || link.entryId;
    const folderId = (remap ? folderIdRemap.get(link.folderId) : undefined) || link.folderId;
    if (!entryId || !folderId) return;
    if (validFolderIds && !validFolderIds.has(folderId)) return;
    const key = `${entryId}|${folderId}`;
    const cur = map.get(key);
    if (!cur) {
      map.set(key, {
        entryId,
        folderId,
        isPrimary: Boolean(link.isPrimary),
        ...(link.folderNote ? { folderNote: link.folderNote } : {}),
        assignedAt: link.assignedAt || Date.now(),
      });
    } else {
      map.set(key, {
        entryId,
        folderId,
        isPrimary: Boolean(cur.isPrimary || link.isPrimary),
        ...(cur.folderNote || link.folderNote
          ? { folderNote: cur.folderNote || link.folderNote }
          : {}),
        assignedAt: Math.min(cur.assignedAt || Date.now(), link.assignedAt || Date.now()),
      });
    }
  };
  for (const l of existing) add(l, false);
  for (const l of incoming) add(l, true);
  return Array.from(map.values());
}
