# MASTER ENGINEERING AND PRODUCT DEVELOPMENT PROMPT
## EXAMSET PDF STUDIO — STAGE 4A THROUGH STAGE 7F (REVISION 3: FLEXCIL-FIDELITY + MULTI-FORMAT EDITION)
### Complete Android + Web Development Roadmap | Flexcil-Inspired Professional PDF & Document Study Environment

---

# REVISION 3 SUMMARY (OPTION 1 MERGED SPECIFICATION)

This specification consolidates Revision 2 with screenshot-verified Flexcil UI refinements, the dark thumbnail Library, multi-format support (`.pdf`, `.epub`/eBooks, `.md`), and cross-platform pressure-sensitive pen annotations:

| Update | Where |
|---|---|
| Chrome budget: max two persistent bars (`<= 12%` height) + unified `v` collapse mode (`>= 95%` canvas) | Section 3.6, 4B, 4B-1b |
| Strict icon-only discipline everywhere (`Icon + Text` allowed in Navigation Sidebar only) | Section 3.2, 3.5, 4B-3 |
| Feature-weight rule & Flexcil visual-fidelity gate (`>= 9/10` average, no item `< 8`) | Section 3.7, 3.8, 4L |
| Chunk-size cap (`<= ~8` top-level sub-items per chunk) | Section 3.9 |
| Android true full-screen immersion (status + nav bar hidden, preserved across `Dialog`/`ModalBottomSheet`) + honest Web `100dvh`/Fullscreen API parity | 4B-1b |
| Exact Tab Switcher sheet (`^ Hide Tab Bar`, thumbnails, clean titles, `Close Other Tabs`, `Close all tabs`) | 4B-1b |
| Dark Flexcil Documents Library (3-col thumbnails, favorite star, mic badge, extensionless titles, `All v`, Sort, Grid/List, Speed-Dial `+` FAB) | 4B-3 |
| Scrollable/collapsible 2D XY Floating Capsule (presets + `+ Add` + direct icons) with Top-Bar `Undo` | 4C, 4F-1 |
| Multi-format reader support: `.md` Markdown, `.epub` & open eBooks (cover thumbnails, ZIP-slip/bomb protection, XSS sanitization, clear DRM notice) | 4D-2 |
| Cross-platform Flexcil Pressure & Velocity-Taper Ink Engine (Android + Web hardware stylus pressure + smooth velocity taper fallback) | 4E, 4F-1, 7A |
| `4B-1` split into `4B-1a`, `4B-1b`, `4B-1c`, `4B-2`; `4F` split into `4F-1`, `4F-2`, `4F-3` | Stage 4 |
| Secondary PDF popup consolidated into `4K` (extending existing Stage 2E `PdfStudioSecondarySplitPane`) | 4D-1, 4K |
| OCR-to-flashcard/MCQ contradiction resolved; Follow Mode default OFF; `11–12sp` HUD minimum | 4B-1a, 4B-2, 4I, 4J |

**Stage 4 Order:** `4A` → `4B` → `4B-1a` → `4B-1b` → `4B-1c` → `4B-2` → `4B-3` → `4C` → `4D-1` → `4D-2` → `4E` → `4F-1` → `4F-2` → `4F-3` → `4G` → `4H` → `4I` → `4J` → `4K` → `4L`.

---

# 1. YOUR ROLE AND OVERALL OBJECTIVE

Act as a senior cross-platform software architect, Android Jetpack Compose engineer, React/TypeScript engineer, PDF/document rendering specialist, UX/UI designer, database engineer, security engineer, and quality assurance specialist.

Your responsibility is to develop ExamSet PDF Studio into a modern, minimal, high-workability reading, annotation, audio-study, and knowledge-management environment across Android and Web.

The supplied Flexcil reference screenshots are the primary visual reference for both the **Reader** and the **Documents Library**:

- Minimalistic, distraction-free interface with maximum document canvas.
- Compact top utility bar (`44dp`) and document tabs (`36dp`), plus one-tap full collapse (`v`) into translucent corner controls.
- Icon-only primary controls everywhere (`Icon + Text` permitted in the Navigation Sidebar/Drawer only).
- Elegant dark charcoal reader chrome (`#14161A` / `#1B1F26`) with restrained amber accent (`#F59E0B`).
- True full-screen Android reading (status bar with clock/battery/Wi-Fi completely hidden even during sheets/dialogs).
- Freely movable 2D XY floating annotation capsule with Flexcil-style pressure-sensitive pens.
- Dark thumbnail Documents Library displaying clean titles without file extensions (`.pdf`, `.epub`, `.md`).
- Integrated audio recording and playback linked to documents and annotations.
- Deep integration with ExamSet's existing UPSC/study ecosystem and Stage 2E split-screen notes.

## 1.1 Existing technical architecture

Inspect the actual repository before implementing any chunk. Verify actual versions, dependencies, schemas, and tests on disk rather than assuming proposed files exist.

**Android**
- Kotlin, Jetpack Compose (Material 3), Room database (v15+), `PdfRenderer`, `PdfStructureParser`, ML Kit OCR, existing Stage 4A/4B components (`PdfReaderTheme.kt`, `PdfStudioReaderSlots.kt`, `PdfStudioTabStrip.kt`, `PdfStudioToolbars.kt`, `PdfStudioFloatingPageHud.kt`, `PdfStudioCanvasView.kt`, `PdfStudioNavigationDrawer.kt`, `PdfStudioScreen.kt`).

**Web**
- React 18, TypeScript, `pdfjs-dist`, IndexedDB (`studyDocsIdbStore.ts`), Tailwind CSS, existing Stage 2E/4A/4B components (`PdfStudioTab.tsx`, `PdfStudioLibraryView.tsx`, `PdfStudioTabStrip.tsx`, `PdfStudioToolbars.tsx`, `PdfStudioFloatingPageHud.tsx`, `PdfStudioSecondarySplitPane.tsx`, `PdfStudioAnnotationCanvas.tsx`, `pdfReaderTheme.ts`).

## 1.2 Mandatory engineering principles

