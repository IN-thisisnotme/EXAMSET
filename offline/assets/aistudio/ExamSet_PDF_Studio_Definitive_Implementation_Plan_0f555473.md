# ExamSet PDF Studio --- Definitive Implementation Plan

## Responsive PDF Reader, Tabbed Multi-Document Workspace, Annotation and UPSC Study System

**Status:** Proposed plan; awaiting user approval.\
**Platforms:** Android phones/tablets, Web and existing offline
standalone HTML build.\
**Governance:** Complete and protect the existing ExamSet Phase 5 before
PDF Studio Stage 1. Implement one stage at a time and stop for explicit
approval at every gate.

------------------------------------------------------------------------

# 0. Binding Instructions for Google AI Studio

This document is the authoritative specification. Treat MUST, MUST NOT
and acceptance criteria as mandatory.

1.  Inspect the actual repository, architecture, build configuration,
    PDF engine, persistence, Android and Web implementations, CSP,
    offline build and tests before changing code.
2.  Do not assume the proposed components already exist. Reuse and
    extend existing code where appropriate; do not create duplicate
    engines or persistence layers.
3.  Do not simplify, omit or replace requirements with a visual mock-up.
    A control is not implemented unless its end-to-end behaviour,
    persistence, error handling and tests work.
4.  Do not begin PDF Studio Stage 1 until existing Phase 5 work is
    complete, tested and explicitly approved by the user.
5.  Do not begin a later stage until the user has reviewed and
    explicitly approved the previous stage.
6.  Preserve existing ExamSet features, data, database compatibility,
    backup/restore, offline operation, security restrictions and CSP.
7.  Do not change unrelated Question Set, MCQ, PYQ, answer-writing or
    examination workflows except for integrations explicitly specified
    here.
8.  Do not use physical screen pixels as the primary responsive-layout
    mechanism. Use available logical window dimensions,
    density-independent units, orientation, window size class, insets,
    system font scale and display-size settings.
9.  Do not silently omit a feature because of platform limitations.
    Report the exact limitation, affected platform, attempted approach,
    fallback and impact for approval.
10. Maintain a requirement-to-code-to-test checklist throughout
    implementation.

Before each stage, report scope, files/modules to change, new modules,
migrations, platform differences, risks and tests. After each stage,
report changed files, completed behaviour, exact test/build results,
defects and deferred items. Then stop and request approval. Silence or
an earlier approval is not approval for a later stage.

------------------------------------------------------------------------

# 1. Product Objective and Scope

Transform PDF Studio from a basic viewer into a reliable,
offline-capable, multi-document reading and study workspace.

The scope includes: - professional PDF reading, continuous scrolling,
direct page navigation, thumbnails, outline, bookmarks, search, zoom,
rotation and reading appearances; - multiple open documents, compact
tabs, tab management, independent sessions, tab groups, workspace
presets, session restoration and split-screen; - academic annotation,
notes, shapes, annotation inspector and non-destructive Recall Cover; -
UPSC classification, PYQ links, answer-writing references and My
Revision Book.

Target users include UPSC aspirants reading large textbooks, NCERTs,
coaching notes, current-affairs compilations and government reports. Do
not rebuild unrelated ExamSet modules.

# 2. Governance: Protect Existing Phase 5

This PDF plan uses **Stage 0--6**. The existing project **Phase 5** is a
separate milestone. Never conflate the two.

## Stage 0 --- Phase 5 prerequisite gate

-   Inspect all remaining Phase 5 requirements.
-   Complete and verify them according to their approved scope.
-   Record Android and Web test/build baselines.
-   Record database, migration, backup/restore and offline-build status.
-   Report pre-existing failures honestly.
-   Do not begin PDF Studio Stage 1 code changes.
-   Present the Phase 5 completion report and wait for explicit user
    approval.

If Phase 5 is incomplete or unstable, stop.

# 3. Visual Design and Interaction Standards

## 3.1 Design direction

Use a professional, restrained, reading-first interface informed by the
efficient tab and annotation patterns in the supplied Flexcil and Xodo
references. Do not copy their branding or reproduce their screens
pixel-for-pixel.

