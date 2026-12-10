# MASTER ENGINEERING AND PRODUCT DEVELOPMENT PROMPT
## EXAMSET PDF STUDIO — STAGE 4A THROUGH STAGE 7F
### Complete Android + Web Development Roadmap | Flexcil-Inspired Professional PDF Study Environment

---

# 1. YOUR ROLE AND OVERALL OBJECTIVE

Act as a senior cross-platform software architect, Android Jetpack Compose engineer, React/TypeScript engineer, PDF rendering specialist, UX/UI designer, database engineer, security engineer, and quality assurance specialist.

Your responsibility is to develop ExamSet PDF Studio into a modern, professional, feature-rich PDF reading, annotation, audio-study, and knowledge-management environment.

The supplied Flexcil screenshot is the primary visual reference for the reader experience.

The objective is to achieve the following characteristics:

- Minimalistic, distraction-free interface.
- Maximum available PDF viewing area.
- Compact top and bottom utility bars.
- Icon-oriented navigation rather than unnecessary textual labels.
- Elegant charcoal reader chrome.
- Floating annotation tools.
- Intuitive document tab management.
- Integrated audio recording and playback.
- Advanced PDF annotation and document management.
- Deep integration with ExamSet's existing study ecosystem.
- Consistent Android and Web experience.

Do not interpret this project as simply adding features to an existing PDF viewer. The objective is to create a complete PDF-based study workspace.

## 1.1 Existing technical architecture

Use the actual supplied ZIP and inspect the existing codebase before implementing anything.

The currently documented architecture includes:

**Android**
- Kotlin.
- Jetpack Compose.
- Room database.
- PdfRenderer.
- PdfStructureParser.
- ML Kit OCR.
- Existing document and annotation persistence.
- Roborazzi visual testing.

**Web**
- React 18.
- TypeScript.
- pdfjs-dist.
- IndexedDB.
- Tailwind CSS.
- Existing PDF Studio components and document-management utilities.

These are initial architectural references, not permission to assume that every proposed class, file, API, or dependency exists in the supplied codebase.

Verify the actual versions, dependencies, modules, schemas, and implementation before making technical decisions.

## 1.2 Mandatory engineering principles

1. Preserve existing working functionality.
2. Do not duplicate existing functionality unnecessarily.
3. Maintain Android and Web parity.
4. Prefer additive, backward-compatible changes.
5. Avoid unnecessary dependencies.
6. Keep original PDF binaries protected.
7. Use background processing for expensive operations.
8. Never block the Android main thread or browser UI thread with heavy processing.
9. Maintain offline-first functionality wherever possible.
10. Never introduce hardcoded API keys, credentials, or secrets.
11. Maintain accessibility without sacrificing visual minimalism.
12. Verify actual implementation results rather than reporting assumed success.

---

# 2. MASTER DEVELOPMENT ARCHITECTURE

The development programme consists of four major stages.

| Stage | Main objective | Chunks |
|---|---|---|
| Stage 4 | Flexcil-grade reader, annotations, audio and study workspace | 4A–4L |
| Stage 5 | PDF management, export, redaction and printing | 5A–5E |
| Stage 6 | ExamSet integration, Revision Book and backup infrastructure | 6A–6E |
| Stage 7 | AI-assisted study, stylus, spaced repetition and knowledge graph | 7A–7F |

## Sequential implementation rule

Implement only one chunk at a time.

For every chunk:

1. Inspect the relevant existing implementation.
2. Identify dependencies and architectural constraints.
3. Prepare a concise implementation plan.
4. Implement the approved scope.
5. Run relevant automated tests.
6. Run available Android and Web builds.
7. Inspect screenshots and responsive layouts where applicable.
8. Report modified files and unresolved issues.
9. Stop and wait for explicit approval.

Do not automatically proceed to another chunk.

Do not describe unimplemented functionality as completed.

---

# STAGE 4 — FLEXCIL-GRADE PDF READER, ADVANCED ANNOTATIONS AND AUDIO STUDY WORKSPACE

## CHUNK 4A — Independent Full-Bleed Reader Shell and Charcoal Design System

**Objective:** Establish a dedicated PDF reading environment that maximises the available screen area and removes unnecessary workspace interface elements while a document is open.

### A. Independent reader shell

Android:
- Identify active PDF reader state using the authoritative document state.
- Hide the global ExamSet top bar while actively reading.
- Hide global bottom navigation.
- Hide navigation rail.
- Remove unnecessary outer card padding, borders and drawer interference.
- Preserve the standard ExamSet navigation when returning to the PDF Library.

Web:
- Hide AppTopHeader.
- Hide DesktopNavigationRail.
- Hide MobileBottomNav.
- Hide unnecessary footer and outer card framing.
- Use an independent full-viewport reader layout.
- Restore normal workspace navigation immediately when leaving the reader.

Use a single authoritative source of navigation state. Avoid multiple independently maintained reader-active booleans.

### B. Charcoal reader design system

Create dedicated design tokens.

| Token | Colour |
|---|---|
| Primary reader background | #14161A |
| Elevated surfaces | #1B1F26 |
| Borders and dividers | #282E38 |
| Primary text | #F3F5F8 |
| Secondary text | #A8B1BF |
| Active accent | Amber / warm yellow |
| Disabled elements | Accessible muted grey |

Implement equivalent design tokens for Android and Web.

The reader chrome must remain visually consistent regardless of the global ExamSet theme.

Important: PDF page appearance must remain independent of reader chrome.

Maintain existing reading appearances:

- LIGHT
- SEPIA
- DARK
- HIGH_CONTRAST

### C. System insets and navigation

