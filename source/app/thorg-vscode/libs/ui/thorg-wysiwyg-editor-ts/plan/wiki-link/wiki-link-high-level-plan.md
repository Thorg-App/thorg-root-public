# Wiki Link Feature - High-Level Design

## Summary

This document defines the high-level approach for implementing wiki links and transclusion in the Milkdown-based markdown editor. The design prioritizes simplicity (80/20 principle) while maintaining the library's core principle of being purely UI-focused.

**Detailed artifacts:**
- Research: `.ai_out/wiki-link/RESEARCH__PUBLIC.md`
- Architecture: `.ai_out/wiki-link/ARCHITECT__PUBLIC.md`
- CSS Strategy: `./supporting/css-style-rec.md`

---

## Features

| Feature | Syntax | Description |
|---------|--------|-------------|
| Wiki Link | `[[note-name]]` | Inline clickable link showing note title |
| Aliased Link | `[[note\|alias]]` or `[[alias\|note]]` | Link with custom display text (configurable) |
| Standard Transclusion (block) | `![[note-name]]` on own line | Embeds content as bordered block with full wiki-link support |
| Standard Transclusion (inline context) | `text ![[note]] more text` | **V1**: Breaks into block transclusion (text before / block / text after). **V2**: Inline rendering. |

**Naming note**: "Standard Transclusion" (`![[note]]`) is named to differentiate from future transclusion types like Children Transclusion (`c![[note]]`).

---

## Architecture Overview

```
ThorgMarkdownEditor
│
├── Props (extended)
│   ├── wikiLinkResolver?: WikiLinkResolver
│   ├── wikiLinkConfig?: WikiLinkConfig
│   ├── currentNoteId: string              // Required for loop detection
│   └── onWikiLinkClick?: (wikiLinkTarget: WikiLinkTarget) => void
│
├── Constants (ThorgMarkdownEditorConstants.ts)
│   └── WIKI_LINK_ALIAS_DIVIDER = '|'
│
├── WikiLinkContext (React Context)
│   ├── resolver: WikiLinkResolver
│   ├── config: WikiLinkConfig
│   ├── onWikiLinkClick: callback
│   └── ancestorPath: string[]             // Note IDs for loop detection
│
└── wikiLinkPlugin (conditional - only loaded when resolver provided)
    ├── remarkWikiLink              (markdown parsing)
    ├── wikiLinkNode                (ProseMirror schema)
    ├── WikiLinkView                (React NodeView with async title)
    │   └── WikiLinkLoading         (shows target text during async resolution)
    ├── remarkStandardTransclusion  (markdown parsing)
    ├── standardTransclusionNode    (ProseMirror schema)
    └── StandardTransclusionView    (React NodeView with nested Milkdown, readonly)
```

---

## Key Interface

```typescript
/**
 * Strongly-typed representation of a wiki link target.
 * Parsed from [[target]] or [[target|alias]] (or [[alias|target]] depending on config).
 */
interface WikiLinkTarget {
  /** The note identifier/path from the wiki link */
  target: string;
  /** Optional display alias from [[target|alias]] syntax */
  alias?: string;
}

interface WikiLinkMetadata {
  /** Display title for the note */
  title: string;
  /** Unique note identifier (used for loop detection) */
  id: string;
}

interface NoteContent {
  /** Raw Markdown content without frontmatter. Milkdown renders this directly. */
  rawMarkdownWithoutFrontmatter: string;
}

interface WikiLinkResolver {
  /**
   * Get note metadata. Returns null if note doesn't exist.
   * Used for display (title) and loop detection (id).
   *
   * @param wikiLinkTarget - The parsed wiki link target (target + optional alias)
   * @returns Metadata with title and unique ID, or null if not found
   */
  getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<WikiLinkMetadata | null>;

  /**
   * Get note content for transclusion. Returns null if note doesn't exist.
   * Returns NoteContent with raw Markdown (NOT HTML) - Milkdown renders it within the transclusion block.
   * Supports nested transclusion: returned Markdown may contain `![[other-note]]`.
   *
   * @param wikiLinkTarget - The parsed wiki link target (target + optional alias)
   */
  getContent(wikiLinkTarget: WikiLinkTarget): Promise<NoteContent | null>;
}

interface WikiLinkConfig {
  aliasPosition: 'afterTarget' | 'beforeTarget';  // [[target|alias]] vs [[alias|target]]
}

// Constant in ThorgMarkdownEditorConstants.ts
// export const WIKI_LINK_ALIAS_DIVIDER = '|';

/**
 * Callback when user clicks a wiki link.
 * @param wikiLinkTarget - The parsed wiki link target (target + optional alias)
 *
 * Design principle: This is a "dumb" UI callback. The consumer is responsible
 * for determining whether the target exists at click time (e.g., calling
 * getMetadataForWikiLink() again) rather than relying on potentially stale
 * render-time resolution.
 */
type OnWikiLinkClick = (wikiLinkTarget: WikiLinkTarget) => void;
```