The PDF page is the primary content. Controls must be compact and
secondary.

Avoid oversized top/bottom bars, large permanent labels, unnecessary
cards, permanently open phone sidebars, excessive borders/shadows,
inconsistent icons and toolbars that obscure the page.

## 3.2 Icons

-   Use one coherent icon family, consistent stroke weight and optical
    sizing.
-   Use recognisable icons for Back, Menu, Search, Page, Bookmark,
    Annotation, Tabs, Add, Close, Undo, Redo, Settings and More.
-   Use icon-first controls in compact toolbars.
-   Provide accessible labels, TalkBack descriptions, tooltips or
    long-press labels.
-   Use text labels in expanded menus and settings.
-   Provide clear active, inactive, disabled, pressed and focused
    states.
-   Never communicate state through colour alone.

## 3.3 Typography, density and touch

-   Respect Android system font scaling and Web accessibility text
    scaling.
-   Use `sp` for Android text, `dp` for Android layout, and scalable
    `rem`/responsive CSS on Web.
-   Do not hard-code font sizes around one screenshot/device.
-   Use compact, standard and accessibility-friendly density treatments.
-   Truncate long filenames intelligently but expose the full name
    accessibly.
-   Use tabular numerals for page counts, percentages and file sizes.
-   Maintain accessible touch targets (normally at least 48dp on
    Android), even if the visible icon is compact.
-   Respect safe drawing insets, status/navigation bars and gesture
    navigation.
-   Keep destructive controls separated from ordinary controls.

## 3.4 Themes

Application theme and PDF reading appearance are independent settings.
Provide Light, Dark, Sepia and Paper reading appearances, with
brightness/contrast controls where supported. Do not destructively
modify source PDF content or use naive inversion that makes
diagrams/scanned pages unreadable. Persist appearance per document
session, with a configurable default for new documents.

# 4. Responsive Layout Contract

The reported Adaptive tab defect---portrait-to-landscape rotation often
failing to reflow---must be investigated and fixed, not hidden with a
manual refresh.

## 4.1 Responsive inputs

Recalculate from available logical window width/height, orientation,
density, Android window metrics/size classes, split-screen/multi-window
resizing, foldable posture/hinge where available, system font scale,
display zoom, keyboard visibility and system insets. Do not rely solely
on device model or physical pixel resolution.

## 4.2 Mandatory deterministic layout rules

**Narrow phone / portrait** - Compact top command bar. - Compact
horizontal tab strip only when useful readable tab labels can fit. - If
not, show a compact active-document tab/presentation and a dedicated Tab
Manager icon. - Never squeeze all tabs into unreadable slivers. -
Reading canvas gets maximum available space. - Navigation panels open as
drawers/sheets, never as permanent narrow sidebars. - Tab Manager
defaults to searchable list view.

**Phone landscape / wide phone window** - Recalculate immediately when
available window dimensions change. - Prefer compact persistent
horizontal tabs when width permits. - Reduce vertical chrome to preserve
page height. - Keep command bar and tab strip compact. - Do not retain
stale portrait measurements or require app restart.

**Tablet / large window** - Compact command bar and persistent
horizontal tabs by default. - Collapsible navigation rail/sidebar. -
Optional right annotation/inspector panel. - Split-screen comparison. -
Use horizontal space intelligently without stretching pages against
selected zoom/fit behaviour.

**Desktop / wide browser** - Persistent horizontal tabs. - Keyboard and
mouse support. - Resizable panels and split-screen. - No forced mobile
bottom-navigation pattern.

## 4.3 User settings

Default: **Adaptive**. Also provide: - **Always show compact tabs:**
keep strip visible where possible; otherwise horizontally scroll and
expose Tab Manager. - **Use Tab Manager:** hide strip and use dedicated
switcher.

Workspace visibility: - Standard; - Immersive; - Distraction-free.

These are settings within one architecture, not competing implementation
choices.

## 4.4 Orientation defect investigation and acceptance

Investigate stale dimensions, missing configuration/resize listeners,
missing recomposition, startup-only layout decisions, stale asynchronous
calculations, inset changes, multi-window resizing, px/dp confusion,
font/display scaling and state restoration overriding new layout.