Android:
- Handle status-bar and navigation-bar insets.
- Maintain correct system icon contrast.
- Use appropriate edge-to-edge layout.
- Prevent content from overlapping system navigation controls.

Web:
- Use 100dvh.
- Respect env(safe-area-inset-top), env(safe-area-inset-bottom), and horizontal safe areas where applicable.
- Use flex layouts with min-h-0 and overflow handling.
- Remove restrictive reader-height clamps that unnecessarily reduce document space.

### D. Back navigation

Implement reliable Back-to-Library behaviour.

Prioritise closing open panels, sheets and presentation modes before closing the active document.

Android BackHandler and Web browser/navigation handlers must not conflict.

### E. Future layout architecture

Prepare clear layout slots for:

- TopChromeSlot.
- DocumentTabsSlot.
- StageOverlayContainer.
- FloatingPageHudSlot.
- BottomDockSlot.

These are architectural foundations, not permission to prematurely implement later-stage features.

### Verification

- Android compilation.
- Web TypeScript verification.
- Web production build.
- Reader navigation tests.
- Portrait, landscape and tablet screenshots.
- System-bar and safe-area verification.
- Back navigation verification.

No database migration should be introduced unless an independently demonstrated requirement exists.

---

## CHUNK 4B — Flexcil-Inspired Icon-Only Toolbar, Document Tabs and Compact Utility Dock

**Objective:** Transform the reader into a visually minimalistic, icon-oriented PDF workspace.

This is a critical product-design chunk.

### A. Top utility toolbar

Create a compact top toolbar.

Target visual height: approximately 44dp, with sufficiently large interactive hit areas.

Left-side controls:

- Back to Library.
- Grid / Page Overview.
- Quick Annotation.

Right-side controls:

- Search.
- Audio Study.
- Split View / More.
- Reader Settings.

Remove:
- Redundant ExamSet title.
- Hamburger menu from the active reader.
- Unnecessary textual navigation labels.
- Oversized toolbar elements.
- Redundant global study timer.

Every icon must have an appropriate accessibility description, even though its visible presentation is icon-only.

### B. Document tab strip

Implement a compact horizontal document tab strip.

Requirements:
- Scrollable tabs.
- Minimal separators.
- Amber active-document indicator.
- Compact close button.
- Pin and lock indicators.
- New-document or Library access.
- Overflow tab manager on narrow screens.
- Rename and duplicate.
- Group management.
- Reopen recently closed documents.
- Split-document functionality.

Preserve existing document-tab functionality.

### C. Bottom utility dock

Implement a compact dark bottom dock containing:

1. Page Overview / Grid.
2. Layers and Notes.
3. Export and Print.
4. Bookmarks and Outline.
5. Recall Cover.

Allow users to customise pinned tools using existing configuration mechanisms.

Maintain appropriate interactive target sizes without increasing the visible bar height unnecessarily.

### D. Floating page indicator

Replace the permanently visible full-width page scrubber with a compact floating page indicator.

Example:

`14 / 128`

On tapping:
- Expand a compact page navigation control.
- Show a slider.
- Provide First Page and Last Page.
- Support direct page-number entry.
- Display relevant chapter information where available.

Automatically collapse the expanded control when appropriate.

### E. Visual quality requirements

The result must follow the supplied Flexcil reference.

Avoid visual clutter, excessive borders, oversized text, unnecessary labels and redundant navigation.

Use consistent icon sizing, spacing, alignment, contrast and active-state indicators.

### Verification

Test all toolbar controls, document tabs, page navigation, phone responsiveness and accessibility labels.

---

## CHUNK 4C — Free 2D Floating Annotation Capsule

**Objective:** Provide a freely movable annotation toolbar similar to the floating tool capsule in the Flexcil reference.

### A. Positioning model

Extend the existing toolbar configuration with:

- floatingToolbarXNorm.
- floatingToolbarYNorm.
- floatingToolbarOrientation.
- floatingToolbarSnapEnabled.
- Existing collapsed and visibility preferences.

Use normalised coordinates between 0 and 1.

Preserve existing preferences through a deterministic backward-compatible migration.

### B. Drag behaviour

Support:
- Free horizontal movement.
- Free vertical movement.
- Dragging across the reading stage.
- Rotation and resize reflow.
- Safe boundary clamping.
- Optional magnetic snapping.
- Corner positioning.

Measure the actual container and capsule dimensions.

Never allow the toolbar to become inaccessible outside the screen.

### C. Gesture separation

Use a dedicated drag handle.

Dragging the capsule must not accidentally create PDF ink strokes.

Ensure that:
- Tool buttons remain independently clickable.
- PDF scrolling remains functional.
- Pinch-to-zoom remains functional.
- Stylus input does not conflict with toolbar movement.
- Pointer capture and event consumption are correctly scoped.

### D. Accessibility

Provide alternatives to dragging:

- Top-left snap.
- Top-right snap.
- Bottom-left snap.
- Bottom-right snap.
- Directional nudge.
- Reset position.
- Horizontal/vertical orientation switching.

Support keyboard positioning on Web.

### E. Contextual popovers

Tool settings must intelligently open in the available direction.

Automatically flip left/right and top/bottom when approaching screen edges.

### Verification

Test drag accuracy, screen rotation, split-screen resizing, accessibility alternatives and gesture conflicts on both platforms.

---

## CHUNK 4D — Immersive Reading Modes, Thumbnail Manager and Advanced Viewing

**Objective:** Provide flexible reading layouts for phones, tablets and desktops.

### A. Reading modes

Implement three modes:

1. STANDARD — reader controls remain visible.
2. IMMERSIVE — controls automatically hide after a configurable idle interval.
3. FOCUS PRESENTATION — maximum document visibility with a minimal exit control.

Support tap-to-reveal controls.

