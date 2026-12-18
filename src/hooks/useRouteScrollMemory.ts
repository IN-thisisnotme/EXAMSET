import { useEffect, useLayoutEffect, useRef } from 'react';
import {
  applyRestoredScrollSnapshot,
  captureViewportScrollSnapshot,
  clearRouteScroll,
  consumeRouteNavigationIntent,
  getRouteScroll,
  type RouteScrollRecord,
  saveRouteScroll,
} from '../utils/routeScrollMemory';

export interface UseRouteScrollMemoryOptions {
  routeKey: string;
  filterSignature?: string;
  enabled?: boolean;
  contentReady?: boolean;
  onBeforeProgrammaticScroll?: (targetScrollY: number) => void;
}

export function useRouteScrollMemory({
  routeKey,
  filterSignature = '',
  enabled = true,
  contentReady = true,
  onBeforeProgrammaticScroll,
}: UseRouteScrollMemoryOptions): void {
  const activeRouteKeyRef = useRef<string>(routeKey);
  const filterSigRef = useRef<string>(filterSignature);
  const enabledRef = useRef<boolean>(enabled);
  const stableSnapshotRef = useRef<RouteScrollRecord>({
    scrollY: 0,
    anchorId: null,
    anchorViewportDelta: 0,
    filterSignature,
    updatedAt: Date.now(),
  });
  const isReflowingRef = useRef<boolean>(false);
  const reflowTimerRef = useRef<number | null>(null);
  const scrollRafRef = useRef<number | null>(null);
  const restoreRafIdsRef = useRef<number[]>([]);
  const onBeforeScrollRef = useRef(onBeforeProgrammaticScroll);
  onBeforeScrollRef.current = onBeforeProgrammaticScroll;

  const prevRouteAndFilterRef = useRef<{ routeKey: string; filterSignature: string } | null>(null);

  const cancelPendingRestore = () => {
    if (typeof window === 'undefined') return;
    for (const id of restoreRafIdsRef.current) {
      window.cancelAnimationFrame(id);
    }
    restoreRafIdsRef.current = [];
  };

  // Flush outgoing route snapshot synchronously before routeKey mutates
  if (activeRouteKeyRef.current !== routeKey && enabledRef.current && typeof window !== 'undefined') {
    const outgoingKey = activeRouteKeyRef.current;
    const outgoingFilter = filterSigRef.current;
    if (outgoingKey) {
      const liveSnap = captureViewportScrollSnapshot(outgoingFilter);
      saveRouteScroll(outgoingKey, liveSnap);
    }
  }
  activeRouteKeyRef.current = routeKey;
  filterSigRef.current = filterSignature;
  enabledRef.current = enabled;

  // Passive scroll listener keeps current routeKey snapshot fresh
  useEffect(() => {
    if (!enabled || !routeKey || typeof window === 'undefined') return;

    const recordLiveScroll = () => {
      scrollRafRef.current = null;
      if (isReflowingRef.current) return;
      const snap = captureViewportScrollSnapshot(filterSigRef.current);
      stableSnapshotRef.current = snap;
      saveRouteScroll(routeKey, snap);
    };

    const onScroll = () => {
      if (isReflowingRef.current) return;
      if (scrollRafRef.current !== null) return;
      scrollRafRef.current = window.requestAnimationFrame(recordLiveScroll);
    };

    window.addEventListener('scroll', onScroll, { passive: true });
    return () => {
      window.removeEventListener('scroll', onScroll);
      if (scrollRafRef.current !== null) {
        window.cancelAnimationFrame(scrollRafRef.current);
        scrollRafRef.current = null;
      }
      // Persist latest known snapshot on unmount if not mid-reflow
      if (!isReflowingRef.current) {
        saveRouteScroll(routeKey, stableSnapshotRef.current);
      }
    };
  }, [enabled, routeKey]);

  // Restore scroll on route change / initial mount, or reset cleanly on forward navigation & filter change
  useLayoutEffect(() => {
    if (!enabled || !routeKey || !contentReady || typeof window === 'undefined') return;

    const prev = prevRouteAndFilterRef.current;
    const isSameRouteFilterChange =
      prev !== null &&
      prev.routeKey === routeKey &&
      prev.filterSignature !== filterSignature;

    prevRouteAndFilterRef.current = { routeKey, filterSignature };
    cancelPendingRestore();

    if (isSameRouteFilterChange) {
      clearRouteScroll(routeKey);
      stableSnapshotRef.current = {
        scrollY: 0,
        anchorId: null,
        anchorViewportDelta: 0,
        filterSignature,
        updatedAt: Date.now(),
      };
      if ((window.scrollY || 0) > 80) {
        onBeforeScrollRef.current?.(0);
        window.scrollTo({ top: 0, behavior: 'auto' });
      }
      return;
    }

    const intent = consumeRouteNavigationIntent(routeKey);
    if (intent === 'FORWARD') {
      clearRouteScroll(routeKey);
      stableSnapshotRef.current = {
        scrollY: 0,
        anchorId: null,
        anchorViewportDelta: 0,
        filterSignature,
        updatedAt: Date.now(),
      };
      onBeforeScrollRef.current?.(0);
      window.scrollTo({ top: 0, behavior: 'auto' });
      return;
    }

    const saved = getRouteScroll(routeKey, filterSignature);
    if (!saved) {
      // Unvisited route: reset scroll so tall previous view doesn't carry over
      stableSnapshotRef.current = {
        scrollY: 0,
        anchorId: null,
        anchorViewportDelta: 0,
        filterSignature,
        updatedAt: Date.now(),
      };
      if ((window.scrollY || 0) > 0) {
        onBeforeScrollRef.current?.(0);
        window.scrollTo({ top: 0, behavior: 'auto' });
      }
      return;
    }

    stableSnapshotRef.current = saved;
    isReflowingRef.current = true;

    const raf1 = window.requestAnimationFrame(() => {
      const raf2 = window.requestAnimationFrame(() => {
        applyRestoredScrollSnapshot(saved, {
          alignAnchorTopOnReflow: false,
          onBeforeScroll: (y) => onBeforeScrollRef.current?.(y),
        });
        const liveAfter = captureViewportScrollSnapshot(filterSigRef.current);
        stableSnapshotRef.current = liveAfter;
        saveRouteScroll(routeKey, liveAfter);
        isReflowingRef.current = false;
      });
      restoreRafIdsRef.current.push(raf2);
    });
    restoreRafIdsRef.current.push(raf1);

    return () => {
      cancelPendingRestore();
      isReflowingRef.current = false;
    };
  }, [enabled, routeKey, filterSignature, contentReady]);

  // Rotation & responsive breakpoint reflow: preserve topmost visible card anchor
  useEffect(() => {
    if (!enabled || !routeKey || typeof window === 'undefined') return;

    let lastWidth = window.innerWidth;
    let wasLandscape = window.innerWidth > window.innerHeight;

    const scheduleAnchorRealign = () => {
      isReflowingRef.current = true;
      if (reflowTimerRef.current !== null) {
        window.clearTimeout(reflowTimerRef.current);
      }
      const snapToHold = stableSnapshotRef.current;

      const performAlign = () => {
        if (snapToHold.scrollY <= 12) {
          isReflowingRef.current = false;
          return;
        }
        applyRestoredScrollSnapshot(snapToHold, {
          alignAnchorTopOnReflow: true,
          onBeforeScroll: (y) => onBeforeScrollRef.current?.(y),
        });
        const settled = captureViewportScrollSnapshot(filterSigRef.current);
        stableSnapshotRef.current = settled;
        saveRouteScroll(routeKey, settled);
        isReflowingRef.current = false;
      };

      const rafA = window.requestAnimationFrame(() => {
        const rafB = window.requestAnimationFrame(() => {
          performAlign();
        });
        restoreRafIdsRef.current.push(rafB);
      });
      restoreRafIdsRef.current.push(rafA);

      // Secondary settle pass for slow mobile Chrome address bar + grid reflow transitions
      reflowTimerRef.current = window.setTimeout(() => {
        reflowTimerRef.current = null;
        if (snapToHold.scrollY <= 12) return;
        applyRestoredScrollSnapshot(snapToHold, {
          alignAnchorTopOnReflow: true,
          onBeforeScroll: (y) => onBeforeScrollRef.current?.(y),
        });
        const settled = captureViewportScrollSnapshot(filterSigRef.current);
        stableSnapshotRef.current = settled;
        saveRouteScroll(routeKey, settled);
        isReflowingRef.current = false;
      }, 140);
    };

    const onResize = () => {
      const nextWidth = window.innerWidth;
      const isLandscapeNow = window.innerWidth > window.innerHeight;
      const widthDelta = Math.abs(nextWidth - lastWidth);
      const orientationChanged = isLandscapeNow !== wasLandscape;

      // Ignore pure height-only soft keyboard resizes where width stays unchanged
      if (!orientationChanged && widthDelta < 24) {
        return;
      }

      lastWidth = nextWidth;
      wasLandscape = isLandscapeNow;
      scheduleAnchorRealign();
    };

    const onOrientationChange = () => {
      lastWidth = window.innerWidth;
      wasLandscape = window.innerWidth > window.innerHeight;
      scheduleAnchorRealign();
    };

    window.addEventListener('resize', onResize, { passive: true });
    window.addEventListener('orientationchange', onOrientationChange);
    return () => {
      window.removeEventListener('resize', onResize);
      window.removeEventListener('orientationchange', onOrientationChange);
      if (reflowTimerRef.current !== null) {
        window.clearTimeout(reflowTimerRef.current);
        reflowTimerRef.current = null;
      }
    };
  }, [enabled, routeKey]);
}
