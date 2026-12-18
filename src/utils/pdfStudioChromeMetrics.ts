/**
 * Chunk 4C-4 (Web): compact chrome retune, mirroring the Android retune of 2026-12-17.
 *
 * Sizes were estimated from the Flexcil reference screenshots. Hit areas on these three surfaces are
 * intentionally below 44px (as in the reference). They stay above the WCAG 2.2 SC 2.5.8 (AA) minimum of
 * 24 css px, and every control keeps its aria-label / title.
 *
 * Tailwind needs literal class names, so the matching `h-[..]` / `min-w-[..]` classes in
 * `PdfStudioTabStrip.tsx` are written out by hand; `tests/pdfStudioCompactChrome.test.ts` checks that
 * the classes and these constants agree.
 */

/** Top command bar: height and button size (Android: 36dp, buttons 40x36dp). */
export const TOP_COMMAND_BAR_HEIGHT_PX = 36;
export const TOP_COMMAND_BAR_BUTTON_WIDTH_PX = 40;

/** Document tab strip: height and button size (Android: 34dp, buttons 36x34dp). */
export const TAB_STRIP_HEIGHT_PX = 34;
export const TAB_STRIP_BUTTON_WIDTH_PX = 36;

/** Visual tab capsule inside the strip, leaving a 3px hit-slop corridor above and below. */
export const TAB_CAPSULE_HEIGHT_PX = 28;
export const TAB_HIT_SLOP_PX = (TAB_STRIP_HEIGHT_PX - TAB_CAPSULE_HEIGHT_PX) / 2;

/** Floating annotation toolbar (Android: 40dp cross axis x 30dp cell). */
export const COMPACT_TOOLBAR_CROSS_AXIS_PX = 40;
export const COMPACT_TOOLBAR_CELL_PX = 30;

/** Lowest hit size these surfaces may ever use (WCAG 2.2 SC 2.5.8 AA). */
export const MIN_ACCESSIBLE_TARGET_PX = 24;