1. Preserve existing working functionality (including all ExamSet Question Set, Exam, MCQ, Vocabulary, and Stage 2E Split Pane flows).
2. Do not duplicate existing functionality unnecessarily.
3. Maintain Android and Web parity; explicitly document honest platform differences where browser/OS APIs differ.
4. Prefer additive, backward-compatible changes and database migrations.
5. Avoid unnecessary dependencies; validate any new library (such as EPUB parsing) for license, security, and APK/bundle size first.
6. Keep original PDF/eBook/Markdown source files protected.
7. Run heavy parsing, thumbnailing, rendering, and ZIP extraction off the main/UI thread.
8. Maintain offline-first functionality wherever possible.
9. Never introduce hardcoded API keys, credentials, or secrets; never log or persist document passwords.
10. Maintain WCAG 2.2 AA accessibility without sacrificing visual minimalism.
11. Verify actual implementation results (builds, unit/UI tests, screenshots) before reporting success.

---

# 2. MASTER DEVELOPMENT ARCHITECTURE

| Stage | Main objective | Chunks |
|---|---|---|
| Stage 4 | Flexcil-grade reader, dark thumbnail library, multi-format (`.pdf`/`.epub`/`.md`), pressure-sensitive annotations, audio, split workspace | `4A`, `4B`, `4B-1a–c`, `4B-2`, `4B-3`, `4C`, `4D-1`, `4D-2`, `4E`, `4F-1–3`, `4G–4L` |
| Stage 5 | PDF management, multi-format export, true redaction, and printing | `5A–5E` |
| Stage 6 | ExamSet UPSC integration, Revision Book analytics, cross-platform Backup Vault, golden parity | `6A–6E` |
| Stage 7 | Advanced stylus tilt/hover, offline summariser, SM-2 spaced repetition, knowledge graph, voice/TTS, diagnostics | `7A–7F` |

## Sequential implementation rule

Treat Stage 4A and Stage 4B as the existing baseline. Verify their actual code and tests, applying Revision 3 adjustments only where the baseline differs, and reporting differences before changing code. Implement **only one chunk at a time**, beginning with `4B-1a`:

1. Inspect existing Android and Web code for the chunk.
2. Prepare a concise plan (files, DB impact, risks, tests) and wait for explicit **"Approved"**.
3. Implement only the approved chunk scope.
4. Run automated tests and builds for Android and Web.
5. Verify responsive visuals and Flexcil visual-fidelity score (`>= 9/10`).
6. Report modified files, honest scores, and any limitations; stop and wait for approval before the next chunk.

---

# STAGE 4 — FLEXCIL-GRADE READER, LIBRARY, MULTI-FORMAT, PRESSURE ANNOTATIONS & AUDIO WORKSPACE

Every chunk in Stage 4 must satisfy Sections `3.6–3.9` (chrome budget, feature-weight rule, Flexcil fidelity gate `>= 9/10`, and chunk-size cap).

## CHUNK 4A — Independent Full-Bleed Reader Shell and Charcoal Design System (Baseline + Density Retrofit)

**Objective:** Establish a dedicated reading environment that maximizes screen area and removes global ExamSet navigation chrome while a document is open.

### A. Independent reader shell
- **Android:** Use authoritative active-document state to hide ExamSet top bar, bottom navigation, navigation rail, and outer card framing; restore standard ExamSet chrome on returning to Library.
- **Web:** Hide `AppTopHeader`, `DesktopNavigationRail`, `MobileBottomNav`, and outer framing in a full-viewport (`100dvh`) layout; restore cleanly on exit.

### B. Charcoal reader design system & density tokens
| Token | Charcoal (Default) | Light Chrome (Optional, off by default) |
|---|---|---|
| Reader background | `#14161A` | `#F4F5F7` |
| Elevated surfaces | `#1B1F26` | `#FFFFFF` |
| Borders and dividers | `#282E38` | `#DDE1E7` |
| Primary text | `#F3F5F8` | `#14161A` |
| Secondary text | `#A8B1BF` | `#5B6472` |
| Active accent | `#F59E0B` / `#FBBF24` | Accessible amber (`>= 3:1` UI, `>= 4.5:1` text) |

Density tokens (single source of truth):
- `topBarHeight = 44dp`, `tabStripHeight = 36dp`, `iconSize = 22dp`, `minTouchTarget = 48dp`, `spacingUnit = 4dp`, `overlayMinTextSize = 11sp`.
- Reader chrome preference (`Charcoal`, `Light`, `Follow system`) affects chrome only—never PDF/eBook page appearances (`LIGHT`, `SEPIA`, `DARK`, `HIGH_CONTRAST`).

### C. System insets, back navigation & layout slots
- Maintain `TopChromeSlot`, `DocumentTabsSlot`, `StageOverlayContainer`, `FloatingPageHudSlot`, `BottomDockSlot`.
- Deterministic Back priority closes presentation mode, drawers, rails, and open panels before closing the document.

### Verification
- Android & Web compilation, Back/slot tests, portrait/landscape/tablet check, persistent chrome `<= 12%` of portrait phone height with tabs visible, fidelity score `>= 9/10`.

---

## CHUNK 4B — Flexcil-Minimal Icon Toolbar, Document Tabs & Compact Utility Dock (Baseline + Alignment)

**Objective:** Deliver an icon-first reader workspace matching the supplied Flexcil screenshots.

### A. Top utility toolbar (`44dp` visual height, `48dp` hit targets, icon-only)
- **Left:** Back to Library (`<-`), Grid / Page Overview (`:::`), Read / Annotation Mode toggle (`Book-eye`), Undo (`↶` when in annotation mode or undo available).
- **Right:** Audio Study (`Mic`), Collapse Chrome (`v`), Reader Settings (`Book-Gear` / `⚙`).
- Search lives cleanly inside the bottom-sheet Inspector / Library (`Screenshot 125652`) rather than crowding the top bar.
- Remove ExamSet title, reader hamburger icon, global study timer, and all unnecessary text labels. Every icon carries an accessible description.