Use lifecycle-safe Android window metrics/configuration handling and
robust Web resize observation. Recompute on orientation, window bounds,
insets, font scale and display-size changes. Cancel/supersede stale
calculations. Preserve active document, tab order, page, scroll, zoom
and annotations. Avoid flicker, duplicate tabs and forced document
reloads.

Test: - portrait → landscape and landscape → portrait without restart; -
small/default/large font scale; - display-size change; -
split-screen/multi-window; - tablet and foldable/resizable window where
available; - 1, 4, 8 and 15 open tabs; - no lost state, unreadable
compression or crashes.

# 5. Compact Command Bar, Tabs and Bottom Quick Actions

## 5.1 Top command bar

Make it materially smaller than the oversized bars in the references.
Use compact icon-first controls. Primary actions: Back/Menu, View,
Undo/Redo when relevant, Search, page control and More. Do not display
every tool simultaneously. Respect safe insets.

## 5.2 Document tab strip

Place directly below the top command bar. Use compact height/padding,
short labels, clear active indicator, close affordance, horizontal
scrolling and Add Tab. Never put the primary document tabs in the bottom
bar. Never compress labels until unusable.

## 5.3 Bottom quick-action bar

This is a compact icon-first **quick-action toolbar**, not a document
tab strip and not a second oversized navigation system. It may contain
configurable shortcuts for Library/navigation, Search, Annotation,
Notes/Inspector, Bookmarks/Outline, Page navigation, Recall Cover and
More.

-   No permanent text labels in compact phone mode; provide
    accessibility labels, tooltips/long-press labels and labels in
    expanded mode.
-   User can hide it, customise actions and reorder them.
-   Hide it in immersive/distraction-free modes according to settings.
-   When hidden, it must reserve no blank space.
-   Never cover PDF content or conflict with Android gesture navigation.
-   Tablets may use a more spacious version when selected.

## 5.4 Toolbar customisation

Allow show/hide, action selection, reordering, compact/expanded
presentation and reset to defaults. Floating annotation toolbar position
must also be configurable.

# 6. PDF Import and Removal of the 32 MB Limit

Remove the fixed 32 MB hard-coded ceiling. Replace it with
resource-aware configurable limits: - per-file maximum; - optional
monthly import budget; - optional monthly lock; - available
storage/quota checks; - platform capability checks.

Suggested presets: Standard up to 100 MB; Large 100--500 MB; Advanced
above 500 MB where actual resources permit. These are configurable
presets, not a guarantee every device/browser can process any file of
that size. Do not silently impose a universal 500 MB cap, and do not
accept a file when storage/memory conditions are unsafe.

## 6.1 Preflight

Validate file signature, size, corruption, zero-byte status,
encryption/password protection, available disk/IndexedDB quota and
duplicate identity (SHA-256 or equivalent where feasible). Offer
open-existing/import-copy/cancel for duplicates.

## 6.2 Streaming import

Android: SAF/system picker, URI permission handling, streaming into
app-private storage. Web: chunked/streaming IndexedDB persistence where
supported and quota inspection. Never duplicate a huge file into
multiple full-size in-memory arrays.

Show progress, support cancellation, clean temporary data, preserve
existing documents on failure and allow retry. Verify the stored
document opens before marking import complete. Queue metadata/search
indexing in the background.

## 6.3 Limit-exceeded sheet

Show actual file size, current cap, remaining monthly allowance,
available storage where available, rejection reason, Settings link and
explicit Close/Cancel. Support swipe-to-dismiss including right-swipe
where consistent with ExamSet overlays. Swipe must never confirm import
or change a quota. Any one-time override must be explicit and confirmed.

## 6.4 Quota rules

Failed/cancelled imports do not count as successful imports. Opening an
already imported document does not count as a new import. Show
used/remaining allowance and reset period. Quota updates must be
transactional.

# 7. PDF Rendering, Scrolling and Navigation

## 7.1 Virtualized rendering

