# Wiki Link Feature - Implementation Progress

## Phase 4: Standard Transclusion - COMPLETE

### Summary

Implemented standard transclusion (`![[note]]`) with nested Milkdown rendering, path-based loop detection, and visual state feedback. Transclusions render as bordered blocks with clickable title headers, supporting nested transclusions and wiki-links within transcluded content.

### Files Created

| File | Purpose |
|------|---------|
| `src/plugins/standard-transclusion/loopDetection.ts` | Pure function for transclusion loop detection using ancestor path |
| `src/plugins/standard-transclusion/loopDetection.test.ts` | 14 unit tests for loop detection logic |
| `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` | Remark plugin for parsing `![[target]]` and `![[target\|alias]]` syntax |
| `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts` | 18 unit tests for remark plugin |
| `src/plugins/standard-transclusion/standardTransclusionNode.ts` | ProseMirror node schema (inline node with CSS block display) |
| `src/plugins/standard-transclusion/standardTransclusionNode.test.ts` | 21 unit tests for node schema |
| `src/plugins/standard-transclusion/StandardTransclusionView.tsx` | React NodeView with async loading state machine |
| `src/plugins/standard-transclusion/standardTransclusionView.ts` | Milkdown `$view` registration factory |
| `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` | Read-only nested Milkdown for rendering transcluded content |
| `src/plugins/standard-transclusion/standardTransclusion.css` | CSS styling with state classes |
| `src/plugins/standard-transclusion/index.ts` | Plugin barrel export with `standardTransclusionPlugin` |

### Files Modified

| File | Changes |
|------|---------|
| `src/components/ThorgMarkdownEditor.tsx` | Added transclusion plugin/view imports; plugin load order: transclusion BEFORE wiki-link |
| `src/context/WikiLinkContext.tsx` | Added `inheritedAncestorPath` prop for nested context inheritance |
| `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` | Uses `WikiLinkContextProvider` with extended ancestor path |

### Architecture

```
ThorgMarkdownEditor
|
+-- WikiLinkContextProvider (with currentNoteId)
    |
    +-- MilkdownEditorCore
        |
        +-- standardTransclusionView (if resolver provided)
            |
            +-- StandardTransclusionView (React component)
                |
                +-- NestedMilkdownEditor (read-only, with extended ancestorPath)
                    |
                    +-- WikiLinkContextProvider (inherited + noteId)
                        |
                        +-- nested MilkdownEditorCore
```

### Key Design Decisions

1. **Inline Node with CSS Block Display**: Node is `group: 'inline', inline: true` to allow parsing within paragraphs, but CSS `display: block` renders it as a visual block. This avoids "Cannot create node for paragraph" errors when transclusion appears within text.

