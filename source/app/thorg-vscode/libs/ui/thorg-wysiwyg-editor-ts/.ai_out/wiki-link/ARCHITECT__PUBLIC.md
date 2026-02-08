# Wiki Link Architecture Design

## Overview

This document defines the high-level architecture for implementing wiki links (`[[note-name]]`) and transclusion (`![[note-name]]`) in the Milkdown-based markdown editor. The design follows the library's core principle of being purely UI-focused - all data resolution and navigation handling is delegated to consumers via well-defined interfaces.

The architecture introduces a plugin-based extension system that integrates with Milkdown's existing architecture. Key components include: (1) custom ProseMirror nodes for wiki links and transclusion, (2) remark plugins for markdown parsing/serialization, (3) React NodeViews for interactive rendering with async data, and (4) an autocomplete system triggered by `[[`.

This design prioritizes the 80/20 principle - delivering core wiki-link functionality with a simple, maintainable architecture. Advanced features (editable transclusion, heading anchors) are deferred to future iterations.

## Component Architecture

### High-Level Component Diagram

```
ThorgMarkdownEditor (existing)
│
├── Props (extended)
│   ├── inMarkdown, onUserEdit (existing)
│   ├── wikiLinkResolver?: WikiLinkResolver     [NEW]
│   ├── wikiLinkConfig?: WikiLinkConfig         [NEW]
│   └── onWikiLinkClick?: (target: string) => void  [NEW]
│
├── MilkdownEditorCore (existing, extended)
│   │
│   └── Milkdown Plugins (use chain)
│       ├── commonmark, gfm, listener (existing)
│       │
│       └── wikiLinkPlugin [NEW]
│           ├── remarkWikiLink        (markdown <-> MDAST)
│           ├── remarkTransclusion    (markdown <-> MDAST)
│           ├── wikiLinkNode          (MDAST <-> ProseMirror)
│           ├── transclusionNode      (MDAST <-> ProseMirror)
│           └── wikiLinkAutocomplete  (dropdown on [[)
│
└── React NodeViews [NEW]
    ├── WikiLinkView     (renders wiki link with async title)
    └── TransclusionView (renders embedded content)
```

### New Files/Modules

```
src/
├── components/
│   ├── ThorgMarkdownEditor.tsx      (modified - add new props)
│   └── index.ts                     (modified - export new types)
│
└── plugins/                         [NEW directory]
    └── wiki-link/
        ├── index.ts                 (barrel export)
        ├── types.ts                 (interfaces)
        ├── wiki-link-plugin.ts      (main plugin composition)
        ├── remark-wiki-link.ts      ($remark for [[...]])
        ├── remark-transclusion.ts   ($remark for ![[...]])
        ├── wiki-link-node.ts        ($node schema)
        ├── transclusion-node.ts     ($node schema)
        ├── wiki-link-view.tsx       (React NodeView)
        ├── transclusion-view.tsx    (React NodeView)
        └── wiki-link-autocomplete.ts (autocomplete plugin)
```

### Component Responsibilities

| Component | Responsibility | Dependencies |
|-----------|---------------|--------------|
| `wiki-link-plugin.ts` | Composes all wiki-link sub-plugins into single `.use()` call | All wiki-link modules |
| `types.ts` | Defines `WikiLinkResolver`, `WikiLinkConfig`, `NoteSearchResult` | None |
| `remark-wiki-link.ts` | Parses `[[target]]` and `[[target\|alias]]` from markdown into MDAST | `unist-util-visit` |
| `remark-transclusion.ts` | Parses `![[target]]` from markdown into MDAST | `unist-util-visit` |
| `wiki-link-node.ts` | ProseMirror node schema for inline wiki links | `@milkdown/utils` |
| `transclusion-node.ts` | ProseMirror node schema for block-level transclusion | `@milkdown/utils` |
| `wiki-link-view.tsx` | React component rendering wiki link with async title resolution | `@prosemirror-adapter/react`, WikiLinkResolver |
| `transclusion-view.tsx` | React component rendering embedded content | WikiLinkResolver |
| `wiki-link-autocomplete.ts` | Handles `[[` trigger, shows dropdown, inserts selected note | WikiLinkResolver |