Render visible pages at suitable resolution. Prioritise visible pages,
prefetch a small adjacent window (initial target ±2 pages, adjusted for
memory/scroll velocity), cancel obsolete work during fast
scrolling/jumps, use adaptive LRU caching, dispose unused Android
bitmaps/Web canvases and respond to memory pressure. Never render every
page at full resolution simultaneously.

## 7.2 Reading modes

Implement all three: 1. Continuous vertical scroll --- default. 2.
Single-page. 3. Two-page facing, with correct cover/first-page handling
and sensible phone behaviour.

Switching modes preserves logical page, approximate reading position,
zoom intent and annotations. Never unexpectedly jump to page 1.

## 7.3 Scrolling

Provide smooth continuous scrolling, correct touch/stylus scrolling, no
artificial one-page-at-a-time restriction in continuous mode, stable
position during rendering, keyboard/mouse/trackpad support where
available, and no gesture interception by toolbars.

## 7.4 Direct page navigation

Provide a tappable `current page / total pages` control, numeric page
input, Go/Confirm, First, Previous, Next, Last, draggable scrubber,
thumbnails and page-history Back/Forward.

Reject empty, non-numeric, negative and out-of-range values with clear
feedback. Enter/Go must jump directly to the requested page, not
increment page-by-page. Cancel obsolete jump requests safely.

## 7.5 Zoom and viewing

Fit Width, Fit Page, Actual Size/100%, custom percentage, pinch zoom,
double-tap zoom, smooth pan, reset, per-document persistence and
focal-point preservation. Keep the paragraph under the user's
finger/cursor anchored during zoom. Support per-page view rotation
without silently modifying the PDF. Clearly distinguish view rotation
from permanent page editing.

## 7.6 Other reading tools

Internal/external hyperlinks, optional reading ruler, presentation mode,
page-fit controls, reading appearance and accessible keyboard shortcuts.

# 8. Navigation Drawer, Thumbnails, Outline, Bookmarks and History

On phones, open navigation as a drawer/sheet; on tablets/desktop allow a
collapsible rail/panel.

Sections: 1. Pages --- progressive thumbnails in Grid and Compact List.
2. Outline --- embedded PDF table of contents and custom chapter
hierarchy. 3. Bookmarks --- hierarchical folders and passage anchors. 4.
History --- recent documents and visited pages. 5. Annotations ---
inspector shortcut. 6. Search --- search shortcut.

Thumbnails must load progressively, show active page and
annotation/bookmark indicators, and navigate directly. Outline must
preserve embedded hierarchy and keep custom user chapters distinct.
Bookmarks support folders, nesting, title, description, category,
colour, revision importance and passage-level anchors; allow
JSON/Markdown export/import. History is distinct from bookmarks and can
be cleared.

# 9. Tabs and Multiple-Document Reading --- All 12 Required Parts

All twelve parts below are mandatory. The default architecture is
**Adaptive Hybrid**. Do not ask the agent to choose between Approach A,
B or C.

## 9.1 Part 1 --- Dedicated horizontal document tabs

Every opened PDF has a tab below the compact command bar. Show short
filename, document indicator where useful, active state, close
affordance, loading/error state and pending-change indicator. Support
horizontal scrolling. Add Tab is at strip end or in Tab Manager.
Truncate long names accessibly. Never allow unreadable tab slivers.

## 9.2 Part 2 --- Add Tab sources

Add Tab offers ExamSet Library, device storage/system picker, Recent,
folders and saved workspace presets. Opening a document already open
activates its existing tab by default. Duplicate View is an explicit
action creating another view session referencing the same PDF. A
workspace is a named collection, not a fake empty PDF.

## 9.3 Part 3 --- Tab context actions

Support Activate, Close Current, Close Others, Close Right, Close All,
Close Unpinned, Reopen Closed, Pin/Unpin, Lock/Unlock, Rename Tab Label
(not source filename), Colour Tag, Duplicate View Session, Move to
Group, Open in Split Screen and Document Information. Touch uses
long-press/context menu; desktop uses context menu. Protect pending
edits from accidental loss.

## 9.4 Part 4 --- Tab overflow and Tab Manager