Ensure the system status and navigation bars remain usable.

### B. Visual page overview

Implement a thumbnail-based page manager.

Requirements:
- Virtualised thumbnail rendering.
- Page numbers.
- Bookmark indicators.
- Annotation counts.
- Audio cue indicators.
- Quick page jumping.
- Search-aware navigation.

Use bounded bitmap caches.

### C. Secondary PDF popup

Support a movable and resizable secondary PDF window inside the reader.

Use cases:
- Viewing an answer key.
- Comparing reference material.
- Keeping a syllabus PDF open.
- Comparing two study documents.

Provide a clean fallback on smaller screens.

### D. Reading layouts

Support:
- Single Page.
- Continuous Vertical.
- Two-Page Spread.
- Crop Margin Preview.
- Reading Ruler.

The Reading Ruler should support:
- Adjustable height.
- Configurable tint.
- Movement controls.
- Keyboard and accessibility alternatives.

---

## CHUNK 4E — Versioned Annotation Schema v2 and Safe Migration

**Objective:** Expand annotation capabilities without losing existing user annotations.

### A. Schema definition

Introduce a versioned annotation payload with schemaVersion = 2.

Support:

**Text markup**
- Highlight.
- Underline.
- Strikethrough.
- Squiggly underline.

Store normalised glyph or text-region geometry where available.

**Pen and ink**
- Fountain pen.
- Ballpoint.
- Pencil.
- Highlighter pen.
- Opacity.
- Stroke width.
- Input source.
- Optional pressure profile.
- Rendering blend mode.

**Shapes**
- Straight connectors.
- Elbow connectors.
- Curved connectors.
- Polygons.
- Callout bubbles.
- Numbered markers.

**Sticky notes**
- Anchored notes.
- Floating notes.
- Topic tags.
- Backlinks.
- Linked audio cue identifiers.

### B. Migration engine

Implement AnnotationSchemaMigrator.

Requirements:
- Detect old or missing schema versions.
- Upgrade old payloads safely.
- Make migration idempotent.
- Preserve original data.
- Preserve unknown fields where technically feasible.
- Validate coordinates and numerical values.
- Prevent malformed JSON from crashing the reader.

Do not rewrite the entire database unnecessarily.

Use backup-safe persistence.

### C. Stylus input policy

Add configurable:
- Stylus-only inking.
- Palm rejection.
- Touch input permission.
- Input-source detection.

Provide a graceful fallback when hardware does not expose pressure or stylus information.

---

## CHUNK 4F — Advanced Drawing Toolkit, Lasso Selection and Undo/Redo

**Objective:** Deliver a complete professional annotation editing experience.

### A. Text selection and markup

Web:
- Use available PDF text geometry from pdfjs-dist.
- Map text selections to page coordinates.
- Support word and line-level markup.

Android:
- Reuse existing PDF text indexing, structure parsing and OCR geometry.
- Use OCR word boxes where native text geometry is unavailable.
- Provide a visually consistent fallback for scanned documents.

### B. Drawing tools

Implement:
- Smooth pen.
- Pencil.
- Fountain pen.
- Highlighter.
- Eraser.
- Straight line.
- Shapes.
- Connectors.
- Callouts.

Maintain vector-based annotation storage where possible.

### C. Lasso selection

Allow users to:
- Select multiple annotations.
- Move selected objects.
- Resize.
- Recolour.
- Change stroke width.
- Copy and paste.
- Delete selected objects.

Preserve anchor geometry.

### D. Undo and redo

Implement isolated undo/redo histories.

Requirements:
- Per-document.
- Per-tab.
- Per-page.
- Maximum bounded history.
- Safe tab switching.
- Correct persistence after document reopening.

### E. Save-state indication

Show a subtle status indicator:

- Saved.
- Saving.
- Unsaved.

Do not allow silent data loss when the user closes a document.

---

## CHUNK 4G — Annotation Inspector and Advanced Filtering

**Objective:** Turn annotations into a structured study index.

### A. Adaptive inspector

On larger screens:
- Docked side panel.
- Approximately 320dp width where appropriate.

On phones:
- Bottom sheet or slide-over panel.

### B. Filters

Support:
- Highlight.
- Underline.
- Strikethrough.
- Ink.
- Shapes.
- Sticky notes.
- Masks.
- Colour.
- Page range.
- Topic tags.
- Audio-linked annotations.
- Notes with backlinks.

### C. Sorting

Provide:
- Page order.
- Recently modified.
- Annotation type.
- Topic.

### D. Navigation

Tapping an annotation must:
- Navigate to its page.
- Scroll to its location.
- Highlight its bounding region temporarily.
- Offer relevant editing actions.

Actions include:
- Edit.
- Delete.
- Copy snippet.
- Edit topic.
- Convert to flashcard.
- Jump to linked audio.

---

## CHUNK 4H — Independent Audio Study and Recording System

**Objective:** Implement a complete audio-study environment linked to PDF documents.

This is a major product feature and must receive proper attention.

### A. Independent audio architecture

Audio recordings must be stored separately from original PDF files.

Do not rewrite the PDF binary to attach recordings.

Create appropriate recording and audio-cue models.

Android:
- Add Room migration only after verifying the existing schema version.
- Introduce study_audio_recordings and study_audio_cues.
- Use foreign-key relationships and appropriate indexes.
- Store audio files inside app-private storage.
- Support safe deletion and orphan cleanup.

Web:
- Add corresponding IndexedDB stores.
- Store audio blobs independently.
- Use chunked persistence for longer recordings.
- Maintain document relationships.

### B. Recording controls

Provide:
- Start Recording.
- Pause.
- Resume.
- Stop.
- Cancel.
- Rename.
- Delete.
- Playback.