### B. Document tab strip (`36dp` visual height)
- Horizontal scrollable tabs with amber active-document underline/text, compact circled `×`, clean extensionless title, and optional pin/lock glyph only when set.
- Preserve existing ExamSet tab capabilities (rename, duplicate, pin/unpin, lock, color tag, tab groups, reopen closed tab, move to split view) via long-press / context menu and the Tab Switcher sheet.
- Library / `+` control at end of strip.

### C. Compact 4-icon utility dock
- Overlay/docked compact dark bar with 4 uncluttered icon slots matching Flexcil (`Layers/Outline/Bookmarks/Annotations Inspector`, `Export & Print`, `Recall Cover`, `More Drawer` — no duplicate Grid button), collapsible completely via the unified `v` collapse toggle (`4B-1b`) or auto-hide option.

### D. Floating page indicator (`14 / 128`)
- Compact translucent bottom-right pill (`11–12sp` text, `48dp` hit target). Tapping expands compact slider, First/Prev/Next/Last, direct numeric entry, and chapter label; collapses automatically on outside tap or idle.

### Verification
- Toolbar controls, tab persistence, HUD jump, phone/tablet responsiveness, persistent chrome `<= 12%`, fidelity score `>= 9/10`.

---

## CHUNK 4B-1a — Reader Continuity, Navigator Reliability & Scroll/HUD Correctness

**Objective:** Fix high-impact reader continuity issues without changing existing document IDs or schemas.

### A. Direct document opening & session restoration
- Open directly onto the document page—never auto-expanding Navigation Drawer, Outline, Bookmarks, or Tab Manager on open.
- Restore last valid page, continuous scroll offset, zoom, and rotation per document tab/session; clamp out-of-range page numbers safely.
- Persist progress on checkpoints and lifecycle transitions (not every scroll pixel); prevent delayed renders or thumbnails from resetting page index to 1.
- Trace `DocumentSessionModel` / `PdfWorkspaceSessionController` / `PdfStudioScreen` (Android) and `usePdfWorkspaceSessions` / `PdfStudioTab` (Web) with a single authoritative current-page source.

### B. Document Navigator & overlay dismissal reliability
- Deterministic open/close; Back dismisses topmost visible panel first; scoped per reader session; guard against stale coroutine/effect callbacks reopening panels after dismissal; restore focus cleanly.

### C. Continuous scroll correctness & auto-fading page HUD
- Attach pages in one continuous, aspect-ratio-safe, virtualized vertical feed without gaps, overlaps, or active-page oscillation.
- Preserve current page when switching between Continuous, Single-Page, and Two-Page Spread modes.
- Page HUD uses `11–12sp` text (`22–24dp` visual pill, `48dp` touch target), shows on meaningful scroll deltas/jumps, fades out after idle, and never permanently reserves page space.

### D. Global font-size & typography preservation (strict non-regression)
- Never alter global ExamSet font-scale preferences, user reading typography tokens, or document text sizes to make chrome smaller. Use dedicated icon/density tokens only.

### E. Verification & gate
- Unit, Robolectric/Compose UI, and Web tests for session restore, clamping, HUD threshold, drawer dismissal, and font-scale non-regression; fidelity `>= 9/10`.

---

## CHUNK 4B-1b — True Full-Screen Immersion, Collapse Mode, Reading Modes & Tab Switcher Sheet

**Objective:** Achieve distraction-free Flexcil immersion across bars, tabs, and modal sheets.

### A. True full-screen immersion & unified `v` Collapse Mode
- **Android:** Hide OS status bar (clock, battery, Wi-Fi) and navigation bar via `WindowInsetsCompat.Type.statusBars()` / `systemBars()` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` inside PDF Studio. **Critically, propagate these system-bar flags to all `Dialog` and `ModalBottomSheet` windows** so the status bar stays hidden even when Pen Config, Tab Switcher, or Inspector opens. Preserve system Back/gestures/IME/accessibility. Do not force immersion outside PDF Studio unless explicitly configured.
- **Web:** Full `100dvh` viewport with safe-area padding and optional user-gesture Fullscreen API (`requestFullscreen`). Clearly state that browsers cannot hide OS status bars without user-triggered Fullscreen API.
- **Unified `v` Collapse-to-Corner-Pills State (`Screenshots 125702 & 125700`):** Tapping `v` hides Top Bar, Tab Strip, and Bottom Dock simultaneously, leaving only tiny translucent floating corner buttons (`<-`, `::`/pen launcher, `Book-eye` top-left; `Mic` badge + expand chevron top-right; `Page X of Y` pill bottom-right) for `>= 95%` pure document area.

### B. Three explicit, independent reading modes
1. **Reading + Annotation:** Annotations visible; floating capsule active; full editing enabled.
2. **Reading Only — Annotation Locked:** Annotations visible; capsule hidden; mutations disabled (no accidental strokes/deletes).
3. **Reading — Hide Annotations:** Annotation rendering hidden completely without deleting or mutating stored data; minimal restore affordance shown.

### C. Tab Switcher sheet & Hide Tab Bar (`Screenshot 125714`)
- Preserve existing horizontal tab strip and add the Flexcil-style Tab Switcher sheet:
  - Top row: **`^ Hide Tab Bar`** toggle (hides/shows tab strip independently without closing tabs).
  - Bulk actions: `Close Other Tabs` and `Close all tabs` (with undo/reopen-closed-tab safety).
  - Scrollable rows showing cover thumbnail + extensionless title + amber active highlight + `×` close per tab.
- Retain tiny discoverable Tab Switcher handle when tab bar is hidden.

### D. Compact audio entry point
- Single top-bar `Mic` icon launches recording/playback sheet; explicit permission + clear live elapsed timer pill (`00:02`) without adding a new persistent bar or Dictate tab.

### E. Verification & gate
- Android immersive + dialog window verification, Web viewport/fullscreen tests, mode independence, tab hide/switch preservation, fidelity `>= 9/10`.

---

## CHUNK 4B-1c — Password-Protected PDF Recovery & Render Failure Diagnostics

**Objective:** Unlock encrypted PDFs safely and make malformed/blank page errors visible and recoverable.

- Detect encryption via actual renderer/import result; show focused password modal keeping tab/session intact; retry without losing state; distinguish bad password, unsupported encryption, malformed PDF, missing file, and renderer crash.
- **Security:** Never persist or log passwords; clear input on unlock/cancel/error; keep unlocked handle in memory only for session.
- **Render recovery:** Never show silent white pages on render failure—render explicit per-page diagnostic + Retry action, preserving document and annotations; compare Android (`PdfRenderer`) and Web (`pdfjs-dist` worker/CORS) diagnostics safely.

---

## CHUNK 4B-2 — Scope Cleanup: OCR Bridge Removal, Dictate Removal & User-Controlled Folders

**Objective:** Remove non-core reader clutter and enforce explicit user folder ownership.

- **Decision Record:** Remove direct OCR-to-MCQ / question-creator workflow from PDF Studio reader (preserving standalone ExamSet MCQ creator and optional user-invoked scanned-PDF text search/accessibility if still used after audit). Keep OCR removed across Stage 4 including `4J`.
- Remove Dictate tab from PDF Studio dock/navigation without breaking unrelated ExamSet voice tools.
- Enforce user-controlled subject folders (explicit assign, move, rename, sort, unfile to Library; never auto-mix documents by generic dictation).

---

## CHUNK 4B-3 — Flexcil Dark Thumbnail Library & Clean Extensionless Naming

**Objective:** Align the Documents Library screen (`Screenshots 141204 & 141206`) with the dark, low-clutter, thumbnail-first workspace across Android and Web.

### A. Minimal dark Library chrome
- Pure dark background (`#14161A` / `#1B1F26`), clean header (`Documents`, Search `🔍`, Multi-select `✓`), centered category/folder filter pill (`All v`), Sort (`≡`), and Grid/List toggle (`☷`).
- Bottom navigation / Navigation Sidebar may use `Icon + Text` (`Documents`, `Recents`, `Folders/Favorites`, `Settings`); action icons elsewhere remain icon-only with accessible labels.