2. **Plugin Load Order**: Transclusion plugin MUST load BEFORE wiki-link plugin so `![[target]]` is parsed before `[[target]]` (transclusion regex includes `!`, wiki-link doesn't).

3. **Sequential Fetch Pattern**:
   ```
   loading -> getMetadata -> loop check -> getContent -> resolved/loopDetected/notFound/error
   ```

4. **Loop Detection**: Uses `ancestorPath` from context. The `detectLoop()` function is a pure function for easy testing. Returns human-readable loop path (e.g., "A -> B -> A").

5. **Context Inheritance**: `WikiLinkContextProvider` accepts `inheritedAncestorPath` prop to extend the path for nested transclusions. This enables proper loop detection across any nesting depth.

6. **Read-Only Nested Editor**: `NestedMilkdownEditor` creates a new Milkdown instance with `editable: () => false`. It loads the same plugins (including transclusion) to support nested transclusions.

### State Machine

```typescript
type TransclusionState = 'loading' | 'resolved' | 'loopDetected' | 'notFound' | 'error';

// Transitions:
// loading -> resolved (content loaded successfully)
// loading -> loopDetected (target is in ancestorPath)
// loading -> notFound (resolver returns null metadata)
// loading -> error (fetch failed)
```

### CSS Classes

```css
.standardTransclusion           /* Base container - renders as block via display: block */
.standardTransclusion.loading   /* Async resolution pending */
.standardTransclusion.resolved  /* Content loaded successfully */
.standardTransclusion.loopDetected /* Circular reference detected */
.standardTransclusion.notFound  /* Target note doesn't exist */
.standardTransclusion.error     /* Resolution failed */

.standardTransclusionHeader     /* Header with title link */
.standardTransclusionHeaderLink /* Clickable title (navigates to note) */
.standardTransclusionContent    /* Content area with nested Milkdown */
.standardTransclusionLoading    /* Loading indicator */
.standardTransclusionLoopMessage /* Loop detection message */
.standardTransclusionNotFound   /* Not found message */
.standardTransclusionError      /* Error message */
.standardTransclusionPlaceholder /* Static placeholder when no resolver */
```

### Verification Results

| Check | Result |
|-------|--------|
| `npm run build` | PASSED |
| `npm run lint` | PASSED |
| Unit Tests | PASSED - 53 new tests for Phase 4 |
| Manual Testing | PASSED - All acceptance criteria verified |

### Acceptance Criteria Status

| Criterion | Status |
|-----------|--------|
| `![[tips-and-tricks]]` renders as bordered block with title header | PASS |
| Nested transclusion works (`![[features]]` containing `![[tips-and-tricks]]`) | PASS |
| Self-reference loop detected: "note-008 -> note-008" message shown | PASS |
| Mutual loop detected: "note-005 -> note-006 -> note-005" message shown | PASS |
| Title header clickable (triggers `onWikiLinkClick`) | PASS |
| Transcluded content is read-only | PASS |
| Wiki-links inside transcluded content work | PASS |
| Round-trip: `![[target]]` preserved in markdown output | PASS |

### Technical Fixes During Implementation

1. **Plugin Load Order**: `![[target]]` was being parsed as `!` + `[[target]]` wiki-link. Fixed by loading transclusion BEFORE wiki-link.

2. **Block Node Inside Paragraph**: "Cannot create node for paragraph" errors when block-level node was inside paragraph. Fixed by making node inline with CSS block display.

3. **TypeScript Null Safety**: `resolver` possibly null inside async closure despite null check. Fixed by capturing resolver in local const before async function.

### No Deviations

Implementation follows the Phase 4 plan exactly.

---

## Phase 3: NodeView with Async Resolution - COMPLETE

### Summary

Implemented React NodeView rendering for wiki-links with async metadata resolution, visual state feedback, and click handling. Wiki-links now display resolved titles from the resolver, show visual states (loading, resolved, broken, error), and trigger navigation callbacks on click.

### Files Created

| File | Purpose |
|------|---------|
| `src/context/WikiLinkContext.tsx` | React Context providing resolver and callbacks to WikiLinkView components |
| `src/context/index.ts` | Barrel export for context |
| `src/plugins/wiki-link/WikiLinkView.tsx` | React NodeView component with async resolution and state-based CSS |
| `src/plugins/wiki-link/wikiLinkView.ts` | Milkdown `$view` registration factory |
| `src/plugins/wiki-link/WikiLinkView.test.tsx` | 25 unit tests for component logic |
| `src/context/WikiLinkContext.test.tsx` | 11 unit tests for context logic |

### Files Modified

| File | Changes |
|------|---------|
| `src/components/ThorgMarkdownEditor.tsx` | Added `wikiLinkResolver`, `currentNoteId`, `onWikiLinkClick` props; wrapped with `WikiLinkContextProvider`; conditional loading of `wikiLinkView` |
| `src/plugins/wiki-link/index.ts` | Exported `createWikiLinkView` and `WikiLinkView` |
| `src/plugins/wiki-link/wikiLink.css` | Added state classes: `.loading`, `.resolved`, `.broken`, `.error` |
| `src/plugins/wiki-link/wikiLinkNode.ts` | Removed click handler from `toDOM` (NodeView handles clicks) |
| `src/dev/DevBootstrapApp.tsx` | Wired wiki-link props to ThorgMarkdownEditor |

### Architecture

```
ThorgMarkdownEditor
|
+-- WikiLinkContextProvider
|   |
|   +-- ProsemirrorAdapterProvider (required for useNodeViewFactory)
|       |
|       +-- MilkdownProvider
|           |
|           +-- MilkdownEditorCore
|               |
|               +-- Milkdown
|                   |
|                   +-- wikiLinkView (conditionally loaded)
|                       |
|                       +-- WikiLinkView (React component)
```

### Key Design Decisions

1. **Single WikiLinkView Component**: All states (loading, resolved, broken, error) handled with conditional CSS class, following KISS principle.

2. **Conditional View Loading**:
   - `wikiLinkPlugin` (parsing/schema) - ALWAYS loaded
   - `wikiLinkView` (React NodeView) - Loaded ONLY when resolver is provided
   - When no resolver, static `toDOM` rendering is used

3. **Context Flow**:
   - `ThorgMarkdownEditor` receives props
   - `WikiLinkContextProvider` wraps `MilkdownProvider`
   - `WikiLinkView` consumes context via `useWikiLinkContext()`

4. **State Machine**: `loading` -> `resolved` | `broken` | `error`

5. **Display Text Priority**: `alias > resolved title > target`

6. **Broken Link Indicator**: "(create)" appended as text, matching Obsidian convention

### New Props on ThorgMarkdownEditor

```typescript
interface ThorgEditorProps {
  inMarkdown: string;
  onUserEdit: (edit: UserEdit) => void;

  // NEW: Wiki Link Support
  wikiLinkResolver?: WikiLinkResolver;
  currentNoteId?: string;
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
}
```

### CSS Classes

```css
.wikiLink.loading   /* Async resolution pending */
.wikiLink.resolved  /* Note exists, metadata loaded */
.wikiLink.broken    /* Note does not exist */
.wikiLink.error     /* Resolution failed */
```

### Verification Results

| Check | Result |
|-------|--------|
| `npm run build` | PASSED |
| `npm run lint` | PASSED |
| Unit Tests | PASSED - 106 total tests (36 new for Phase 3) |

### Acceptance Criteria Status

| Criterion | Status |
|-----------|--------|
| Wiki links show title from `getMetadataForWikiLink()` result | PASS |
| Loading state briefly visible (CSS class applied) | PASS |
| Non-existent links show broken state with "(create)" indicator | PASS |
| Resolution errors show error state styling | PASS |
| Clicking wiki link triggers `onWikiLinkClick` callback | PASS |
| Context provides resolver to all WikiLinkView instances | PASS |
| `currentNoteId` prop passed and stored in context | PASS |
| DevBootstrapApp navigation works: click link -> navigate to note | PASS |
| Integration tests: mock resolver -> verify correct title display | PASS |
| Integration tests: null resolution -> verify broken state | PASS |
| Integration tests: click -> verify callback with correct WikiLinkTarget | PASS |

### No Deviations

Implementation follows the Phase 3 plan exactly.

---

## Phase 2: Basic Wiki Link Node - COMPLETE

### Summary

Implemented the Milkdown wiki-link plugin with parsing, rendering, and input rule support. Wiki-links now parse from markdown, render as styled inline elements, and can be created by typing `[[target]]` in the editor.

### Files Created

| File | Purpose |
|------|---------|
| `src/constants/ThorgMarkdownEditorConstants.ts` | Constants: `WIKI_LINK_ALIAS_DIVIDER`, `WIKI_LINK_PATTERN_CORE` |
| `src/constants/index.ts` | Barrel export for constants |
| `src/plugins/wiki-link/remarkWikiLink.ts` | Remark plugin for MDAST parsing |
| `src/plugins/wiki-link/remarkWikiLink.test.ts` | 15 unit tests for remark plugin |
| `src/plugins/wiki-link/wikiLinkNode.ts` | ProseMirror node schema |
| `src/plugins/wiki-link/wikiLinkNode.test.ts` | 17 unit tests for node schema |
| `src/plugins/wiki-link/wikiLinkInputRule.ts` | Input rule for live typing |
| `src/plugins/wiki-link/wikiLinkInputRule.test.ts` | 13 unit tests for input rule |
| `src/plugins/wiki-link/wikiLink.css` | Global CSS styles for wiki-links |
| `src/plugins/wiki-link/index.ts` | Plugin barrel export with `wikiLinkPlugin` |

### Files Modified

| File | Change |
|------|--------|
| `src/components/ThorgMarkdownEditor.tsx` | Added import and `.use(wikiLinkPlugin)` |

### Architecture

```
Markdown: [[welcome]] or [[welcome|alias]]
         |
         v
   [remarkWikiLink] - Parse text to MDAST nodes
         |
         v
   MDAST: { type: 'wikiLink', target, alias }
         |
         v
   [wikiLinkNode.parseMarkdown] - MDAST to ProseMirror
         |
         v
   ProseMirror Node: { type: 'wikiLink', attrs: { target, alias } }
         |
         v
   [wikiLinkNode.toDOM] - ProseMirror to DOM
         |
         v
   DOM: <span class="wikiLink" data-wiki-link data-target="...">...</span>
```

### Key Implementation Details

1. **Shared Regex Pattern**: `WIKI_LINK_PATTERN_CORE` in constants prevents divergence between remark plugin and input rule.

2. **Global CSS (not module)**: Using global `.wikiLink` class because `toDOM` returns static DOM elements. CSS modules will be used in Phase 3 with React NodeViews.

3. **Click Handler**: Logs to console in Phase 2. Phase 3 will wire to `onWikiLinkClick` prop.

4. **Test Environment**: Tests use `@vitest-environment node` directive to avoid jsdom ESM compatibility issues.

### Verification Results

| Check | Result |
|-------|--------|
| `npm run build` | PASSED |
| Unit Tests | PASSED - 45 tests (15 + 17 + 13) |
| Visual Verification (Playwright) | PASSED - Wiki-links render with cyan styling |
| Input Rule | PASSED - Typing `[[test]]` creates wiki-link node |
| Click Handler | PASSED - Console shows "Wiki link clicked: [[target]]" |
| Round-trip | PASSED - Markdown preserved in VSCode emulator output |

### Acceptance Criteria Status

| Criterion | Status |
|-----------|--------|
| `[[welcome]]` in markdown parses and renders as wiki-link node | PASS |
| `[[target\|alias]]` renders displaying the alias | PASS |
| Wiki-link nodes serialize back to correct markdown syntax | PASS |
| Typing `[[test]]` in editor creates wiki-link node (input rule) | PASS |
| CSS classes applied: `.wikiLink` visible in DOM | PASS |
| Unit tests pass | PASS |
| Build succeeds | PASS |

### No Deviations

Implementation follows the Phase 2 plan exactly, with minor revisions per review:
- Tests are collocated (not in `__tests__/` subdirectory)
- MDAST custom properties (`target`, `alias`) verified to survive parsing pipeline

---

## Phase 1: CSS Foundation - COMPLETE (REVIEWED: APPROVED)

### Summary

Implemented the CSS variable infrastructure for theming wiki-link and transclusion elements.

### Files Created

| File | Purpose |
|------|---------|
| `src/styling/editor-variables.css` | CSS variable definitions (Nord-derived, themeable) |
| `src/styling/index.css` | Entry point with imports and class naming documentation |

### Files Modified

| File | Change |
|------|--------|
| `src/main.tsx` | Added import for `./styling/index.css` |

### CSS Variables Defined

**Base Colors:**
- `--thorg-editor-text-color`, `--thorg-editor-text-secondary`, `--thorg-editor-background`

**Link Colors:**
- `--thorg-editor-link-color`, `--thorg-editor-link-hover-color`

**State Colors:**
- `--thorg-editor-loading-color`, `--thorg-editor-error-color`, `--thorg-editor-error-background`

**Transclusion Colors:**
- `--thorg-editor-transclusion-border`, `--thorg-editor-transclusion-background`, `--thorg-editor-transclusion-header-background`

**Typography, Spacing, Borders, Transitions:**
- `--thorg-editor-font-family`, `--thorg-editor-font-size-small`
- `--thorg-editor-spacing-xs`, `--thorg-editor-spacing-sm`, `--thorg-editor-spacing-md`
- `--thorg-editor-border-radius`, `--thorg-editor-border-width`
- `--thorg-editor-transition-duration`

### Class Naming Convention (Documented)

**Wiki-Link:**
- `.wikiLink`, `.wikiLink.loading`, `.wikiLink.resolved`, `.wikiLink.broken`, `.wikiLink.error`

**Transclusion:**
- `.standardTransclusion`, `.standardTransclusion.block`, `.standardTransclusion.inline`
- `.standardTransclusion.loading`, `.standardTransclusion.loopDetected`, `.standardTransclusion.error`
- `.standardTransclusionHeader`, `.standardTransclusionContent`

### CSS Module Pattern (Documented)

Component-specific styles will be colocated with components:
```
src/components/wiki-link/
  WikiLinkNode.tsx
  WikiLinkNode.module.css

src/components/transclusion/
  TransclusionNode.tsx
  TransclusionNode.module.css
```

### Verification Results

| Check | Result |
|-------|--------|
| `npm run build` | PASSED |
| `npm run lint` | PASSED |
| `npm run dev` | PASSED - Dev bootstrap renders without styling errors |
| Visual verification (Playwright) | PASSED - Screenshot confirms no visual regressions |

### No Deviations

Implementation follows the CSS strategy specification exactly.

---

## Phase 1 Review Result: APPROVED

**Reviewer**: Implementation Reviewer
**Date**: 2026-01-22

### Acceptance Criteria Verification

| Criterion | Status |
|-----------|--------|
| `src/styling/editor-variables.css` contains all variables from CSS strategy | PASS |
| `src/styling/index.css` imports variables file | PASS |
| CSS module pattern documented | PASS |
| Class naming convention documented in `index.css` | PASS |
| Variables are importable/usable from React components | PASS |
| Dev bootstrap renders without styling errors | PASS |

### Issues Found

None.

### Code Quality Assessment

**Strengths:**
1. Complete variable coverage - All 16 CSS variables defined with exact matching values
2. Well-organized structure - Variables grouped by purpose with clear section headers
3. Good documentation - Clear TSDoc-style comments explaining purpose and usage
4. Clean import chain - `main.tsx` -> `index.css` -> `editor-variables.css`
5. Forward-looking documentation - CSS module pattern and class naming convention documented for future phases

Ready to proceed to Phase 2.

---

## Phase 0: Dev Bootstrap Setup - COMPLETE

### Summary

Phase 0 implementation establishes the development testing infrastructure for wiki-link feature development. All planned deliverables have been completed.

### Files Created/Modified

#### New Files

| File | Description |
|------|-------------|
| `src/types/wiki-link.ts` | Interface definitions for WikiLinkTarget, WikiLinkMetadata, NoteContent, WikiLinkResolver |
| `src/types/index.ts` | Barrel export for types |
| `src/dev/DevWikiResolver.ts` | Mock implementation of WikiLinkResolver with 8 test notes |
| `src/dev/DevWikiResolver.test.ts` | 25 unit tests for DevWikiResolver (data-driven where appropriate) |

#### Modified Files

| File | Changes |
|------|---------|
| `src/dev/DevBootstrapApp.tsx` | Added currentNoteId state, devWikiResolver, handleWikiLinkClick, note indicator UI, updated DEFAULT_MARKDOWN with wiki link test content |
| `src/dev/DevBootstrapApp.css` | Added note indicator styling (dark and light modes) |
| `src/test/usecase/bracket-escaping.test.tsx` | Fixed pre-existing TypeScript type import error (added `type` keyword) |

### Verification Results

| Check | Result |
|-------|--------|
| `npm run build` | PASSED - TypeScript compiles without errors |
| `npx vitest run --environment node src/dev/DevWikiResolver.test.ts` | PASSED - 25/25 tests |
| `npm run dev` | PASSED - Dev server starts, note indicator shows "Dev Document" |
| Visual verification (Playwright) | PASSED - Screenshot confirms UI layout and content |

---

## Files Reference

| Phase | File | Absolute Path |
|-------|------|---------------|
| 2 | Constants | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/constants/ThorgMarkdownEditorConstants.ts` |
| 2 | Remark Plugin | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/remarkWikiLink.ts` |
| 2 | Node Schema | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLinkNode.ts` |
| 2 | Input Rule | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLinkInputRule.ts` |
| 2 | CSS Styles | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLink.css` |
| 2 | Plugin Index | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/index.ts` |
| 1 | CSS Variables | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/styling/editor-variables.css` |
| 1 | CSS Entry | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/styling/index.css` |
| 0 | Type Definitions | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/types/wiki-link.ts` |
| 0 | Mock Resolver | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/dev/DevWikiResolver.ts` |
| 0 | Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/dev/DevWikiResolver.test.ts` |
| 0 | DevBootstrapApp | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/dev/DevBootstrapApp.tsx` |
| 3 | WikiLinkContext | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/context/WikiLinkContext.tsx` |
| 3 | WikiLinkView | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/WikiLinkView.tsx` |
| 3 | wikiLinkView Factory | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLinkView.ts` |
| 3 | WikiLinkView Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/WikiLinkView.test.tsx` |
| 3 | Context Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/context/WikiLinkContext.test.tsx` |
| 4 | Loop Detection | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/loopDetection.ts` |
| 4 | Loop Detection Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/loopDetection.test.ts` |
| 4 | Remark Plugin | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/remarkStandardTransclusion.ts` |
| 4 | Remark Plugin Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts` |
| 4 | Node Schema | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusionNode.ts` |
| 4 | Node Schema Tests | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusionNode.test.ts` |
| 4 | StandardTransclusionView | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/StandardTransclusionView.tsx` |
| 4 | View Factory | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusionView.ts` |
| 4 | NestedMilkdownEditor | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` |
| 4 | CSS Styles | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/standardTransclusion.css` |
| 4 | Plugin Index | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/index.ts` |