When tabs exceed available width, preserve readable widths and
horizontal scrolling; show Tab Manager. Never compress all tabs into
tiny slivers. Tab Manager provides searchable list (default on phones),
optional grid/thumbnail view, active state, pinned section, recent-use
ordering, sorting, bulk selection/close, close-unpinned, move-to-group
and useful document metadata. Grid may be offered on tablets; do not
force it on phones.

## 9.5 Part 5 --- Mandatory Adaptive Hybrid behaviour

Default is Adaptive: - sufficiently wide window: compact persistent
horizontal tabs; - narrow window where useful labels cannot fit: compact
active-document presentation plus immediately accessible Tab Manager; -
horizontal scrolling remains available for persistent strip; - never
show unreadably compressed tabs; - recalculate on every relevant
window-size/orientation/inset/font-scale change; - preserve all
document/session state during reflow; - user may override with Always
Show Compact Tabs or Use Tab Manager.

Do not ship a fixed bottom document-tab bar. Do not leave this choice to
AI Studio.

## 9.6 Part 6 --- Full-screen modes

Standard: compact command bar and configured tab presentation.\
Immersive: hide tabs and secondary controls; tap/gesture restores them.\
Distraction-free: hide all non-document controls until deliberate
reveal.

The canvas expands into released space; hidden bars reserve no blank
area. Reveal gesture must not conflict with scrolling, selection or
annotation. Allow configurable auto-hide timing. Preserve active page
and session state.

## 9.7 Part 7 --- Hamburger and three-dot responsibilities

Hamburger/navigation drawer: Pages, Outline, Bookmarks, History,
Annotations shortcut, Search shortcut.\
Three-dot/document menu: Reading Layout, Tab Manager, Split Screen,
Document Information, Reading Appearance, View Settings, Export, Print,
Page Management and PDF Studio Settings. Do not duplicate every command
in both menus.

## 9.8 Part 8 --- Independent document sessions

Persist per tab: document/session IDs, page, scroll offset/anchor, zoom
mode/scale, reading mode, appearance, view rotation, sidebar state,
relevant search context, tab order, pin/lock, group, custom
label/colour, last-active time and pending-change status.

Switching documents must not reset page/zoom, leak search results,
cross-attach annotations/bookmarks, change another document's mode or
lose edits. Duplicate views share the underlying PDF but maintain
separate view state; shared annotations must remain conflict-safe.

## 9.9 Part 9 --- Tab groups and workspace presets

Create, rename, reorder, delete and collapse groups; move one or
multiple tabs; activate groups; save/reopen named presets. Examples:
General Studies, Current Affairs, Optional, Essay, CSAT, Coaching Notes.
Missing/moved files require relink/recovery flow. Deleting a
group/preset must never delete source PDFs. Presets store
references/session preferences, not duplicate binaries.

## 9.10 Part 10 --- Split-screen comparison

Support vertical/horizontal split, adjustable divider, swap panes,
switch either pane to another tab, independent
scroll/zoom/mode/annotations, PDF + Notes pane where supported, and
clean exit without state loss. On narrow phones this is optional and
must warn when panes become too narrow; enable on landscape phones only
when usable width permits. Make readily available on tablets/desktop.
Determine suitability from actual usable pane width, not an arbitrary
physical-pixel threshold.

## 9.11 Part 11 --- Floating annotation toolbar and quick switching

Provide movable, dockable left/right, collapsible floating toolbar with
Pen, Pencil, Highlighter, Eraser, Lasso, Text Note, Shape and Recall
Cover. Persist preferred position; avoid obscuring content; use
contextual style popover. Provide next/previous tab, recent tabs,
searchable Tab Manager and keyboard shortcuts where supported. Do not
enable gestures that conflict with scrolling, edge navigation, text
selection or annotation by default.

## 9.12 Part 12 --- Session restoration and resource-safe background tabs

Setting: restore previous workspace automatically or start fresh.
Restore tabs/order/active tab/groups/presets/pin/lock,
page/scroll/zoom/mode/appearance, sidebar state, split arrangement where
supported and pending edits safely.