### B. Cover thumbnails & metadata cards
- 3-column adaptive grid (expanding cleanly on tablets/Web) + toggleable list view.
- Each card renders:
  - Actual cached page-1 / cover thumbnail (PDF page 1, eBook cover image, or Markdown preview card) with bounded LRU thumbnail cache.
  - Subtle Favorite star (`★`) top-right and Audio indicator (`🎙`) bottom-right when document-linked recordings exist.
  - **Clean filename without file extension:** Automatically strip `.pdf`, `.epub`, `.md`, `.txt`, `.azw3`, etc. from visible Library cards and reader tab titles (while retaining exact extension/MIME internally in metadata & Doc Info).
  - Compact `v` quick-action anchor + `size · YYYY.MM.DD` row (`390.71 KB · 2026.12.10`).

### C. Speed-Dial `+` FAB & Library actions
- Amber floating `+` Speed Dial expanding to: `New Folder`, `Quick Note`, `New Note` (Markdown/blank notebook), and `Files` (import PDF / EPUB / eBook / `.md`).
- Verification: Thumbnails never block UI thread, extension stripping does not corrupt stored filenames or exports, accessibility labels intact, fidelity `>= 9/10`.

---

## CHUNK 4C — Free 2D XY Floating Annotation Capsule

**Objective:** Replace edge-locked vertical-only toolbars with a freely draggable 2D XY floating Flexcil capsule.

### A. Positioning & collapsed launcher
- Normalized `[0..1]` XY coordinates (`floatingToolbarXNorm`, `floatingToolbarYNorm`), `floatingToolbarOrientation` (Vertical/Horizontal), `floatingToolbarSnapEnabled`, and `isCollapsed` persisted per device class/orientation with safe clamping so it never moves off-screen on rotation or split resize.
- **Collapsed launcher:** Single compact amber-outlined pen circle/pill (`<= 40dp` visual, `48dp` hit target).
- **Expanded capsule (`Screenshots 125641 & 125809`):** Sleek scrollable dark pill anchored by top amber pen collapse toggle, showing customizable user pen presets (angled tool-tip graphic + numeric thickness like `0.5`, `4.2`), `+` Add Preset icon right below presets, subtle dashed divider, and direct icon tools (`Eraser`, `Shapes`, `Lasso`, `Sticker`, `Sticky Note`, `Laser`, `TT` Text Box, `Image`, `Area Capture`). Undo (`↶`) stays in the Top Bar to avoid capsule bloat.

### B. Gesture separation, smart popovers & accessibility
- Dedicated drag handle + pointer consumption so dragging never creates ink strokes or blocks pinch-zoom/scroll.
- Tool popovers/sheets flip intelligently into available screen space near edges.
- Non-drag accessibility menu: 4 corner snaps, directional nudges, orientation flip, reset position, and Web keyboard controls.

---

## CHUNK 4D-1 — Presentation Presets, Slim Page Overview & Reading Layouts

**Objective:** Provide flexible layouts and thumbnail page overview (`Screenshot 66e5de33`) without persistent chrome.

- Integrate `Reading + Annotation`, `Reading Only (Locked)`, and `Reading (Hide Annotations)` cleanly with `STANDARD`, `IMMERSIVE`, and `FOCUS PRESENTATION` modes.
- Full-screen / slim modal **Page Overview Grid** (`ALL` amber tab / `ANNOTATED` tab, page cards with amber active outline, bookmark/audio badges, quick jump, and `+` insert blank page hook for Stage 5A).
- Core layouts: Single Page, Continuous Vertical, Two-Page Spread.
- Optional Reading Aids (off by default, inside Reader Settings only): Crop Margin Preview and accessible Reading Ruler.

---

## CHUNK 4D-2 — Multi-Format Document Engine (`.md` Markdown, `.epub` & Open eBooks)

**Objective:** Extend PDF Studio cleanly beyond PDFs to support Markdown (`.md`) and open eBooks (`.epub`, `.txt`, and vetted open reflowable formats) with dark Library cover thumbnails and extensionless titles.

