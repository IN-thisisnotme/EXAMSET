const LAST_BUILD_ID_KEY = 'examset_last_build_id_v1';
const ROUTE_SCROLL_MEMORY_KEY = 'examset.routeScrollMemory.v1';

function resolveCurrentBuildId(): string {
  try {
    return typeof __APP_BUILD_ID__ !== 'undefined' && __APP_BUILD_ID__
      ? String(__APP_BUILD_ID__)
      : '';
  } catch {
    return '';
  }
}

/**
 * Clears stale Web caches (CacheStorage, legacy Service Worker registrations, and transient
 * route scroll memory) whenever the deployed Vite build ID changes, without touching
 * IndexedDB, localStorage user data, or OAuth sessionStorage tokens.
 */
export async function decacheWebAppOnUpdate(): Promise<boolean> {
  if (typeof window === 'undefined') return false;
  const currentBuildId = resolveCurrentBuildId();
  if (!currentBuildId) return false;

  try {
    const previousBuildId = window.localStorage?.getItem(LAST_BUILD_ID_KEY) || '';
    if (previousBuildId === currentBuildId) {
      return false;
    }

    window.localStorage?.setItem(LAST_BUILD_ID_KEY, currentBuildId);
    try {
      window.sessionStorage?.removeItem(ROUTE_SCROLL_MEMORY_KEY);
    } catch {
      // Ignore restricted storage contexts
    }

    if (window.location?.protocol !== 'file:') {
      if ('serviceWorker' in navigator && navigator.serviceWorker?.getRegistrations) {
        try {
          const registrations = await navigator.serviceWorker.getRegistrations();
          await Promise.all(registrations.map((reg) => reg.unregister().catch(() => false)));
        } catch {
          // Ignore serviceWorker access errors
        }
      }

      if ('caches' in window && window.caches?.keys) {
        try {
          const cacheNames = await window.caches.keys();
          await Promise.all(cacheNames.map((name) => window.caches.delete(name).catch(() => false)));
        } catch {
          // Ignore CacheStorage errors
        }
      }
    }

    return true;
  } catch {
    return false;
  }
}