Keep inactive tabs logically open with lightweight metadata; release
unnecessary bitmaps/canvases; prioritise active document rendering;
prefetch only when resources permit; reload inactive resources on
demand; handle low-memory process death; never discard unsaved
annotations.

**Tab acceptance tests:** 15 open tabs without overlap/unusable
controls; switch among at least 6 documents with independent state; test
all context actions; tab search; portrait/landscape reflow; font/display
scaling; immersive entry/exit; split-screen; force-stop/restart
restoration; no cross-document leakage; inactive resource release
without data loss.

# 10. Search, OCR and Cross-Library Discovery

Scopes: current page, current document, selected page range, all open
documents and entire library. Clearly display active scope.

Sources: native text, OCR, annotations/notes, bookmarks and global
cross-library search. Results identify source document, page, snippet
and context.

Filters: exact phrase, whole word, case-sensitive, page range and source
type. Group results by document/page. Highlight matches and support
previous/next. Tapping a result opens the correct tab/document/page.
Preserve per-document search context and invalidate stale results after
document changes.

Web: use PDF.js text geometry where available and OCR fallback for
scanned pages. Android: use a vetted local text extraction approach plus
on-device OCR such as ML Kit where appropriate. Cache page-level
OCR/text. Distinguish "no selectable text" from "not indexed yet". Index
incrementally in background, prioritise active docs, show progress,
allow cancellation/resume, avoid repeated OCR and invalidate affected
pages only.

# 11. Complete Annotation System and Inspector

Migrate to a versioned annotation schema with backward-compatible
migration. Preserve existing annotations and stable page coordinates
through zoom/rotation/mode changes.

Tools: - text-selection glyph highlight and rectangular/area
highlight; - multiple colours and opacity; - underline, strikethrough
and squiggly; - pen, pencil, highlighter pen, eraser; - adjustable
stroke width/opacity; - pressure/stylus/palm rejection where
supported; - lasso move/resize/recolour/delete; - anchored and floating
sticky notes with title/body/font/colour/topic tag/source backlink; -
rectangle, circle/ellipse, line, arrow, connector, polygon, numbered
marker and text callout.

Provide movable/dockable/collapsible icon-first toolbar and contextual
style popover. Annotation Inspector appears as side panel on large
screens and sheet/drawer on phones. Filter by type, colour, page, topic
and recency. Selecting an item navigates to its exact page/anchor and
identifies it visibly.

Undo/redo must be reliable, scoped to the correct document and safe
across tab switches. Pending and saved states must be distinguishable.

# 12. Recall Cover --- Active Recall, Not Redaction

Recall Cover is reversible and non-destructive. Cover selected text,
answers, paragraphs, diagrams or regions; tap to reveal/conceal; page
Reveal All/Hide All; master Temporarily Disable;
move/resize/edit/delete; configure concealed/revealed-on-reopen
behaviour. Original PDF bytes/content remain unchanged.

Where text/OCR permits, convert a cover to ExamSet flashcard or MCQ
while preserving prompt/answer, source document, page and topic/GS tag.
Allow manual prompt/answer if extraction is unavailable. Never fabricate
extracted content.

Permanent Redaction is a separate security/export operation. Never call
a visual Recall Cover secure redaction.

# 13. Page Management, Metadata, Export and Printing

Keep page editing separate from reading. Where supported: permanent
rotate, reorder, duplicate, extract, delete, insert pages/images, merge
and split. Never silently overwrite original; save a new copy/version or
obtain explicit confirmation.

Document Information: title, author, producer, page
count/dimensions/rotation, file size, encryption/permissions where
available, attachments where supported, import date and reading
statistics. Do not invent unavailable metadata.

Export: original PDF, flattened annotated PDF, selected page range,
annotations-only report, notes as Markdown/text, permanent-redaction
copy and print-ready output. Show progress, handle cancellation and
storage failure.

Permanent Redaction must be separate from Recall Cover, require
irreversible confirmation, create a new copy by default and remove
underlying text/pixels from the exported file. Verify with text
extraction/object-level tests where feasible. Do not claim secure
redaction if it only draws an opaque rectangle.