### C. Audio interface

Implement:
- Compact floating audio controller.
- Expanded recording sheet.
- Waveform visualisation.
- Recording duration.
- Playback position.
- Playback speed.
- Seek controls.

Playback speeds:
- 0.75x.
- 1.0x.
- 1.25x.
- 1.5x.
- 2.0x.

Provide:
- Rewind 10 seconds.
- Forward 10 seconds.
- Timestamp bookmarks.

### D. Android audio requirements

- Request microphone permission only when required.
- Explain permission denial.
- Use appropriate audio focus.
- Use atomic file-writing.
- Recover or clean incomplete recordings.
- Stop recording resources when the relevant session ends.
- Use app-private storage.

### E. Web audio requirements

- Use getUserMedia.
- Use MediaRecorder.
- Detect supported MIME formats.
- Stop microphone tracks after recording.
- Persist recordings progressively.
- Handle browser interruption and storage failures.

### F. Privacy

Never activate microphone recording without an explicit user action.

Provide clear recording indicators.

Never upload recordings automatically.

---

## CHUNK 4I — Bidirectional Audio and PDF Synchronisation

**Objective:** Provide timestamp-based audio navigation similar to advanced PDF study applications.

### A. Automatic audio cues

During recording, create timestamped events when:
- Page changes.
- Bookmark is added.
- Annotation is completed.
- User explicitly adds an audio cue.

Store:
- Recording ID.
- Timestamp.
- Document ID.
- Page number.
- Annotation ID where available.
- Relevant scroll position.
- Optional anchor geometry.

### B. Follow mode

During playback:
- Automatically navigate to the corresponding page.
- Highlight the associated annotation.
- Synchronise page transitions with audio timestamps.

### C. Annotation-linked playback

Tapping an audio indicator on an annotation should jump to the corresponding recording timestamp.

Use a configurable pre-roll, initially 1.5 seconds where possible.

### D. Reliability

Handle:
- Deleted annotations.
- Renamed recordings.
- Missing audio files.
- Changed page positions.
- Interrupted playback.

Maintain stable cue references.

---

## CHUNK 4J — Recall Cover Enhancement and Flashcard/MCQ Conversion

**Objective:** Convert PDF reading into active recall and examination preparation.

### A. Recall Cover

Enhance existing concealment functionality.

Support:
- Reveal All.
- Hide All.
- Temporarily Disable All.
- Per-document reopen policy.
- Floating cover handles.
- Resizing and repositioning.

Reopen policies:
- Keep Last State.
- Reset All Hidden.
- Reset All Revealed.

### B. PDF-to-flashcard conversion

Allow users to select:
- Highlighted text.
- Masked answers.
- Text regions.
- OCR regions.

Extract text and provide an editable conversion dialog.

Fields:
- Question.
- Answer.
- Explanation.
- Source document.
- Source page.
- Optional UPSC topic.

### C. MCQ conversion

Support:
- Question.
- Four or more configurable options.
- Correct answer.
- Explanation.
- Source reference.

Preserve backlinks to the originating PDF.

Do not silently generate or assume missing answers.

---

## CHUNK 4K — Split-Screen PDF and StudyNote Workspace

**Objective:** Enable users to study PDFs alongside structured notes.

### A. Secondary pane

Allow the secondary pane to display:
- Another PDF.
- ExamSet StudyNote.
- Markdown notebook.

### B. Selection transfer

Support sending:
- Selected text.
- Screenshot crop.
- Page reference.
- Annotation.
- Citation link.

### C. Markdown references

Use a stable document-reference format.

Example:

`[[pdf:documentId#p=14&rect=...]]`

### D. Backlinks

Clicking a reference in a StudyNote must:
- Open the correct document.
- Navigate to the correct page.
- Locate the referenced region.
- Highlight the corresponding passage where possible.

Handle missing documents gracefully.

---

## CHUNK 4L — Stage 4 Integration, Testing and Acceptance Gate

**Objective:** Verify all Stage 4 functionality before beginning Stage 5.

### Required verification

1. Annotation schema migration.
2. Kotlin and TypeScript JSON parity.
3. Audio recording persistence.
4. Audio cue synchronisation.
5. Recall Cover persistence.
6. Annotation undo/redo isolation.
7. Document tab persistence.
8. Floating toolbar geometry.
9. Accessibility verification.
10. Android and Web performance.

### Visual testing

Capture:
- Phone portrait.
- Phone landscape.
- Tablet.
- Desktop Web.
- Light and dark PDF appearances.
- Reader with audio controller.
- Reader with annotation inspector.
- Reader with split screen.

### Stress testing

Test:
- Large documents.
- Rapid page switching.
- Hundreds of annotations.
- Long audio recordings.
- Repeated opening and closing.
- Backgrounding and restoring.

### Acceptance gate

Do not begin Stage 5 until Stage 4L has passed the required verification and the user has explicitly approved it.

---

# STAGE 5 — ADVANCED PDF MANAGEMENT, EXPORT, REDACTION AND PRINTING

## CHUNK 5A — Document Metadata Inspector and Page Management Engine

**Objective:** Provide professional document-management functionality.

### A. Metadata inspector

Display actual PDF metadata where available:

- Author.
- Creator.
- Producer.
- PDF version.
- Creation date.
- Modification date.
- Encryption status.
- Page count.
- Physical page dimensions.
- Rotation.
- Bookmark count.
- Annotation count.
- Audio-linked content.

Distinguish unavailable metadata from empty metadata.

### B. Thumbnail page manager

Implement a visual page grid.

Support:
- Reordering.
- Rotating.
- Duplicating.
- Extracting.
- Deleting.
- Inserting blank pages.
- Inserting images.
- Importing pages from another PDF.

