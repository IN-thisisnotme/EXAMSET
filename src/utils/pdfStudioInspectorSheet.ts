/**
 * Chunk 4B-2c (Web): pure rules for the phone bottom-sheet inspector.
 *
 * Mirrors the Android `PdfStudioNavigationDrawer.kt` behaviour:
 *  - widths below 720 css px use a bottom sheet; wider viewports keep the right sidebar,
 *  - the sheet is capped at 560 px wide and centred,
 *  - dragging the header down past a distance or flick velocity closes it,
 *  - the on-screen keyboard raises the sheet's bottom padding.
 *
 * No DOM access here so the rules can be unit-tested under `node:test`.
 */

/** Below this viewport width (css px) the inspector renders as a bottom sheet. */
export const INSPECTOR_PHONE_MAX_WIDTH_PX = 720;

/** The sheet never grows wider than this, so landscape phones stay readable. */
export const INSPECTOR_SHEET_MAX_WIDTH_PX = 560;

/** Downward drag distance (px) that closes the sheet on release. */
export const INSPECTOR_SWIPE_CLOSE_DISTANCE_PX = 96;

/** Downward flick velocity (px/ms) that closes the sheet on release, with a small minimum drag. */
export const INSPECTOR_SWIPE_CLOSE_VELOCITY_PX_PER_MS = 0.6;

/** Minimum drag (px) before a flick counts, so a tap with jitter never closes the sheet. */
export const INSPECTOR_SWIPE_FLICK_MIN_DISTANCE_PX = 24;

/** Media query string matching phone-width viewports. */
export const INSPECTOR_PHONE_MEDIA_QUERY = `(max-width: ${INSPECTOR_PHONE_MAX_WIDTH_PX - 0.02}px)`;

/** True when a viewport of `widthPx` css pixels should use the bottom sheet. */
export function isPhoneInspectorWidth(widthPx: number): boolean {
  return Number.isFinite(widthPx) && widthPx > 0 && widthPx < INSPECTOR_PHONE_MAX_WIDTH_PX;
}

/** Sheet width (css px) for a viewport: full width up to the cap. */
export function inspectorSheetWidthPx(viewportWidthPx: number): number {
  if (!Number.isFinite(viewportWidthPx) || viewportWidthPx <= 0) return INSPECTOR_SHEET_MAX_WIDTH_PX;
  return Math.min(viewportWidthPx, INSPECTOR_SHEET_MAX_WIDTH_PX);
}

/** Only downward movement translates the sheet; upward drags are ignored (no rubber-banding). */
export function clampSheetDrag(deltaYPx: number): number {
  if (!Number.isFinite(deltaYPx)) return 0;
  return Math.max(0, deltaYPx);
}

/**
 * Decide whether a finished header drag should close the sheet.
 * @param deltaYPx   total downward travel since pointer-down (positive = down)
 * @param elapsedMs  time since pointer-down
 */
export function shouldCloseOnSwipe(deltaYPx: number, elapsedMs: number): boolean {
  const dy = clampSheetDrag(deltaYPx);
  if (dy >= INSPECTOR_SWIPE_CLOSE_DISTANCE_PX) return true;
  if (dy < INSPECTOR_SWIPE_FLICK_MIN_DISTANCE_PX) return false;
  const ms = Number.isFinite(elapsedMs) && elapsedMs > 0 ? elapsedMs : 1;
  return dy / ms >= INSPECTOR_SWIPE_CLOSE_VELOCITY_PX_PER_MS;
}

/**
 * Extra bottom padding (px) needed so the focused field stays above the on-screen keyboard.
 * `layoutHeightPx` is `window.innerHeight`; the visual viewport shrinks when a keyboard opens.
 */
export function keyboardInsetPx(
  layoutHeightPx: number,
  visualViewportHeightPx: number,
  visualViewportOffsetTopPx = 0
): number {
  if (![layoutHeightPx, visualViewportHeightPx, visualViewportOffsetTopPx].every(Number.isFinite)) return 0;
  const inset = layoutHeightPx - visualViewportHeightPx - visualViewportOffsetTopPx;
  // Ignore tiny differences (browser chrome collapsing) that are not a keyboard.
  return inset > 80 ? Math.round(inset) : 0;
}