Preserve Android SAF/CreateDocument or existing secure FileProvider
patterns and Web/offline standalone export. Avoid broad permissions.

# 14. UPSC Integration and My Revision Book

Classify documents and annotations by GS I--IV, Essay, Prelims, CSAT,
Optional, Current Affairs and custom categories. Tag passages by
subject/topic. Link passages/annotations to imported PYQs and
answer-writing notes. Do not fabricate PYQ mappings or classifications.

My Revision Book collects important passages, constitutional articles,
diagrams, timelines, maps, definitions, examples, notes, annotations and
Recall Cover-derived cards across documents. Organise by subject/topic;
provide search/filter, source/page backlink, one-tap navigation,
revision status and optional spaced repetition if compatible with
existing ExamSet learning architecture. Export and backup must preserve
links.

Reading progress must define whether it means pages visited, pages
marked complete or estimated time. Do not represent page visits as
mastery.

# 15. Architecture, Persistence and Backup

Inspect existing code before adding abstractions. Maintain clear
boundaries between UI, rendering, navigation, tabs/sessions, annotation,
search/OCR, import/export, persistence and platform adapters. Use shared
domain contracts where suitable without forcing incompatible platform
libraries into shared code.

Adapt existing schema conventions; do not duplicate equivalent entities.
Required logical records include document metadata/binary reference,
DocumentSession, TabGroup, WorkspacePreset, HierarchicalBookmark,
DocumentOutlineNode, versioned Annotation, RecallCoverItem,
PageSearchIndex, RevisionBookEntry, ImportQuotaState and
ReadingHistoryEntry.

Use stable document/session IDs, content hashes, referential integrity,
transactional quota updates, explicit migrations and migration tests.
Avoid orphan annotations after page edits. Preserve legacy data.

Extend Backup Vault to include document metadata/binaries according to
current policy, annotations/schema versions, bookmarks, custom outlines,
Recall Covers, notes, Revision Book, tab sessions/groups/presets,
history and optionally rebuildable search/OCR indexes. Version manifest,
validate checksums, handle corrupt/partial archives, avoid duplicate
restore records and do not silently overwrite newer user data.

# 16. Performance, Reliability, Accessibility and Security

Performance: prioritise first-page render, progressive rendering,
adaptive caching, inactive-tab resource release, non-blocking UI,
cancellable jobs and no large memory spikes.

Reliability: handle corrupt/password-protected/unsupported/zero-page
PDFs, insufficient storage, IndexedDB quota failure, interrupted import,
process death, low memory, OCR/export failure, missing source files,
migration failure and corrupt backups. One failed document must not
crash the app.

Accessibility: TalkBack labels, keyboard navigation/shortcuts, focus
states, contrast across themes, system font scaling, touch targets,
screen-reader announcements, no colour-only state and reduced-motion
preference.

Security/privacy: private storage, no upload of documents/OCR without
explicit user action, least permissions, genuine offline support,
input/output validation, preserved CSP and no execution of PDF-embedded
scripts or unsafe external content.

# 17. Exact Stage Delivery Sequence and Approval Gates

Do not merge stages or start later stages early. Internal tasks may be
split, but each stage must be delivered as a coherent, tested unit.

## Stage 0 --- Protect/complete Phase 5

Complete Phase 5, record baselines and present report. No PDF Studio
Stage 1 coding. Wait for approval.

## Stage 1 --- Import, rendering, scrolling and navigation

Implement configurable resource-aware import, remove hard 32 MB cap,
streaming/cancel/recovery, rendering abstraction, virtualized cache, all
reading modes, direct page jump, zoom/focal point, rotation, thumbnails,
outline, bookmarks, history, reading appearances, ruler, presentation
and hyperlinks.

Acceptance: test 10 MB, 50 MB, 150 MB and larger resource-appropriate
PDFs; corrupt/encrypted/zero-byte cases; cancellation/retry/cleanup;
direct jump to page 500; 1,000+ page continuous scrolling; stable
zoom/page position; Android and Web/offline tests.

Stop and request approval.

## Stage 2 --- Responsive tabs and multi-document workspace

