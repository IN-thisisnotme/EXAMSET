export interface RouteScrollRecord {
  scrollY: number;
  anchorId: string | null;
  anchorViewportDelta: number;
  filterSignature: string;
  updatedAt: number;
}

export type RouteNavigationIntent = 'FORWARD' | 'BACK' | 'TAB_RESTORE';

const STORAGE_KEY = 'examset.routeScrollMemory.v1';
const MAX_ROUTE_ENTRIES = 64;

const memoryStore = new Map<string, RouteScrollRecord>();
const intentByRouteKey = new Map<string, RouteNavigationIntent>();
let hydratedFromStorage = false;

function hasDom(): boolean {
  return typeof window !== 'undefined' && typeof document !== 'undefined';
}

function hydrateOnce(): void {
  if (hydratedFromStorage) return;
  hydratedFromStorage = true;
  if (typeof window === 'undefined') return;
  try {
    const raw = window.sessionStorage?.getItem(STORAGE_KEY);
    if (!raw) return;
    const parsed = JSON.parse(raw) as unknown;
    if (!Array.isArray(parsed)) return;
    for (const entry of parsed) {
      if (
        Array.isArray(entry) &&
        entry.length === 2 &&
        typeof entry[0] === 'string' &&
        entry[1] &&
        typeof entry[1] === 'object'
      ) {
        const rec = entry[1] as Partial<RouteScrollRecord>;
        if (typeof rec.scrollY === 'number' && Number.isFinite(rec.scrollY)) {
          memoryStore.set(entry[0], {
            scrollY: Math.max(0, rec.scrollY),
            anchorId: typeof rec.anchorId === 'string' ? rec.anchorId : null,
            anchorViewportDelta:
              typeof rec.anchorViewportDelta === 'number' &&
              Number.isFinite(rec.anchorViewportDelta)
                ? rec.anchorViewportDelta
                : 0,
            filterSignature: typeof rec.filterSignature === 'string' ? rec.filterSignature : '',
            updatedAt: typeof rec.updatedAt === 'number' ? rec.updatedAt : Date.now(),
          });
        }
      }
    }
    enforceCapacity();
  } catch {
    // Ignore storage access errors (e.g. sandboxed contexts / quota limits)
  }
}

function persistStore(): void {
  if (typeof window === 'undefined') return;
  try {
    const serialized = JSON.stringify(Array.from(memoryStore.entries()));
    window.sessionStorage?.setItem(STORAGE_KEY, serialized);
  } catch {
    // Ignore storage quota or restricted-context failures
  }
}

function enforceCapacity(): void {
  while (memoryStore.size > MAX_ROUTE_ENTRIES) {
    const oldestKey = memoryStore.keys().next().value;
    if (oldestKey === undefined) break;
    memoryStore.delete(oldestKey);
  }
}

export function saveRouteScroll(routeKey: string, record: RouteScrollRecord): void {
  if (!routeKey) return;
  hydrateOnce();
  if (memoryStore.has(routeKey)) {
    memoryStore.delete(routeKey);
  }
  memoryStore.set(routeKey, {
    scrollY: Math.max(0, Math.round(record.scrollY)),
    anchorId: record.anchorId || null,
    anchorViewportDelta: Math.round(record.anchorViewportDelta || 0),
    filterSignature: record.filterSignature || '',
    updatedAt: record.updatedAt || Date.now(),
  });
  enforceCapacity();
  persistStore();
}

export function getRouteScroll(
  routeKey: string,
  expectedFilterSignature?: string
): RouteScrollRecord | null {
  if (!routeKey) return null;
  hydrateOnce();
  const existing = memoryStore.get(routeKey);
  if (!existing) return null;
  if (
    expectedFilterSignature !== undefined &&
    existing.filterSignature !== expectedFilterSignature
  ) {
    memoryStore.delete(routeKey);
    persistStore();
    return null;
  }
  // Touch LRU order on read
  memoryStore.delete(routeKey);
  memoryStore.set(routeKey, existing);
  return existing;
}

export function clearRouteScroll(routeKey: string): void {
  if (!routeKey) return;
  hydrateOnce();
  if (memoryStore.delete(routeKey)) {
    persistStore();
  }
}

export function clearRouteScrollPrefix(prefix: string): void {
  if (!prefix) return;
  hydrateOnce();
  let changed = false;
  for (const key of Array.from(memoryStore.keys())) {
    if (key.startsWith(prefix)) {
      memoryStore.delete(key);
      changed = true;
    }
  }
  if (changed) persistStore();
}

export function clearAllRouteScrollMemory(): void {
  memoryStore.clear();
  intentByRouteKey.clear();
  hydratedFromStorage = true;
  if (typeof window !== 'undefined') {
    try {
      window.sessionStorage?.removeItem(STORAGE_KEY);
    } catch {
      // Ignore storage errors
    }
  }
}

export function getRouteScrollMemorySize(): number {
  hydrateOnce();
  return memoryStore.size;
}

export function markRouteForward(routeKey: string): void {
  if (!routeKey) return;
  intentByRouteKey.set(routeKey, 'FORWARD');
  clearRouteScroll(routeKey);
}

export function markRouteBack(routeKey: string): void {
  if (!routeKey) return;
  intentByRouteKey.set(routeKey, 'BACK');
}