### A. Supported formats & honest scope
- **Markdown (`.md`, `.markdown`):** Native fast reader & optional editor on both Android and Web; auto-generated Outline from headings (`#`, `##`, `###`); supports highlights, bookmarks, audio cues, StudyNote linking, and `4K` split view.
- **EPUB & Open eBooks (`.epub`, `.txt`, and open reflowable formats after dependency/license/APK-size check):** Reflowable paginated reading with configurable font size (local eBook typography only, respecting global accessibility), chapter TOC, cover-image thumbnail extraction, and Light/Sepia/Dark/High-Contrast appearance parity.
- **Honest format & DRM boundary:** Proprietary DRM-locked eBooks (e.g., encrypted Kindle `.kfx`/`.azw3` or Adobe ADEPT DRM `.epub`) cannot be decrypted; detect DRM cleanly and show a clear `"DRM-protected format not supported"` message instead of failing silently.

### B. Security & archive safety (mandatory)
- `.epub` archives are ZIP containers of XHTML/CSS/SVG: enforce strict **ZIP-slip canonical path checks**, **uncompressed byte & entry count limits** (zip-bomb defense), and **XSS/script sanitization** before rendering chapter HTML (no arbitrary JS execution in Web DOM or Android WebView).
- Extract chapter thumbnails and cover bitmaps asynchronously off the UI thread.

---

## CHUNK 4E — Versioned Annotation Schema v2 & Safe Migration

**Objective:** Upgrade annotation persistence (`schemaVersion = 2`) with zero data loss and full pressure-stroke metadata.

### A. Schema definition (`Kotlin` & `TypeScript` JSON parity)
- **Text markup:** Highlight, Underline, Strikethrough, Squiggly underline (normalized quad/text-region geometry).
- **Pen & ink (Flexcil-parity + pressure):** Ballpoint, Fountain Pen, Highlighter, Rounded Marker, Pencil, Mask Tape; stores `opacity`, `strokeWidthNorm`, `lineStyle` (`solid`/`dashed`/`dotted`), `blendMode`, `inputSource` (`stylus`/`touch`/`mouse`), `pressureSensitivityEnabled`, and per-point normalized `pressure` (`0f..1f` optional) + `timestampsMs` for variable-width rendering. Legacy `{x, y}` v1 strokes upgrade idempotently with uniform width.
- **Sticky notes:** Anchored & floating notes with topic tags, backlinks, and linked audio cue IDs.
- **Reserved extensible schema types (implemented in `4F-2`):** Straight, elbow, and curved connectors, triangles, ellipses, custom polygons, callout bubbles, numbered markers, stickers, text boxes, and image annotations.

### B. Safe `AnnotationSchemaMigrator`
- Idempotent upgrade, unknown-field tolerance, numeric/coordinate `[0..1]` validation, malformed-JSON resilience, and backup-safe writes.

---

## CHUNK 4F-1 — Core Pens, User Presets, Pressure & Velocity Sensitivity, and Eraser

**Objective:** Deliver Flexcil-grade handwriting feel, pen presets, Pen Config sheet (`Screenshot e2a2c3ee`), and eraser controls on Android and Web.

### A. Cross-platform Flexcil pressure & velocity-taper ink engine
- **Android (`PdfStudioCanvasView.kt`):** Capture `PointerInputChange.pressure`, `PointerType` (`Stylus` vs `Touch` vs `Mouse`), and `uptimeMillis`. When active stylus supplies real variable pressure, smooth it (EMA filter) into stroke width/opacity; when passive touch/mouse reports flat pressure, synthesize natural **velocity-based pressure tapering** (slower = fuller stroke, fast flick = crisp Flexcil nib taper) whenever `Pressure sensitivity` is active.
- **Web (`PdfStudioAnnotationCanvas.tsx`):** Capture `PointerEvent.pressure`, `pointerType`, and `getCoalescedEvents()`. Use hardware pen pressure for `"pen"`, and smooth velocity-based taper fallback for mouse/touch.
- **Variable-width rendering:** Midpoint quadratic ribbon/polygon rendering for Fountain Pen (high taper), Ballpoint (subtle response), and Pencil (pressure-to-opacity/grain), while Highlighter and Mask Tape remain uniform-width.

### B. User-defined pen presets & Pen Config sheet (`Screenshot e2a2c3ee`)
- Customizable preset slots in the capsule with `+ Add Preset`; tapping active preset opens the compact bottom sheet:
  - 5 visual tool-family nibs (`Ballpoint`, `Fountain`, `Chisel Highlighter`, `Rounded Marker`, `Mask Tape`).
  - `Pen thickness` `- / slider / +` control, **`Straight line`** toggle, **`Pressure sensitivity`** toggle, `Line Type` (`solid`, `dashed`, `dotted`), paginated `Basic colors`, `Recent colors`, red `Delete` preset button (with Undo safety), and `Close` bar.
- Editing a preset updates future strokes only; never mutates existing strokes.

### C. Text markup & Eraser / Clear Page
- Word/line Highlight, Underline, Strikethrough, Squiggly on PDF text layers (`pdfjs-dist` / `PdfStructureParser`), Markdown, and EPUB text.
- Eraser distinguishes **Stroke Eraser** (entire object) vs **Partial/Segment Eraser** + thickness slider.
- `Clear Page` sub-action scopes to `Document · Page N` with per-layer toggles (`Ink`, `Highlighter`, `Shapes`, `Text`, `Stickers`, `Mask Tape`), immediate Undo, and never touches underlying PDF content.

---

## CHUNK 4F-2 — Shapes, Connectors, Callouts, Text Box & Auxiliary Objects

**Objective:** Implement smart shape recognition, manual shapes, Text Box editor, Stickers, Images, and Presentation Laser.