## Data Flow

### Markdown to Editor (Parse)

```
Markdown Input
    │
    ▼
┌─────────────────────────────────────────────────────────┐
│ Remark Pipeline                                         │
│  "Check out [[my-note|My Note]] for details"            │
│                      │                                  │
│                      ▼                                  │
│  remarkWikiLink transforms to MDAST:                    │
│  [                                                      │
│    { type: 'text', value: 'Check out ' },               │
│    { type: 'wikiLink', target: 'my-note', alias: 'My Note' },│
│    { type: 'text', value: ' for details' }              │
│  ]                                                      │
└─────────────────────────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────┐
│ ProseMirror Transform (via wikiLinkNode.parseMarkdown)  │
│                                                         │
│  Creates PM Node: wikiLink { target: 'my-note',         │
│                              alias: 'My Note' }         │
└─────────────────────────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────┐
│ React NodeView (WikiLinkView)                           │
│                                                         │
│  1. Renders immediately with alias or target            │
│  2. Calls resolver.getTitle(target) async               │
│  3. Updates display when title resolves                 │
│  4. Shows broken-link styling if null returned          │
└─────────────────────────────────────────────────────────┘
```

### Editor to Markdown (Serialize)

```
ProseMirror Document
    │
    ▼
┌─────────────────────────────────────────────────────────┐
│ wikiLinkNode.toMarkdown                                 │
│                                                         │
│  Node { type: 'wikiLink', attrs: { target, alias } }    │
│                      │                                  │
│                      ▼                                  │
│  Based on WikiLinkConfig.aliasPosition:                 │
│  - 'after':  [[target|alias]]                           │
│  - 'before': [[alias|target]]                           │
│  - no alias: [[target]]                                 │
└─────────────────────────────────────────────────────────┘
                       │
                       ▼
                Markdown String
```

### Async Data Flow (Title Resolution)

```
┌──────────────────┐     ┌────────────────────┐     ┌──────────────────┐
│   WikiLinkView   │────▶│  WikiLinkResolver  │────▶│     Consumer     │
│   (React)        │     │  (interface)       │     │   (implements)   │
└──────────────────┘     └────────────────────┘     └──────────────────┘
        │                         │                         │
        │  1. Render with         │                         │
        │     loading state       │                         │
        │                         │                         │
        │  2. Call getTitle()  ──────────────────────────▶  │
        │                         │                         │
        │                         │    3. Fetch from server │
        │                         │       (cache if desired)│
        │                         │                         │
        │  4. Receive title    ◀──────────────────────────  │
        │     or null (broken)    │                         │
        │                         │                         │
        │  5. Update display      │                         │
        │     - Show title        │                         │
        │     - Or broken style   │                         │
        │                         │                         │
```

### Autocomplete Flow

```
User types "[[no"
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│ Autocomplete Plugin                                     │
│                                                         │
│  1. Detects "[[" trigger pattern                        │
│  2. Extracts query: "no"                                │
│  3. Calls resolver.searchNotes("no")                    │
│  4. Receives results: [{ path: 'notes', title: '...' }] │
│  5. Shows dropdown positioned at cursor                 │
│  6. User selects with Enter/click                       │
│  7. Replaces "[[no" with wikiLink node                  │
│  8. Closes dropdown                                     │
└─────────────────────────────────────────────────────────┘
```

## Configuration Architecture

### Extended Props for ThorgMarkdownEditor