export function markRouteTabRestore(routeKey: string): void {
  if (!routeKey) return;
  intentByRouteKey.set(routeKey, 'TAB_RESTORE');
}

export function consumeRouteNavigationIntent(routeKey: string): RouteNavigationIntent | null {
  if (!routeKey) return null;
  const intent = intentByRouteKey.get(routeKey) || null;
  if (intent) {
    intentByRouteKey.delete(routeKey);
  }
  return intent;
}

export function measureStickyHeaderOffsetPx(): number {
  if (!hasDom()) return 0;
  let bottomEdge = 0;
  const stickyHeaders = document.querySelectorAll<HTMLElement>('[data-sticky-header]');
  for (const el of stickyHeaders) {
    const rect = el.getBoundingClientRect();
    if (rect.width === 0 || rect.height === 0) continue;
    // Only count top-pinned headers currently near the top edge
    if (rect.top <= 8 && rect.bottom > bottomEdge) {
      bottomEdge = rect.bottom;
    }
  }
  if (bottomEdge <= 0) return 0;
  return Math.min(260, Math.max(0, Math.round(bottomEdge + 8)));
}

function findAnchorElement(anchorId: string): HTMLElement | null {
  if (!hasDom() || !anchorId) return null;
  const candidates = document.querySelectorAll<HTMLElement>('[data-scroll-anchor]');
  for (const el of candidates) {
    if (el.getAttribute('data-scroll-anchor') === anchorId) {
      const rect = el.getBoundingClientRect();
      if (rect.width > 0 || rect.height > 0) {
        return el;
      }
    }
  }
  return null;
}

export function captureViewportScrollSnapshot(
  filterSignature: string = '',
  rootEl?: HTMLElement | null
): RouteScrollRecord {
  if (!hasDom()) {
    return {
      scrollY: 0,
      anchorId: null,
      anchorViewportDelta: 0,
      filterSignature,
      updatedAt: Date.now(),
    };
  }
  const scrollY = Math.max(0, window.scrollY || window.pageYOffset || 0);
  const headerOffset = measureStickyHeaderOffsetPx();
  const container: Document | HTMLElement = rootEl || document;
  const anchors = container.querySelectorAll<HTMLElement>('[data-scroll-anchor]');

  let bestAnchorId: string | null = null;
  let bestAnchorDelta = 0;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const el of anchors) {
    const id = el.getAttribute('data-scroll-anchor');
    if (!id) continue;
    const rect = el.getBoundingClientRect();
    if (rect.width === 0 && rect.height === 0) continue;
    // Skip elements completely above the visible area below sticky header
    if (rect.bottom <= headerOffset + 4) continue;

    // Prefer the card crossing the top reading line, else closest card below it
    const distanceBelowHeader = rect.top - headerOffset;
    const score = distanceBelowHeader <= 0 ? Math.abs(distanceBelowHeader) * 0.5 : distanceBelowHeader;
    if (score < bestScore) {
      bestScore = score;
      bestAnchorId = id;
      bestAnchorDelta = Math.round(distanceBelowHeader);
      // Fast exit when an element starts right at or just above the top line
      if (distanceBelowHeader >= -rect.height && distanceBelowHeader <= 16) {
        break;
      }
    }
  }

  return {
    scrollY: Math.round(scrollY),
    anchorId: bestAnchorId,
    anchorViewportDelta: bestAnchorDelta,
    filterSignature,
    updatedAt: Date.now(),
  };
}

export function captureAndSaveRouteScroll(
  routeKey: string,
  filterSignature: string = '',
  rootEl?: HTMLElement | null
): RouteScrollRecord | null {
  if (!routeKey) return null;
  const snap = captureViewportScrollSnapshot(filterSignature, rootEl);
  saveRouteScroll(routeKey, snap);
  return snap;
}

export function applyRestoredScrollSnapshot(
  snapshot: RouteScrollRecord,
  options?: {
    alignAnchorTopOnReflow?: boolean;
    onBeforeScroll?: (targetScrollY: number) => void;
  }
): number {
  if (!hasDom()) return 0;
  const maxScrollY = Math.max(
    0,
    (document.documentElement?.scrollHeight || document.body?.scrollHeight || 0) - window.innerHeight
  );
  const currentScrollY = Math.max(0, window.scrollY || window.pageYOffset || 0);
  const headerOffset = measureStickyHeaderOffsetPx();

  let targetY = Math.min(maxScrollY, Math.max(0, snapshot.scrollY));

  if (snapshot.anchorId) {
    const anchorEl = findAnchorElement(snapshot.anchorId);
    if (anchorEl) {
      const rect = anchorEl.getBoundingClientRect();
      let desiredDelta = snapshot.anchorViewportDelta;
      if (options?.alignAnchorTopOnReflow) {
        // Keep the anchored card visible below the sticky header even if card height shrank in landscape
        const maxPartialPast = -Math.max(0, Math.min(48, Math.floor(rect.height * 0.3)));
        desiredDelta = Math.max(maxPartialPast, Math.min(16, desiredDelta));
      }
      const computedY = currentScrollY + rect.top - (headerOffset + desiredDelta);
      targetY = Math.min(maxScrollY, Math.max(0, Math.round(computedY)));
    }
  }

  options?.onBeforeScroll?.(targetY);
  window.scrollTo({ top: targetY, behavior: 'auto' });
  return targetY;
}