### C. Page operation engine

Create a dedicated PDF page-manipulation abstraction.

Operations must support transactional processing.

### D. Data remapping

Whenever pages change, correctly remap:
- Annotations.
- Bookmarks.
- Audio cues.
- Reading history.
- Search indexes.
- Page references.
- Knowledge links.

Maintain an explicit old-page-to-new-page mapping.

### E. Source protection

Default to Save as Copy.

Do not modify the original PDF unless the user explicitly chooses to overwrite it.

Use temporary files, atomic replacement where supported, and recoverable backups.

### Important technical requirement

Do not assume PdfRenderer or pdfjs-dist provides complete PDF writing capabilities.

Select and justify a suitable PDF manipulation strategy based on actual platform support, licensing, security, document fidelity, and project dependencies.

---

## CHUNK 5B — Multi-Format Export Engine

**Objective:** Provide professional export options for studying, printing, archiving and sharing.

### A. Annotated PDF

Support:
- Visible annotations.
- Shapes.
- Highlights.
- Sticky-note indicators.
- Optional masks.
- Page selection.
- Flattening options.

### B. Editable annotation package

Export:
- Original PDF reference or selected source PDF.
- Editable annotation JSON.
- Document metadata.
- Page references.
- Related notes.

### C. Image export

Support:
- PNG.
- Single page.
- Multiple pages.
- 150 DPI.
- 300 DPI.

Provide appropriate memory limits.

### D. Markdown study export

Export:
- Bookmarks.
- Notes.
- Highlights.
- Extracted text.
- Audio timestamps.
- Backlinks.
- Source-page references.

### E. Sharing

Use native Android sharing facilities and standard Web download mechanisms.

Provide clear export progress and error handling.

---

## CHUNK 5C — Permanent Redaction and Document Sanitisation

**Objective:** Implement genuine, irreversible redaction rather than merely placing black rectangles over readable text.

### A. Two-step redaction workflow

Step 1:
- Mark areas for redaction.
- Display affected pages.
- Preview the result.

Step 2:
- Explicitly confirm permanent redaction.
- Default to creating a new redacted copy.
- Allow original replacement only after a clear irreversible warning.

### B. Redaction processing

Remove or permanently obscure the underlying content.

The implementation must address:
- Original text operators.
- Embedded images.
- Page annotations.
- Searchable text.
- Metadata.
- Relevant cached OCR data.

A raster-based approach may be used where justified, but document quality and accessibility trade-offs must be explained.

### C. Verification

After redaction:
- Reopen the generated PDF.
- Extract text.
- Inspect page content.
- Verify that redacted information cannot be recovered through ordinary PDF text extraction or visual inspection.
- Check metadata and related search indexes.

OCR can be used as an additional check but must not be treated as definitive proof that all hidden PDF content has been removed.

### D. Failure handling

If verification fails:
- Reject the output.
- Preserve the original.
- Report the issue.
- Do not claim redaction success.

---

## CHUNK 5D — Native Printing and Print Layout

**Objective:** Deliver reliable printing on Android and Web.

### Android

Use the appropriate Android printing framework.

Implement:
- Print original.
- Print annotated.
- Include sticky-note appendix.
- Select page ranges.
- Conceal or reveal answer covers.
- Stream large documents page by page.

### Web

Support:
- Browser print.
- Print-specific layouts.
- Page-range selection.
- Annotation inclusion.
- Clean PDF printing.
- Two-pages-per-sheet study handouts.

Avoid disrupting the main reader's scroll position or application state.

---

## CHUNK 5E — Integrity, Recovery and Export Verification

**Objective:** Ensure PDF operations never silently corrupt user documents.

### Required testing

- SHA-256 integrity checks.
- Atomic-save verification.
- Interrupted page-operation recovery.
- Export cancellation.
- Storage failure handling.
- Redaction verification.
- Annotation remapping.
- Bookmark remapping.
- Audio cue remapping.
- Crash recovery.

Use fault-injection tests where practical.

Create test PDFs containing identifiable sentinel content for redaction tests.

Verify that original files remain intact when an operation fails.

### Acceptance gate

Stage 5 must not be approved until the page operations, export, redaction and recovery tests pass.

---

# STAGE 6 — EXAMSET ECOSYSTEM INTEGRATION, REVISION BOOK AND BACKUP VAULT

## CHUNK 6A — UPSC CSE Workspace Integration

**Objective:** Connect PDF Studio with the existing ExamSet UPSC preparation environment.

### A. Syllabus classification

Support structured associations with:

- GS Paper I.
- GS Paper II.
- GS Paper III.
- GS Paper IV.
- Essay.
- Prelims.
- CSAT.
- Optional subjects.
- Current Affairs.
- Previous Year Questions.

Allow more granular topic and subtopic tagging.

### B. Document relationships

Allow users to tag:
- Documents.
- Bookmarks.
- Annotations.
- Highlights.
- Sticky notes.
- Audio recordings.

### C. UPSC dashboard

Display related PDFs and pinned passages.

Allow one-tap navigation to the original PDF page and relevant passage.

### D. Data integrity

Reuse existing UPSC data models and classification logic wherever possible.

Do not create a parallel syllabus database without a demonstrated need.

---

## CHUNK 6B — Revision Book Telemetry and Study Analytics

**Objective:** Integrate genuine PDF study activity into ExamSet's analytics without distorting examination performance or completion metrics.

### A. Three independent metrics

**1. Visited Pages**

Count unique pages viewed for at least three seconds.

**2. Completed Pages / Revision Passes**

Only increase when:
- The user explicitly marks a page or chapter revised.
- A configured Recall Cover self-test is successfully completed.

Merely opening a page must not mark it completed.