```typescript
// src/components/ThorgMarkdownEditor.tsx

export interface ThorgEditorProps {
  /** Markdown coming in from external source */
  inMarkdown: string;

  /** Called when user edits content (not called for programmatic updates) */
  onUserEdit: (edit: UserEdit) => void;

  // ----- NEW: Wiki Link Support -----

  /**
   * Async interface for resolving wiki link data.
   * When undefined, wiki links render as plain text (no special features).
   */
  wikiLinkResolver?: WikiLinkResolver;

  /**
   * Configuration for wiki link parsing/serialization.
   * Defaults to { aliasPosition: 'after', aliasDivider: '|' }
   */
  wikiLinkConfig?: WikiLinkConfig;

  /**
   * Called when user clicks a wiki link.
   * Consumer handles navigation (e.g., opening note in VSCode).
   * If undefined, clicks have no effect.
   */
  onWikiLinkClick?: (target: string, exists: boolean) => void;
}
```

### WikiLinkResolver Interface

```typescript
// src/plugins/wiki-link/types.ts

/**
 * Async interface for wiki link data resolution.
 * Consumer implements this interface and handles caching.
 *
 * Design principle: Library is purely UI. All data fetching,
 * caching, and business logic lives in the consumer.
 */
export interface WikiLinkResolver {
  /**
   * Get display title for a note.
   *
   * @param target - Note identifier (e.g., "my-note" from [[my-note]])
   * @returns Title string if note exists, null if note doesn't exist
   *
   * Consumer responsibility:
   * - Handle caching for performance
   * - ~30ms latency is acceptable
   */
  getTitle(target: string): Promise<string | null>;

  /**
   * Search notes for autocomplete dropdown.
   *
   * @param query - User's search text (e.g., "no" when typing "[[no")
   * @returns Array of matching notes, ordered by relevance
   *
   * Consumer responsibility:
   * - Implement fuzzy or prefix matching
   * - Limit results (recommend max 10-20)
   *
   * Note: Plugin provides 200ms debounce baseline. Consumers do NOT need
   * to implement additional debouncing unless they have specific requirements.
   */
  searchNotes(query: string): Promise<NoteSearchResult[]>;

  /**
   * Get full markdown content for transclusion.
   *
   * @param target - Note identifier (e.g., "embed-this" from ![[embed-this]])
   * @returns Markdown content if note exists, null otherwise
   *
   * Consumer responsibility:
   * - Return raw markdown (library renders it)
   * - Handle caching
   */
  getContent(target: string): Promise<string | null>;
}

/**
 * Note metadata for autocomplete results.
 */
export interface NoteSearchResult {
  /** Note identifier used in wiki link (the [[target]] part) */
  path: string;

  /** Display title from note frontmatter */
  title: string;

  /** Optional preview snippet for richer dropdown */
  preview?: string;
}
```

### WikiLinkConfig Interface

```typescript
// src/plugins/wiki-link/types.ts

/**
 * Per-editor configuration for wiki link syntax.
 * Allows different editors to use different conventions.
 */
export interface WikiLinkConfig {
  /**
   * Position of alias relative to target in serialized markdown.
   *
   * - 'after': [[target|alias]] (Obsidian style, default)
   * - 'before': [[alias|target]] (alternative convention)
   */
  aliasPosition: 'after' | 'before';

  /**
   * Character separating target and alias.
   * Default: '|'
   * Alternative: ':' (some systems use this)
   */
  aliasDivider: string;
}

/**
 * Default configuration matching Obsidian convention.
 */
export const DEFAULT_WIKI_LINK_CONFIG: WikiLinkConfig = {
  aliasPosition: 'after',
  aliasDivider: '|',
};
```

## Plugin Structure

### Plugin Composition

The wiki-link feature is composed of multiple Milkdown slices combined into a single plugin array for clean `.use()` integration:

```typescript
// src/plugins/wiki-link/wiki-link-plugin.ts

import { remarkWikiLink } from './remark-wiki-link';
import { remarkTransclusion } from './remark-transclusion';
import { wikiLinkNode, wikiLinkInputRule } from './wiki-link-node';
import { transclusionNode } from './transclusion-node';
import { wikiLinkView } from './wiki-link-view';
import { transclusionView } from './transclusion-view';
import { wikiLinkAutocomplete } from './wiki-link-autocomplete';
import { wikiLinkConfigCtx, wikiLinkResolverCtx } from './context';

/**
 * Complete wiki-link plugin bundle.
 *
 * Usage:
 * Editor.make()
 *   .use(commonmark)
 *   .use(wikiLinkPlugin)  // <-- add this
 */
export const wikiLinkPlugin = [
  // Context (must come first)
  wikiLinkConfigCtx,
  wikiLinkResolverCtx,

  // Remark plugins (markdown parsing)
  remarkWikiLink,
  remarkTransclusion,

  // Node schemas (ProseMirror)
  wikiLinkNode,
  transclusionNode,

  // Input rules (typing conversion) - CONDITIONAL
  // Note: May be disabled when autocomplete is active
  wikiLinkInputRule,

  // Node views (React rendering)
  wikiLinkView,
  transclusionView,

  // Autocomplete
  wikiLinkAutocomplete,
].flat();
```

### Plugin Loading in Editor

```typescript
// In ThorgMarkdownEditor.tsx (modified)

function MilkdownEditorCore({
  inMarkdown,
  onUserEdit,
  wikiLinkResolver,
  wikiLinkConfig = DEFAULT_WIKI_LINK_CONFIG,
  onWikiLinkClick,
}: MilkdownEditorCoreProps) {

  useEditor((root) =>
    Editor.make()
      .config((ctx) => {
        ctx.set(rootCtx, root);
        ctx.set(defaultValueCtx, inMarkdown);

        // Configure wiki link context if resolver provided
        if (wikiLinkResolver) {
          ctx.set(wikiLinkResolverCtx.key, wikiLinkResolver);
          ctx.set(wikiLinkConfigCtx.key, wikiLinkConfig);
        }

        // ... existing listener setup
      })
      .config(nord)
      .use(commonmark)
      .use(gfm)
      .use(listener)
      // Conditionally include wiki-link plugin
      .use(wikiLinkResolver ? wikiLinkPlugin : [])
  );
```

## Trade-offs Analysis

| Decision | Option A | Option B | Chosen | Rationale |
|----------|----------|----------|--------|-----------|
| **Autocomplete library** | Milkdown SlashProvider | prosemirror-autocomplete | **Defer decision** | SlashProvider `[[` trigger behavior is undocumented. Spike both approaches before committing. |
| **Transclusion rendering** | Static read-only | Embedded editable editor | **Static (A)** | 80/20 - static covers most use cases. Editable adds significant complexity (nested state sync, recursion). |
| **Alias parsing** | Regex in remark plugin | Use existing remark-wiki-link npm | **Custom regex (A)** | Full control, no external dependency, simple pattern `[[target\|alias]]`. |
| **Config scope** | Global singleton | Per-editor via props | **Per-editor (B)** | Allows different editors in same app to use different conventions. Aligns with existing prop pattern. |
| **Broken link handling** | Show "create" button | Just different styling | **Styling + event (both)** | Styling indicates broken state; click event lets consumer decide action. |
| **Input rule vs autocomplete** | Use both | Autocomplete only | **TBD** | Research identified potential conflict. Spike needed to determine if input rule should be disabled during autocomplete. |

## Key Design Decisions

1. **Resolver interface is mandatory for wiki-link features**: If `wikiLinkResolver` prop is undefined, wiki-link plugin is not loaded. This keeps the editor functional as a basic markdown editor without requiring consumers to implement the interface.

2. **Consumer owns caching**: The `WikiLinkResolver` interface makes no assumptions about caching. Consumers implement caching strategy appropriate to their context (in-memory, IndexedDB, etc.). This follows the library-as-UI principle.

3. **Click handling emits event, doesn't navigate**: The library emits `onWikiLinkClick(target, exists)` and lets the consumer handle navigation. This keeps the library VSCode-agnostic and allows consumers to implement their own routing.

4. **Transclusion is block-level**: `![[note]]` creates a block element that breaks out of the current paragraph. This matches Obsidian behavior and simplifies parsing (no inline transclusion edge cases).