- **Auto-Shape Recognition + Manual Shape Mode:** Circle/ellipse, triangle, rectangle/rounded rect, polygons, straight/curved/arrow lines, straight/elbow/curved connectors, callout bubbles; stroke thickness, opacity, solid/dashed/dotted, fill color, and 4 no-fill color quick presets.
- **Focused `TT` Text Box editor:** Local font family, `- size +` stepper, color/recent colors, multiline/IME support, `Done` / `Cancel` (never alters global ExamSet font scale).
- **Auxiliary tools:** Sticky notes, Stickers, Image insertion (via zero-permission Photo Picker), and ephemeral Presentation Laser (auto-fades, not persisted unless converted). Move, resize, rotate, duplicate, delete aligned with page rotation.

---

## CHUNK 4F-3 — Lasso Selection, Isolated Undo/Redo & Save-State

**Objective:** Complete precision editing and zero-data-loss state management.

- **Lasso selection:** Multi-select across strokes/shapes/text/stickers; move, scale, recolor, resize stroke width, copy/paste, delete while preserving normalized geometry.
- **Isolated Undo/Redo:** Bounded stacks isolated per document, per tab, and per page; safe across tab switches and document reopening; top-bar Undo (`↶`) + transient bottom `Undo` feedback pill.
- **Save-state indicator:** Subtle `Saved` / `Saving` / `Unsaved` state preventing silent loss on close.

---

## CHUNK 4G — Annotation Inspector & Unified 5-Tab Bottom Sheet (`Screenshot 74d6aa5a`)

**Objective:** Organize annotations, search, grid, outline, and bookmarks into a clean adaptive inspector.

- **Adaptive layout:** `~320dp` docked side panel on tablets/Web; peek/half/full dark bottom sheet on phones.
- **5 compact icon tabs:** Search, Pages Grid, Outline, Bookmarks, Annotations (`All`, `Annotations`, `Maskings`, `Links` sub-pills + Type/Color/Page filters; `Advanced` filters for Topic, Audio-linked, Backlinks).
- **One-tap jump:** Navigates to page, scrolls to bounding rect, briefly pulses highlight, collapses phone sheet to peek; long-press/swipe reveals Edit, Delete, Copy, Edit Topic, Jump to Audio, Convert to Flashcard.

---

## CHUNK 4H — Independent Audio Study & Recording System (`Screenshot fc69a12d`)

**Objective:** Document-linked audio study without modifying original PDF binaries.

- **Storage:** Separate Room tables (`study_audio_recordings`, `study_audio_cues`) + app-private audio files on Android; IndexedDB chunked blobs on Web. Atomic write, orphan cleanup, crash recovery.
- **UI:** Draggable compact live audio pill (`00:02` + pulsing mic + Stop, zero persistent bar) + expanded sheet (waveform, seek, `-10s`/`+10s`, speeds `0.75x–2.0x`, timestamp bookmarks, multi-recording list, rename, delete).
- **Privacy:** Microphone activates only after explicit tap and runtime permission; visible active indicator; never auto-uploads.

---

## CHUNK 4I — Bidirectional Audio & PDF Synchronisation

**Objective:** Timestamp-locked study playback and annotation jump.

- Auto-create cues during recording on page changes, bookmarks, annotations, or explicit cue drops.
- **Follow Mode:** Per-document toggle in expanded audio sheet (**default OFF**); manual scroll pauses following with subtle `Resume follow` pill.
- **Annotation-linked playback:** Compact `<= 12dp` audio badge on linked annotations (hidden in `Hide Annotations` mode); tapping seeks with configurable `1.5s` pre-roll; resilient to deleted annotations/missing files.

---

## CHUNK 4J — Recall Cover & Flashcard/MCQ Conversion

**Objective:** Active recall directly from study material.

- **Recall Cover:** Reveal All, Hide All, Temporarily Disable All, draggable/resizable covers, per-document reopen policy (`Keep Last State`, `Reset All Hidden`, `Reset All Revealed`).
- **Flashcard & MCQ conversion:** Entered via long-press / context menu on highlights, masked answers, or text selections (no primary chrome icon).
- **OCR consistency:** Strictly respects Chunk `4B-2`—works from text layers (PDF/Markdown/EPUB), highlights, masks, or manual entry; on image-only pages without text layer, offers `"No selectable text on this page — type manually"` without invoking OCR.

---

## CHUNK 4K — Split-Screen Workspace, Quick Notes & Floating Secondary Window (`Screenshot a9a74dcd`)

**Objective:** Extend the existing Stage 2E `PdfStudioSecondarySplitPane` for seamless dual-pane study.

- **Secondary pane:** Displays another PDF/eBook/Markdown doc, ExamSet StudyNote, or cream/sepia quick scratchpad (`Untitled note` selector + split expand/close divider `50/50`, `30/70`, `70/30`).
- **Floating secondary PDF window (desktop/tablet):** Movable/resizable reference popup sharing split-pane infrastructure (falls back to split pane/sheet on small phones).
- **Selection transfer & deep backlinks:** Send selected text, cropped image, or `[[pdf:documentId#p=14&rect=...]]` reference; tapping backlink opens target doc/page/region and handles missing docs gracefully.

---

## CHUNK 4L — Stage 4 Integration, Visual Fidelity Gate & Acceptance Gate

**Objective:** Full cross-platform verification before Stage 5.

- Verify schema v2 migration, Kotlin/TS JSON parity, pressure-stroke serialization, `.md`/`.epub` archive safety & sanitization, audio persistence/sync, Recall Cover, undo/redo isolation, tab state, 2D capsule clamping, and font-scale non-regression.
- **Mandatory Visual Fidelity Report (Section 3.8):** Side-by-side phone portrait, phone landscape, tablet, and Web screenshots scoring `>= 9/10` average (no criterion `< 8`) across all Stage 4 chunks before Stage 5 begins.

---

# STAGE 5 — ADVANCED DOCUMENT MANAGEMENT, EXPORT, REDACTION AND PRINTING

## CHUNK 5A — Document Metadata Inspector and Page Management Engine
- Display actual PDF/eBook/Markdown metadata (author, creator, producer, version, dates, encryption, page count, dimensions, rotation, counts), clearly separating unavailable vs empty fields.
- Thumbnail Page Manager: reorder, rotate, duplicate, extract, delete, insert blank pages, insert images, import pages from another PDF.
- Transactional page engine with explicit old-to-new page mapping updating annotations, bookmarks, audio cues, reading history, search index, and backlinks.
- **Source protection:** Default to `Save as Copy`; atomic temp writes; justify platform PDF-writing strategy before adding dependencies.