**3. Real Study Time**

Track active foreground reading time.

Pause appropriately when:
- Application enters the background.
- Device screen is off.
- User is idle beyond the configured threshold.
- Reader is no longer actively in use.

### B. Analytics integration

Integrate with existing DailyStudyAnalytics models.

Display:
- Daily PDF study time.
- Visited pages.
- Completed revisions.
- Document-wise progress.
- UPSC topic breakdown.
- General study breakdown.

### C. Strict semantic separation

Do not inflate:
- Exam completion.
- MCQ accuracy.
- Test performance.
- Revision completion.

PDF activity must remain distinguishable from examination activity.

---

## CHUNK 6C — Backup Vault and Cross-Platform Data Portability

**Objective:** Provide a complete backup and restore mechanism for PDF Studio.

### A. Archive structure

Extend the existing backup architecture with a versioned StudyDocumentsBundle.

Include:
- Document metadata.
- PDF binaries.
- Annotations.
- Hierarchical bookmarks.
- Document sessions.
- Tab groups.
- Workspace preferences.
- Audio recordings.
- Audio cues.
- Optional search indexes.

### B. Deduplication

Use SHA-256-based file identification and deduplication.

Do not store duplicate copies of identical files unnecessarily.

### C. Backup manifest

Include:
- Archive version.
- File inventory.
- Checksums.
- Document relationships.
- Schema versions.
- Creation timestamp.
- Optional feature selection.

### D. Security

Implement:
- ZIP-slip protection.
- Canonical destination validation.
- File-size limits.
- Entry-count limits.
- Path validation.
- Checksum verification.
- Safe extraction.
- Transactional restoration.

### E. Restore modes

Provide:

1. Merge and Keep Newest.
2. Replace Existing Data.
3. Preview Restore.

Display the number of documents, annotations, bookmarks and recordings affected before committing.

### F. Cross-platform compatibility

Verify:
- Android export to Web restore.
- Web export to Android restore.

Do not require mandatory cloud authentication for local backup functionality.

---

## CHUNK 6D — Cross-Platform Automated Testing and Golden Parity

**Objective:** Verify that Android and Web maintain equivalent data behaviour.

### A. Shared test fixtures

Create shared fixtures for:
- Annotation schema.
- Floating capsule coordinates.
- Audio cues.
- UPSC associations.
- Revision metrics.
- Backup manifest.
- Document relationships.

### B. Golden parity tests

Verify that equivalent Kotlin and TypeScript models produce compatible serialised representations.

### C. Integration testing

Test:
- Backup and restore.
- Cross-platform document opening.
- Annotation persistence.
- Audio references.
- Page remapping.
- Revision analytics.

### D. Visual regression

Run available automated screenshot tests for:
- Phone.
- Tablet.
- Desktop.

Report any platform-specific visual differences.

---

## CHUNK 6E — Production Release Candidate Hardening

**Objective:** Prepare the complete PDF Studio feature set for production-level reliability.

### A. Android

Verify:
- ProGuard/R8 rules.
- Room migrations.
- Coroutine dispatchers.
- Background processing.
- File permissions.
- Storage cleanup.
- Memory management.
- Application lifecycle handling.

### B. Web

Verify:
- Production build.
- Bundle splitting.
- Lazy-loaded PDF Studio.
- IndexedDB quota handling.
- Storage recovery.
- Browser compatibility.
- Worker lifecycle.
- Memory usage.

### C. Security

Verify:
- No hardcoded secrets.
- No unnecessary storage permissions.
- No automatic microphone access.
- Safe file imports.
- Safe archive extraction.
- Proper document access controls.

### D. Release verification

Provide:
- Build results.
- Test results.
- Known issues.
- Performance observations.
- Dependency inventory.
- Release-readiness assessment.

### Acceptance gate

Stage 6 must be approved before beginning Stage 7.

---

# STAGE 7 — ADVANCED INTELLIGENCE, STYLUS, SPACED REPETITION AND KNOWLEDGE GRAPH

## CHUNK 7A — Advanced Pressure and Tilt Stylus Engine

**Objective:** Deliver a natural handwriting experience for supported stylus devices.

### A. Android input

Capture available:
- Pressure.
- Tilt.
- Orientation.
- Stylus type.
- Eraser input.
- Hover events.

### B. Web input

Use supported Pointer Events capabilities.

Detect:
- Pen input.
- Pressure.
- Tilt.
- Pointer type.
- Eraser capabilities where exposed.

### C. Stroke engine

Implement:
- Pressure-sensitive strokes.
- Fountain pen.
- Pencil texture.
- Smooth curves.
- Stroke tapering.
- Point interpolation.
- Bezier or equivalent smoothing.

### D. Palm rejection

Respect configurable stylus-only inking.

Prevent accidental touch input when stylus operation is active.

### E. Graceful fallback

When hardware does not support pressure or tilt, provide standard pen behaviour.

Never make basic annotation dependent on advanced hardware.

---

## CHUNK 7B — Offline Study Summariser and Concept Extractor

**Objective:** Generate useful study summaries directly from PDF content.

### A. Offline summarisation

Implement deterministic extractive summarisation.

Use:
- TF-IDF sentence ranking.
- Document headings.
- Paragraph structure.
- User highlights.
- Sticky notes.
- Important definitions.
- Configurable subject keywords.

### B. Output types

Generate:
- Chapter summaries.
- Page summaries.
- Key definitions.
- Important facts.
- Revision bullets.
- High-yield concepts.
- Important terminology.

### C. UPSC integration

Allow optional topic-aware prioritisation using existing UPSC classification.

### D. Optional AI provider

Create an abstract summarisation provider interface.

The default implementation must work offline.