---

## Key Design Decisions

| # | Decision | Rationale |
|---|----------|-----------|
| 1 | **Resolver is optional** | If not provided, wiki-link plugin isn't loaded. Editor works as basic markdown editor. Milkdown's plugin architecture supports clean conditional loading with no complexity overhead. This keeps the door open for rendering non-note-based markdown files (e.g., standalone documentation) with this same editor component. |
| 2 | **Consumer owns caching** | Interface makes no assumptions. Consumer implements caching strategy. |
| 3 | **Click emits WikiLinkTarget** | Library emits `onWikiLinkClick(wikiLinkTarget: WikiLinkTarget)`. Consumer receives strongly-typed target (with optional alias) and determines current existence status at click time. This follows the "dumb UI component" principle—consumer has most up-to-date info rather than relying on stale render-time resolution. |
| 4 | **V1: All transclusions render as blocks** | Block transclusion (`![[note]]` on its own line): Bordered container with title header. Inline context (`text ![[note]] more`): V1 breaks paragraph into: text before → block transclusion → text after. V2 will add true inline rendering. |
| 5 | **Static transclusion (evolvable to editable)** | V1 uses read-only content rendering. Architecture should NOT block future evolution to editable transclusion. NodeView approach with React components supports this evolution path. |
| 6 | **React Context for NodeViews** | WikiLinkResolver, callbacks, and ancestor path reach NodeViews via React Context. This is the correct approach because: (1) NodeViews are React components that need access to resolver/config/path, (2) Context avoids prop drilling through Milkdown's plugin system which doesn't support custom props, (3) Nested Milkdown instances can inherit and extend the context (adding to ancestorPath), (4) Standard React pattern for cross-cutting concerns. |
| 7 | **Path-based loop detection using Note IDs** | Path is tracked via React Context as an ordered array of Note IDs (not note names). Using Note IDs ensures uniqueness across vaults and handles future multi-naming support. TransclusionView checks if current note's ID exists in ancestor path before fetching. If found, renders: "Transclusion loop detected: A → B → A". The initial note's ID must be provided via `currentNoteId` prop to start the path. |
| 8 | **Error handling** | NodeViews catch errors, render target with error class, never crash. |
| 9 | **getContent returns Markdown** | Raw Markdown returned, Milkdown renders it. Supports nested `![[transclusions]]` naturally. |
| 10 | **Alias divider is a constant** | The PIPE character is defined as `WIKI_LINK_ALIAS_DIVIDER` in `ThorgMarkdownEditorConstants.ts`. Not configurable—standard convention across wiki systems. |
| 11 | **Nested Milkdown for transclusion content** | TransclusionView creates a nested Milkdown instance configured in read-only mode with the same plugins. **Read-only is enforced via ProseMirror's `editable: false` prop** on the EditorView. This enables wiki links and nested transclusions within transcluded content to render correctly. The read-only mode is enforced even though the architecture supports future editable transclusion. |