5. **Configuration via props, not context**: Wiki link config is passed as props to maintain the controlled component pattern established by `inMarkdown`/`onUserEdit`.

6. **NodeViews receive context via React context provider**: See [Context Passing Architecture](#context-passing-architecture) below for implementation details.

7. **Transclusion depth limit**: Maximum recursion depth is 3 levels (configurable). See [Transclusion Depth Management](#transclusion-depth-management) below.

8. **Error handling in NodeViews**: If resolver throws or rejects, NodeView catches the error, renders the target text with an error indicator class (`wiki-link--error`), and never crashes the editor. This maintains editor stability while providing visual feedback.

9. **Escape sequences not supported in V1**: Backslash-escaped brackets (`\[[not-a-link]]`) are not handled specially. The simple regex approach treats them as wiki links. Add proper escape handling in a future iteration if needed.

10. **Input rules deferred to spike**: The interaction between input rules (`[[foo]]` completion) and autocomplete (`[[` trigger) needs practical testing before architectural commitment.

## Context Passing Architecture

NodeViews in Milkdown are created via `$view`, which doesn't naturally receive React props. To provide `WikiLinkResolver`, `WikiLinkConfig`, and `onWikiLinkClick` to NodeView components, we use React Context wrapping at the `MilkdownProvider` level.

### WikiLinkContext Structure

```typescript
// src/plugins/wiki-link/wiki-link-context.tsx

import { createContext, useContext, ReactNode } from 'react';
import { WikiLinkResolver, WikiLinkConfig, DEFAULT_WIKI_LINK_CONFIG } from './types';

interface WikiLinkContextValue {
  resolver: WikiLinkResolver | null;
  config: WikiLinkConfig;
  onLinkClick?: (target: string, exists: boolean) => void;
}

const WikiLinkContext = createContext<WikiLinkContextValue>({
  resolver: null,
  config: DEFAULT_WIKI_LINK_CONFIG,
});

export function WikiLinkContextProvider({
  children,
  resolver,
  config = DEFAULT_WIKI_LINK_CONFIG,
  onLinkClick,
}: {
  children: ReactNode;
  resolver?: WikiLinkResolver;
  config?: WikiLinkConfig;
  onLinkClick?: (target: string, exists: boolean) => void;
}) {
  return (
    <WikiLinkContext.Provider value={{ resolver: resolver ?? null, config, onLinkClick }}>
      {children}
    </WikiLinkContext.Provider>
  );
}

export function useWikiLinkContext(): WikiLinkContextValue {
  return useContext(WikiLinkContext);
}
```

### Integration with ThorgMarkdownEditor

```typescript
// ThorgMarkdownEditor.tsx (wrapper structure)

function ThorgMarkdownEditor({ wikiLinkResolver, wikiLinkConfig, onWikiLinkClick, ...props }: ThorgEditorProps) {
  return (
    <WikiLinkContextProvider
      resolver={wikiLinkResolver}
      config={wikiLinkConfig}
      onLinkClick={onWikiLinkClick}
    >
      <MilkdownProvider>
        <MilkdownEditorCore {...props} />
      </MilkdownProvider>
    </WikiLinkContextProvider>
  );
}
```

### NodeView Access

```typescript
// wiki-link-view.tsx (React NodeView component)

function WikiLinkViewComponent({ node }: { node: Node }) {
  const { resolver, onLinkClick } = useWikiLinkContext();
  const [title, setTitle] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);

  useEffect(() => {
    if (!resolver) {
      setLoading(false);
      return;
    }

    resolver.getTitle(node.attrs.target)
      .then(setTitle)
      .catch(() => setError(true))
      .finally(() => setLoading(false));
  }, [resolver, node.attrs.target]);

  const handleClick = () => {
    onLinkClick?.(node.attrs.target, title !== null);
  };

  // Render based on loading/error/title state...
}
```

This approach is cleaner than Milkdown's internal `$ctx` slices for React components because:
- NodeViews are React components and naturally consume React Context
- No coupling between Milkdown's context system and React rendering
- Standard React patterns for testing and composition

## Transclusion Depth Management

To prevent infinite loops from nested transclusions (including eventual circular references), we track recursion depth and enforce a maximum limit.

### Depth Tracking Mechanism

Depth is tracked via a dedicated React Context counter that increments each time `TransclusionView` renders nested content:

```typescript
// src/plugins/wiki-link/transclusion-context.tsx

import { createContext, useContext, ReactNode } from 'react';

interface TransclusionDepthContextValue {
  currentDepth: number;
  maxDepth: number;
}

const TransclusionDepthContext = createContext<TransclusionDepthContextValue>({
  currentDepth: 0,
  maxDepth: 3,  // Default max depth
});

export function useTransclusionDepth(): TransclusionDepthContextValue {
  return useContext(TransclusionDepthContext);
}

export function TransclusionDepthProvider({
  children,
  maxDepth = 3,
}: {
  children: ReactNode;
  maxDepth?: number;
}) {
  const parent = useContext(TransclusionDepthContext);
  const value = {
    currentDepth: parent.currentDepth + 1,
    maxDepth,
  };

  return (
    <TransclusionDepthContext.Provider value={value}>
      {children}
    </TransclusionDepthContext.Provider>
  );
}
```

### TransclusionView Implementation

```typescript
// transclusion-view.tsx (key depth-related logic)

function TransclusionViewComponent({ node }: { node: Node }) {
  const { resolver } = useWikiLinkContext();
  const { currentDepth, maxDepth } = useTransclusionDepth();
  const [content, setContent] = useState<string | null>(null);

  // Check depth limit BEFORE fetching content
  if (currentDepth > maxDepth) {
    return (
      <div className="transclusion transclusion--limit-reached">
        [Transclusion limit reached: {node.attrs.target}]
      </div>
    );
  }

  // Fetch and render content wrapped in depth provider
  // (increments depth for any nested transclusions)
  return (
    <TransclusionDepthProvider maxDepth={maxDepth}>
      <div className="transclusion">
        {/* Rendered content here, may contain nested transclusions */}
      </div>
    </TransclusionDepthProvider>
  );
}
```

### Behavior Summary

| Depth | Behavior |
|-------|----------|
| 1-3 (default) | Normal transclusion rendering |
| > maxDepth | Render: `[Transclusion limit reached: target-name]` |

### Circular Reference Detection

**Deferred to V2.** The max depth limit provides sufficient protection for V1:
- Even with circular references (A includes B, B includes A), rendering stops at max depth
- Users see the limit message rather than infinite loops or crashes
- Full circular detection (tracking visited targets in a Set) adds complexity for an edge case

## Open Items for Detailed Planning

1. **Autocomplete implementation spike**: Test both `@milkdown/plugin-slash` with `[[` trigger AND `prosemirror-autocomplete`. Document findings before implementation.

2. **Input rule + autocomplete interaction**: Determine if input rule should:
   - Always fire (autocomplete is optional enhancement)
   - Be disabled when autocomplete dropdown is visible
   - Not exist (autocomplete handles all wiki-link creation)

3. **Keyboard navigation in autocomplete**: Specify exact keybindings (Arrow up/down, Enter, Escape, Tab). Should it support vim-style navigation?

4. **Heading anchor syntax**: `[[note#heading]]` is mentioned in requirements but not designed. Add to next iteration or scope out?

5. **Tag syntax (`#tag-name`)**: Listed in project overview as separate feature. Confirm it's out of scope for wiki-link feature.

6. **Layout shift on async title load**: Should NodeView reserve space or show skeleton? Or is ~30ms fast enough to skip?

## Approval Checklist

Before proceeding to implementation planning:

- [ ] Confirm `WikiLinkResolver` interface meets consumer needs
- [ ] Decide on autocomplete library after spike
- [ ] Confirm transclusion is block-only (no inline)
- [ ] Confirm heading anchors (`#heading`) are out of scope for V1
- [ ] Confirm tag syntax is separate feature