Cloud AI must:
- Be optional.
- Require explicit activation.
- Use user-configured credentials or an approved provider integration.
- Never contain hardcoded API keys.
- Explain privacy implications before sending document content externally.

### E. Accuracy

Distinguish extracted facts from generated summaries.

Preserve source-page references.

Do not fabricate content when the document contains insufficient information.

---

## CHUNK 7C — SM-2 Spaced Repetition Integration

**Objective:** Convert PDF annotations and study material into a spaced-repetition revision system.

### A. Integration

Reuse the existing ExamSet SpacedRepetitionEngine wherever possible.

Support conversion from:
- Highlights.
- Recall Cover regions.
- Sticky notes.
- Important passages.
- Extracted definitions.

### B. Review interface

Create a PDF Active Recall Queue.

Allow users to review cards using:

- Again.
- Hard.
- Good.
- Easy.

### C. Scheduling

Use the existing SM-2 implementation and its established data semantics.

Do not create a competing scheduling engine.

### D. Revision Book integration

Only successfully completed review sessions should contribute to the appropriate revision metrics.

Preserve document and page backlinks.

---

## CHUNK 7D — Bidirectional Cross-Asset Knowledge Graph

**Objective:** Connect PDF knowledge with the broader ExamSet learning ecosystem.

### A. Asset relationships

Connect:

- PDF documents.
- PDF passages.
- Annotations.
- Bookmarks.
- Audio timestamps.
- StudyNotes.
- MCQ questions.
- Flashcards.
- Vocabulary entries.
- UPSC syllabus topics.

### B. Reference system

Use stable document and asset identifiers.

Example:

`examset://pdf/{documentId}#p={page}&ann={annotationId}`

### C. Backlink inspector

Every connected asset should be able to display its related references.

Example:
- Related PDF.
- Referenced page.
- Linked annotation.
- Associated audio.
- Related MCQ.
- Related StudyNote.

### D. Page remapping

When PDF pages are reordered, update dependent references through the established page-mapping mechanism.

### E. Performance

Avoid loading the entire knowledge graph into memory unnecessarily.

Use indexed lookups and incremental updates.

---

## CHUNK 7E — Voice Navigation, Read-Aloud and Accessibility

**Objective:** Enable hands-free interaction and accessible PDF study.

### A. Text-to-speech

Android:
- Use the native TextToSpeech framework.

Web:
- Use supported SpeechSynthesis APIs.

### B. Read-aloud

Support:
- Selected text.
- Current page.
- Page range.
- Chapter.
- Document sections where available.

### C. Reading synchronisation

Highlight the current word or sentence during playback where the underlying platform exposes sufficient timing information.

Allow the Reading Ruler to follow speech progression.

### D. Voice commands

Support available commands such as:

- Next Page.
- Previous Page.
- Bookmark This Page.
- Drop Audio Cue.
- Search Current Document.
- Open Reading Mode.

### E. Accessibility

Support:
- TalkBack.
- Screen readers.
- Keyboard navigation.
- Accessible annotation actions.
- Reveal Cover.
- Read Annotation.
- Open Audio.
- Accessible modal controls.

### F. Privacy and compatibility

Voice recognition must require explicit user activation.

Feature-detect platform support.

Do not assume all browsers support equivalent speech functionality.

Provide manual alternatives for unsupported environments.

---

## CHUNK 7F — Performance Diagnostics, Cache Management and Crash Recovery

**Objective:** Provide a reliable maintenance and diagnostic environment.

### A. Reader diagnostics sheet

Display local diagnostic information:

- PDF bitmap cache usage.
- Cache budget.
- Page render duration.
- OCR queue progress.
- Annotation persistence latency.
- Audio storage usage.
- Temporary-file cleanup status.
- Document integrity status.

### B. Maintenance actions

Provide:
- Flush Render Cache.
- Verify Document Integrity.
- Clean Orphaned Temporary Files.
- Retry Failed OCR.
- Inspect Storage Usage.

Require confirmation for destructive maintenance operations.

### C. Performance testing

Test:
- Large PDFs.
- Hundreds of pages.
- Thousands of annotations.
- Rapid page switching.
- Long recording sessions.
- Repeated document opening.
- Memory pressure.
- Background and foreground transitions.

### D. Telemetry policy

Diagnostics must remain local by default.

Do not introduce external user-tracking telemetry or transmit document content, filenames, annotations, or audio recordings without explicit consent.

### E. Final optimisation

Use measured performance data to optimise:
- Bitmap caching.
- Page rendering.
- Annotation rendering.
- OCR scheduling.
- Audio playback.
- IndexedDB access.
- Android background processing.

### Final acceptance gate

Stage 7F is the final technical verification and optimisation milestone.

Produce a complete release-readiness report.

---

# 3. GLOBAL UI/UX DESIGN REQUIREMENTS

These requirements apply throughout all stages.

## 3.1 Flexcil-inspired design philosophy

The PDF reader must retain the design characteristics of the supplied Flexcil screenshot.

The visual hierarchy must be:

1. PDF page — primary focus.
2. Annotation tools — immediately accessible.
3. Document tabs — compact and unobtrusive.
4. Page navigation — minimal.
5. Secondary functions — accessible through icon-based controls and contextual panels.

## 3.2 Interface rules

- Avoid unnecessary textual navigation labels.
- Avoid oversized title bars.
- Avoid unnecessary hamburger menus inside the active reader.
- Avoid redundant global navigation.
- Use compact icons.
- Use consistent icon families.
- Use clear active-state indicators.
- Use subtle dividers.
- Use a restrained accent colour.
- Avoid excessive card-based UI.
- Avoid unnecessary gradients and decorative effects.
- Preserve readable PDF content.
- Maintain appropriate touch targets.
- Respect safe areas.