PIPE character `|` is used as alias divider in `[[target|alias]]` syntax.

---

## Trade-offs

| Decision | Chosen Approach | Alternative | Why |
|----------|-----------------|-------------|-----|
| Transclusion | Static (read-only) | Embedded editor | 80/20 - static covers most cases. Editable is a future evolution path—architecture should support this without requiring rewrites. |
| Alias parsing | Custom regex | remark-wiki-link npm | Full control, no dependency |
| Config scope | Per-editor props | Global singleton | Supports multiple conventions in same app |
| Loop detection | Path-based with Note IDs | Arbitrary max depth or note names | Note IDs are guaranteed unique (names can collide across vaults). Path-based is precise (detects actual loops), max depth is arbitrary. |
| Transclusion content | Nested Milkdown (read-only) | ReactMarkdown or lighter renderer | Nested Milkdown enables full wiki-link support in transcluded content and sets up future editing capability. |
| Click callback | WikiLinkTarget (target + alias) | Target + exists flag | Consumer should fetch fresh exists status at click time (dumb UI principle). Typed `WikiLinkTarget` provides target and alias without adding staleness. |
| Inline transclusion (V1) | Break to block | True inline rendering | 80/20: Block-only is simpler, covers most use cases. V2 adds true inline rendering. |

---

## Standard Transclusion Visual Design

### Block Standard Transclusion (on its own line)

```
┌─────────────────────────────────────────────────────────────────┐
│                                          [Note Title →]         │
│                                                                 │
│  Transcluded content appears here, rendered as markdown.        │
│                                                                 │
│  - Can include nested transclusions                             │
│  - Wiki links work within transcluded content                   │
│  - Maintains consistent styling with main editor                │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘

Note Title: Smaller font, positioned top-right, clickable (triggers onWikiLinkClick)
Border: Subtle, all sides, distinguishes embedded content from main document
```

### Inline Context Standard Transclusion (V1: Block Rendering)

When transclusion appears within paragraph text, V1 breaks it into separate blocks:

```
text before ![[note-name]] text after
          ↓
text before

┌─────────────────────────────────────────────────────────────────┐
│                                          [Note Title →]         │
│  Transcluded content as bordered block                          │
└─────────────────────────────────────────────────────────────────┘

text after
```

- V1: Always renders as bordered block transclusion
- Paragraph is split: content before transclusion, block, content after
- **V2 (future)**: Will add true inline rendering with hover indication

---

## Scope Decisions

### In Scope (V1)
- [x] Basic wiki links `[[note]]`
- [x] Aliased links `[[note|alias]]`
- [x] Block standard transclusion `![[note]]` (bordered container + title header)
- [x] Inline context standard transclusion (breaks to block: text before / block / text after)
- [x] Nested standard transclusion support (transclusion within transclusion)
- [x] Path-based loop detection using Note IDs
- [x] Async metadata resolution (title + id) with `WikiLinkLoading` component
- [x] Broken link styling ("create note" affordance)
- [x] Click event emission
- [x] Read-only transcluded content with full wiki-link support (via `editable: false`)
- [x] CSS foundation with themeable variables (see `./supporting/css-style-rec.md`)

### Out of Scope (V2 / Deferred)
- [ ] True inline standard transclusion rendering (V1 breaks to block)
- [ ] Autocomplete on `[[` (deferred - focus on core wiki-link first)
- [ ] Heading anchors `[[note#heading]]`
- [ ] Editable transclusion (future evolution - architecture supports this)
- [ ] Escape sequences `\[[not-a-link]]`
- [ ] Tag syntax `#tag-name` (separate feature)
- [ ] Other transclusion types (e.g., `c![[childrenTransclusion]]`) - separate feature

---

## Implementation Phases

**Process**: Each phase is IMPLEMENTED, TESTED, and REVIEWED in its own sub-agent before moving to the next phase. This ensures incremental validation and prevents compounding issues.