## CHUNK 5B — Multi-Format Export Engine
- Annotated PDF (visible/flattened strokes including variable-width pressure ink, shapes, highlights, sticky notes, optional masks, page selection).
- Editable annotation JSON bundle, PNG export (`150`/`300` DPI with memory bounds), and Markdown study summary export (bookmarks, notes, highlights, audio timestamps, backlinks) via native Share / Web download.

## CHUNK 5C — Permanent Redaction and Document Sanitisation
- Two-step workflow: mark + preview → explicit irreversible confirmation (defaults to new copy).
- Strip underlying PDF text operators, embedded images, annotations, search index text, metadata, and cached OCR text—never mere black overlay boxes.
- Automated post-redaction verification (reopen, extract text, inspect); reject output and preserve original if verification fails.

## CHUNK 5D — Native Printing and Print Layout
- **Android:** `PrintManager` / `PrintDocumentAdapter` streaming original or annotated pages, sticky-note appendix, page range, cover-reveal toggle.
- **Web:** Clean print CSS layouts, page range, optional 2-up study handouts without altering active reader scroll/state.

## CHUNK 5E — Integrity, Recovery and Export Verification
- SHA-256 checks, atomic-save & fault-injection recovery tests, sentinel-content redaction verification, and remapping tests. Acceptance gate required before Stage 6.

---

# STAGE 6 — EXAMSET ECOSYSTEM INTEGRATION, REVISION BOOK AND BACKUP VAULT

## CHUNK 6A — UPSC CSE Workspace Integration
- Reuse existing ExamSet UPSC syllabus models (`GS I–IV`, `Essay`, `Prelims`, `CSAT`, `Optional`, `Current Affairs`, `PYQs`) for tagging documents, bookmarks, annotations, notes, and audio recordings, with one-tap dashboard deep-links.

## CHUNK 6B — Revision Book Telemetry and Study Analytics
- Track three strictly separated metrics: **Visited Pages** (`>= 3s`), **Completed Revision Passes** (explicit mark or Recall Cover test completion only), and **Real Active Study Time** (pauses on idle/background/screen-off). Never inflate exam/MCQ accuracy metrics.

## CHUNK 6C — Backup Vault and Cross-Platform Data Portability
- Extend `VaultArchiveEngine` / Web backup with versioned `StudyDocumentsBundle` (PDF/eBook/Markdown binaries, v2 annotations, bookmarks, sessions, tab groups, prefs, audio recordings/cues) with SHA-256 deduplication.
- Enforce ZIP-slip protection, canonical path checks, entry/size limits, checksum validation, and `Merge Keep Newest` / `Replace` / `Preview Restore` modes compatible Android <-> Web offline.

## CHUNK 6D — Cross-Platform Automated Testing and Golden Parity
- Shared JSON fixtures + Kotlin/TypeScript parity tests for v2 annotations, pressure points, 2D capsule coordinates, audio cues, UPSC tags, revision metrics, and backup manifests, plus multi-form-factor visual regression.

## CHUNK 6E — Production Release Candidate Hardening
- Verify ProGuard/R8 rules, Room migrations, dispatcher/worker lifecycle, Web lazy bundle splitting, IndexedDB quota recovery, and full security checklist before Stage 7.

---

# STAGE 7 — ADVANCED STYLUS, INTELLIGENCE, SPACED REPETITION AND KNOWLEDGE GRAPH

## CHUNK 7A — Advanced Hardware Stylus Tilt, Hover & Palm Rejection
- Extend the `4F-1` pressure/velocity ink engine with hardware stylus **tilt/azimuth shading**, **stylus hover cursor preview**, **barrel/eraser tail-button detection**, **240Hz/prediction low-latency path** where supported on Android, and configurable **stylus-only palm rejection** (preserving fallback for non-stylus devices).

## CHUNK 7B — Offline Study Summariser and Concept Extractor
- Deterministic offline extractive summarisation (TF-IDF, headings, highlights, notes, definitions, UPSC keyword weighting) with an optional opt-in cloud AI interface (explicit consent, privacy notice, zero hardcoded keys, never fabricates facts).

## CHUNK 7C — SM-2 Spaced Repetition Integration
- Reuse ExamSet's existing `SpacedRepetitionEngine` (`Again` / `Hard` / `Good` / `Easy`) for Active Recall Queue cards converted from highlights, Recall Covers, notes, and definitions with preserved PDF/eBook/Markdown page backlinks.

## CHUNK 7D — Bidirectional Cross-Asset Knowledge Graph
- Indexed, incremental cross-links (`examset://pdf/{documentId}#p={page}&ann={annotationId}`) connecting documents, passages, annotations, audio timestamps, StudyNotes, MCQs, flashcards, vocabulary, and UPSC topics; updates automatically on page remapping.

## CHUNK 7E — Voice Navigation, Read-Aloud and Accessibility
- Native Android `TextToSpeech` & Web `SpeechSynthesis` read-aloud (selection/page/chapter + Reading Ruler sync), opt-in voice commands with feature detection & manual fallbacks, full TalkBack/screen-reader/keyboard navigation.

## CHUNK 7F — Performance Diagnostics, Cache Management and Crash Recovery
- Local-only diagnostics sheet (bitmap/render cache usage, render timings, persistence latency, audio storage, orphan file cleanup, integrity verify) and large-document stress testing for final release readiness.

---

# 3. GLOBAL UI/UX DESIGN REQUIREMENTS

## 3.1 Flexcil-inspired visual hierarchy
1. **Document page** — primary focus (`>= 88%` with tabs, `>= 95%` when collapsed via `v`).
2. **Annotation tools** — immediately accessible via compact 2D floating capsule.
3. **Document tabs** — compact `36dp` strip, hideable via `^ Hide Tab Bar` without closing docs.
4. **Page navigation** — minimal bottom-right `14 / 128` pill.
5. **Secondary functions** — behind clean icons, inspector sheet, or Settings.