Implement all 12 parts in Section 9, compact top command bar, compact
icon-first bottom quick-action bar, hamburger/three-dot separation,
Adaptive Hybrid default, orientation defect fix, phone/tablet/desktop
behaviour, independent sessions, Tab Manager, groups/presets,
split-screen, immersive/distraction-free modes and resource-safe
restoration.

Acceptance: all Section 9 tests; rotate both directions without restart;
font/display scaling and multi-window; 15 tabs; 6+ independent
documents; no state loss; restore after force-stop/restart.

Stop and request approval.

## Stage 3 --- Search, OCR and bookmarks

Implement native extraction, scanned-page OCR, persistent incremental
index, scopes, annotation/bookmark search, filters, result navigation
and hierarchical bookmarks.

Acceptance: digital/scanned search, cached OCR reuse,
cancellation/resume, correct cross-document navigation and index
invalidation.

Stop and request approval.

## Stage 4 --- Annotation, Inspector and Recall Cover

Implement versioned migration, text/area highlights, drawing tools,
notes, shapes, floating toolbar, inspector, undo/redo and Recall Cover
with flashcard/MCQ conversion. Keep Recall Cover non-destructive and
separate from redaction.

Acceptance: migration preservation, glyph alignment under zoom/rotation,
undo/redo across tab switches, lasso, original PDF integrity and
conversion backlinks.

Stop and request approval.

## Stage 5 --- Page management, metadata, export and print

Implement page operations, document information, exports, separate
permanent redaction and print.

Acceptance: source not silently overwritten, edited PDFs reopen,
redaction content is actually removed, export cancellation/storage
errors and Android/Web/offline parity.

Stop and request approval.

## Stage 6 --- UPSC integration, Revision Book, Backup Vault and final QA

Implement classification, PYQ/answer-writing links, My Revision Book,
revision status, backup parity and final cross-platform QA.

Acceptance: exact source backlinks, full backup/restore, old archive
compatibility, Android tests, TypeScript checks, Web production and
offline builds, no Phase 5 regression, no orphan annotations or
cross-document leakage.

Stop and request final approval.

# 18. Mandatory Test Matrix

**Devices/layouts:** small phone portrait/landscape, standard phone both
orientations, large phone, tablet, foldable/resizable window where
available, desktop browser, offline standalone build.

**Accessibility/display:** default/enlarged/max practical font scale,
default/enlarged display size, Light/Dark app themes, all PDF
appearances, TalkBack, keyboard navigation.

**Documents:** small digital, large digital, scanned, mixed,
password-protected, corrupt, 1,000+ pages, outline/links, unusual
dimensions/rotation, existing annotations.

**Multi-document:** 1/4/8/15 tabs, overflow, duplicate view, pin/lock,
groups, presets, split-screen, app background/foreground, process
kill/restore, rotation with tabs open, font/display scaling.

**Failures:** insufficient storage, IndexedDB quota, cancellation,
process death during import, OCR failure, export failure, missing
source, migration interruption, corrupt backup, low-memory termination.

# 19. Definition of Done

A stage is complete only when all assigned requirements work end-to-end;
persistence and failure handling work; relevant Android/Web tests pass;
offline/security constraints remain intact; existing features do not
regress; requirement-to-code-to-test mapping is updated; limitations are
disclosed; a factual report is delivered; and the user explicitly
approves the next stage.

Placeholders, dead buttons, mock data, fake progress and unimplemented
menu actions are not completed features.

# 20. Final Instruction

Start with repository inspection and Stage 0 readiness report only. Do
not start Stage 1 automatically.

Required sequence:

**Stage 0 → explicit approval → Stage 1 → explicit approval → Stage 2 →
explicit approval → Stage 3 → explicit approval → Stage 4 → explicit
approval → Stage 5 → explicit approval → Stage 6 → final approval.**

If the user requests revisions, revise and retest the current stage. Do
not advance until the revised stage is approved.

**Governing principle:** Implement this complete specification
faithfully, protect the existing ExamSet product and Phase 5, prioritise
reading usability and data integrity, and never substitute an attractive
but incomplete interface for working functionality.