| Phase | Scope | Deliverables |
|-------|-------|--------------|
| 0 | Dev bootstrap setup - testing infrastructure | `DevWikiResolver.ts`, `DevBootstrapApp` integration with resolver props, sample test markdown, manual testing ready |
| 1 | CSS foundation - styling infrastructure | `src/styling/editor-variables.css`, CSS module pattern, class naming convention. See [`./supporting/css-style-rec.md`](supporting/css-style-rec.md) |
| 2 | Basic wiki link node (no async) - proof of concept | Remark plugin, ProseMirror node, basic rendering with CSS classes, unit tests |
| 3 | NodeView with async metadata resolution + click handler | React NodeView, async title/id loading, click callback, WikiLinkContext, loading/error CSS states, integration tests |
| 4 | Standard Transclusion with nested Milkdown + path-based loop detection | StandardTransclusion node, nested Milkdown (read-only), Note ID path tracking, block context (V1), visual tests |
| 5 | Alias configuration | Config prop, alias parsing, tests |

---

## Development Testing (DevWikiResolver)

To enable interactive testing during development, we create a `DevWikiResolver` in `src/internal/dev/` that simulates wiki link resolution with predefined notes.

**Location**: `src/internal/dev/DevWikiResolver.ts`

**Purpose**: Mock implementation of `WikiLinkResolver` with predefined notes for testing all wiki link scenarios (basic links, transclusion, loop detection, etc.).

**Detailed implementation**: See [`./supporting/dev-wiki-resolver.md`](supporting/dev-wiki-resolver.md)

---

## Approval Checklist

Before implementation:
- [x] Confirm `WikiLinkResolver` interface meets consumer needs (updated to `getMetadataForWikiLink` with id)
- [x] Confirm transclusion visual indicator (full border + title header for block)
- [x] Confirm V1 inline context transclusion behavior (breaks to block: text before / block / text after)
- [x] Confirm `WikiLinkLoading` component for async resolution (shows target text immediately)
- [x] Confirm path-based loop detection approach (Note IDs via React Context, ordered array)
- [x] Confirm nested Milkdown for transclusion content (read-only via `editable: false`, full wiki-link support)
- [x] Confirm heading anchors out of V1 scope
- [x] Confirm autocomplete deferred to V2
- [x] Confirm true inline transclusion rendering deferred to V2
- [x] Confirm tag syntax is separate feature
- [x] Confirm `onWikiLinkClick(wikiLinkTarget: WikiLinkTarget)` without exists flag (dumb UI principle)
- [x] Confirm alias divider as constant in ThorgMarkdownEditorConstants.ts
- [x] Confirm `currentNoteId` prop required for loop detection initialization

## Additional implementation notes
### During Implementation

1. **Phase 1 (CSS foundation)**: Establishes styling infrastructure per [`./supporting/css-style-rec.md`](supporting/css-style-rec.md):
    - CSS variables in `src/styling/editor-variables.css`
    - CSS module pattern with classes like `.wikiLink`, `.wikiLink.loading`, `.wikiLink.broken`
    - Standard transclusion classes: `.standardTransclusion`, `.standardTransclusionHeader`, etc.

2. **Phase 3 (Async resolution): WikiLinkLoading component:**
    - Create `WikiLinkLoading` component that renders target text immediately while `getMetadataForWikiLink` resolves
    - Apply `.wikiLink.loading` CSS class for visual indication (subtle opacity)
    - Title typically resolves within ~30ms, so minimal visual impact
    - **V2 enhancement**: Can add shimmer effect or loading icon

3. **Phase 4 (Standard Transclusion) implementation notes:**
    - Nested Milkdown instances should share the same WikiLinkContext but with updated `ancestorPath`
    - **Read-only enforcement**: Configure nested Milkdown with ProseMirror's `editable: false` prop on EditorView
    - **Inline context transclusion (V1)**: When `![[note]]` appears within text (not on its own line), break paragraph into: text before → block transclusion → text after