## 3.3 Responsive design

The interface must adapt to:

**Phones**
- Compact toolbars.
- Horizontal scrollable document tabs.
- Bottom utility dock.
- Floating annotation capsule.
- Adaptive bottom sheets.

**Tablets**
- More available tool controls.
- Optional side inspector.
- Split-screen support.
- Larger document workspace.

**Desktop Web**
- Efficient keyboard interaction.
- Docked inspector.
- Responsive toolbars.
- Multi-document workspace.

Do not simply scale the phone layout to fit a tablet or desktop.

## 3.4 Accessibility

Follow applicable WCAG 2.2 AA requirements and Android accessibility practices.

Ensure:
- Meaningful icon descriptions.
- Keyboard navigation.
- Screen-reader support.
- Appropriate contrast.
- Adequate interactive targets.
- Non-drag alternatives.
- Accessible focus indicators.
- Accessible modal and popover behaviour.

Minimal visual design must never mean inaccessible interaction.

---

# 4. GLOBAL SECURITY, DATA INTEGRITY AND PERFORMANCE REQUIREMENTS

Apply these principles across all chunks.

### Data integrity
- Preserve original PDF files.
- Use transactional operations.
- Validate imported content.
- Preserve user annotations.
- Maintain referential integrity.
- Avoid silent overwrites.
- Support recovery after interrupted operations.

### Database integrity
- Use explicit migration versions.
- Test migrations from real previous schemas.
- Maintain backward-compatible backup formats.
- Avoid unnecessary schema changes.

### Security
- Validate all imported files.
- Prevent archive path traversal.
- Validate coordinates and numerical input.
- Protect app-private files.
- Request permissions only when needed.
- Keep credentials outside source code.
- Avoid unnecessary external data transmission.

### Performance
- Use bounded caches.
- Process large files incrementally.
- Use cancellable background tasks.
- Avoid loading entire large documents into memory.
- Recycle or release resources appropriately.
- Monitor memory usage.
- Avoid unnecessary UI recompositions and React renders.

### Platform parity
Maintain equivalent functionality wherever technically possible.

Where platform capabilities differ, explain the limitation and implement the best appropriate fallback.

Never claim identical support when the underlying platform APIs differ.

---

# 5. MANDATORY IMPLEMENTATION AND REPORTING FORMAT

For every individual chunk, follow this workflow.

## Before implementation

Provide:

1. Chunk objective.
2. Existing architecture inspection.
3. Relevant files.
4. Dependencies.
5. Existing functionality that must remain unchanged.
6. Proposed modifications.
7. Database or storage impact.
8. Risks.
9. Test plan.

Do not modify unrelated modules.

## During implementation

- Make focused changes.
- Maintain consistent naming.
- Reuse existing abstractions.
- Avoid duplicate implementations.
- Keep Android and Web models aligned.
- Preserve existing test identifiers.
- Do not introduce unnecessary dependencies.

## After implementation

Provide a detailed completion report containing:

| Item | Required information |
|---|---|
| Implementation | What was actually completed |
| Android files | Modified and created files |
| Web files | Modified and created files |
| Database | Migration and compatibility status |
| Tests | Actual executed test results |
| Build | Actual compilation/build status |
| UI | Screenshots and visual observations |
| Security | Relevant validation results |
| Performance | Measured results where available |
| Limitations | Unresolved problems |
| Recommendation | Whether the chunk is ready for approval |

Clearly distinguish:

- Implemented.
- Tested successfully.
- Tested with limitations.
- Not tested.
- Not implemented.

Never report a successful build or test without executing it.

## Honest scoring

Provide scores from 1 to 5 for:

1. Correctness.
2. Security.
3. Maintainability.
4. Long-term scalability.
5. Performance.
6. Android and Web compatibility.
7. Ease of reverting.
8. Usability.
9. Accessibility.

Explain any score below 5.

These scores must reflect actual implementation and verification, not projected quality.

---

# 6. STRICT DEVELOPMENT APPROVAL POLICY

This project must follow sequential development.

The implementation order is:

**Stage 4:** 4A → 4B → 4C → 4D → 4E → 4F → 4G → 4H → 4I → 4J → 4K → 4L.

**Stage 5:** 5A → 5B → 5C → 5D → 5E.

**Stage 6:** 6A → 6B → 6C → 6D → 6E.

**Stage 7:** 7A → 7B → 7C → 7D → 7E → 7F.

The user must inspect and explicitly approve every completed chunk before the next chunk begins.

If a chunk fails verification:
- Do not proceed.
- Explain the failure.
- Identify the responsible files or modules.
- Propose a correction.
- Re-test the corrected implementation.

Do not combine multiple chunks simply to save time.

Do not silently change the agreed roadmap.

If an architectural issue requires changing the roadmap, explain the reason and obtain approval.

---

# 7. IMMEDIATE EXECUTION INSTRUCTION

Begin with **Stage 4A only**.

First inspect the actual supplied project ZIP and establish the current Android and Web architecture.

Confirm the existing navigation state, PDF reader lifecycle, system insets, global workspace chrome, document persistence, and relevant tests.

Then provide the Stage 4A implementation plan.

Wait for explicit approval before modifying files.

After completing Stage 4A, provide the implementation report and wait for inspection and approval.

Do not start Stage 4B automatically.

The ultimate objective is to deliver a premium, minimalistic, highly functional PDF study environment that feels natural to modern users, follows the supplied Flexcil visual reference, and integrates deeply with ExamSet's broader examination-preparation ecosystem.

**Product principle: The document must remain the centre of attention. Every interface element must justify its presence through usefulness, accessibility, or necessary functionality.**