## 3.2 Interface & Minimal-Text Rules
- **Sidebar / Navigation Drawer only** may use `Icon + Text` labels (`Pages`, `Outline`, `Bookmarks`, `Annotations`, folders).
- **Every other surface** (top bar, bottom dock, floating capsule, library toolbar icons, tabs) stays strictly icon-only or clean extensionless title—zero decorative text, zero redundant ExamSet titles, zero excessive card borders/gradients, and `48dp` minimum touch targets everywhere.

## 3.3 Responsive design
- Adapt natively across **Phones**, **Tablets** (split pane, docked `~320dp` inspector), and **Desktop Web** (keyboard shortcuts, context menus, docked panels)—never just scaled phone UI.

## 3.4 Accessibility (WCAG 2.2 AA & Android)
- Non-null `contentDescription` / `aria-label` on every icon, keyboard navigation, high contrast, `>= 48dp` interactive hit areas, `>= 11sp` overlay text, and non-drag positioning controls for all floating elements.

## 3.5 Reader interaction and data invariants
- Document opens directly on the reading page—never auto-opening drawers/navigators.
- Reading position persists per document tab/session.
- Annotation tool visibility, annotation editability, and annotation layer visibility are 3 independent states; hiding annotations never deletes data.
- Tab-strip visibility is independent from open tab existence.
- Display filenames strip file extensions (`.pdf`, `.epub`, `.md`, etc.) while keeping true MIME/format metadata intact.
- Audio recording is explicit, document-linked, and separate from removed Dictate tabs; folders are strictly user-controlled.
- Passwords are never persisted or logged; failed renders display diagnosable errors instead of blank pages.
- Global ExamSet font-scale preferences and typography tokens remain untouched by reader chrome density tokens.
- Reproduce Flexcil interaction hierarchy using ExamSet's own icons/assets—never copy proprietary assets.

## 3.6 Chrome budget (mandatory)
- Maximum **two persistent bars** in standard mode (`44dp` top bar + `36dp` tab strip `<= 12%` of portrait phone height; `>= 88%` document area).
- Unified `v` Collapse Mode hides Top Bar, Tab Strip, and Bottom Dock into tiny corner floating circles (`>= 95%` document area).
- Everything else (page HUD, audio pill, capsule, inspector, overview) is floating, on-demand, or dismissible. Minimum overlay text is `11sp`.

## 3.7 Feature-weight rule
- Primary chrome stays strictly focused; secondary ExamSet tools (Recall Cover, export, reading aids, flashcard conversion) stay within two taps in `More`, Inspector, or Reader Settings.

## 3.8 Flexcil visual-fidelity gate
Score phone portrait, phone landscape, tablet, and Web screenshots from `0–10` across:
1. Document dominance (`>= 88%` standard, `>= 95%` collapsed).
2. Bar heights (`<= 4dp` variance from `44dp`/`36dp` tokens).
3. Icon consistency (`22dp` uniform family, `48dp` targets, icon-only outside sidebar).
4. Accent restraint (amber for active state/CTA only).
5. Spacing & `4dp` grid.
6. Label discipline (extensionless clean names, no redundant text clutter).
**Pass rule:** average `>= 9.0` and no criterion `< 8`.

## 3.9 Chunk-size cap
- No chunk may exceed ~8 top-level sub-items; larger work splits sequentially before coding.

---

# 4. GLOBAL SECURITY, DATA INTEGRITY AND PERFORMANCE REQUIREMENTS

- **Data & DB Integrity:** Original files immutable by default; transactional atomic writes; explicit tested Room/IndexedDB migrations; SHA-256 verification.
- **Security:** Magic-byte validation; ZIP-slip & zip-bomb limits on `.epub` and `.zip` backups; sanitized Markdown/XHTML rendering (XSS-safe); zero hardcoded secrets; least-privilege permissions (`PickVisualMedia`, explicit mic/storage access).
- **Performance:** Bounded LRU caches; off-main-thread rendering/thumbnailing/parsing; cancellable jobs; zero memory leaks on fast scrolling/tab switches.
- **Platform Parity:** Never claim identical behavior where Android and Web APIs differ (e.g., Android status-bar immersion vs Web `100dvh`/Fullscreen API; hardware stylus pressure vs non-stylus velocity tapering).

---

# 5. MANDATORY IMPLEMENTATION AND REPORTING FORMAT

For every chunk:
1. **Before implementation:** Inspect actual files, list dependencies, unchanged modules, proposed edits, DB impact, risks, and tests; **wait for explicit approval**.
2. **During implementation:** Focused cross-platform edits preserving existing tests and architecture.
3. **After implementation:** Report verified Android & Web files changed, DB status, actual test/build outputs, visual screenshots, security/performance checks, limitations, and honest 1–5 engineering scores + 0–10 Flexcil visual-fidelity score. Never report unverified results.

---

# 6. STRICT DEVELOPMENT APPROVAL POLICY

Sequential order: `4A` → `4B` → `4B-1a` → `4B-1b` → `4B-1c` → `4B-2` → `4B-3` → `4C` → `4D-1` → `4D-2` → `4E` → `4F-1` → `4F-2` → `4F-3` → `4G` → `4H` → `4I` → `4J` → `4K` → `4L` → `Stage 5` → `Stage 6` → `Stage 7`.

Do not combine chunks or skip verification gates. Wait for explicit approval between chunks.

---

# 7. IMMEDIATE NEXT ACTION

Stage `4A` and Stage `4B` are treated as the existing baseline on disk. Next step: inspect **Chunk 4B-1a** (reader startup, session/scroll continuity, navigator dismissal, continuous scroll, `11–12sp` floating HUD, and font-scale preservation across Android and Web) and present the concise Chunk `4B-1a` implementation plan for Krishna's approval before modifying any application code.

**Product principle:** *The document must remain the center of attention. Every interface element must justify its presence through usefulness, accessibility, or extreme clarity.*
