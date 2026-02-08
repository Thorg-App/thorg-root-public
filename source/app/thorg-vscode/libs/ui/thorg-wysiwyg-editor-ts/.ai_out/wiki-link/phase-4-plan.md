# Phase 4: Standard Transclusion - Implementation Plan

**Status**: Planning (Revised)
**Date**: 2026-01-22
**Revision**: 1 - Addressed review feedback
**Reference**: [4_standard-transclusion.md](../../plan/wiki-link/tasks/todo/4_standard-transclusion.md)

---

## 1. Problem Understanding

### Goal
Implement `![[note]]` standard transclusion that embeds note content as a bordered block with:
- Nested Milkdown rendering (read-only)
- Path-based loop detection using Note IDs
- Clickable title header for navigation
- Support for wiki links and nested transclusions within transcluded content

### Key Constraints
1. **V1: Block-only rendering** - Inline context `text ![[note]] more` breaks into three parts (text / block / text)
2. **Read-only content** - Use ProseMirror's `editable: false`
3. **Loop detection** - Check `ancestorPath` before fetching content
4. **Nested Milkdown** - Share same plugin set for wiki links in transcluded content

### Assumptions
1. `WikiLinkContext` with `ancestorPath` is already implemented (Phase 3)
2. `WikiLinkResolver.getContent()` is already defined in types
3. CSS variables for transclusion are already defined in `editor-variables.css`
4. `DevWikiResolver` has test notes for transclusion scenarios

---

## 2. High-Level Architecture

### Component Diagram

```
ThorgMarkdownEditor
  |
  +-- WikiLinkContextProvider (ancestorPath: [currentNoteId])
        |
        +-- MilkdownEditorCore
              |
              +-- wikiLinkPlugin
              +-- standardTransclusionPlugin (NEW)
              +-- createStandardTransclusionView (NEW, conditional)
                    |
                    +-- StandardTransclusionView (React NodeView)
                          |
                          +-- NestedWikiLinkContextProvider (ancestorPath: [...parent, noteId])
                                |
                                +-- NestedMilkdownEditor (read-only)
```

### Data Flow

```
1. Markdown Input: "![[welcome]]"
                    |
                    v
2. remarkStandardTransclusion (remark plugin)
   Parses ![[target]] -> MDAST: { type: 'standardTransclusion', target, alias }
                    |
                    v
3. standardTransclusionNode (ProseMirror schema)
   MDAST -> PM Node: { type: 'standardTransclusion', attrs: {target, alias} }
                    |
                    v
4. StandardTransclusionView (React NodeView)
   a. Fetch metadata: resolver.getMetadataForWikiLink(target) -> get noteId, title
   b. Check loop: noteId in ancestorPath?
      - Yes -> Render "Transclusion loop detected: A -> B -> A", STOP
      - No  -> Continue to step c
   c. Fetch content: resolver.getContent(target)
   d. Render nested Milkdown with content
      - WikiLinkContext extended with noteId in ancestorPath (via inheritedAncestorPath)
      - Same plugins (wiki links work inside)
      - editable: false
      - Wrapped in ErrorBoundary
```

---

## 3. Implementation Phases

### Phase 4.1: Remark Plugin and ProseMirror Node

**Goal**: Parse `![[target]]` syntax and create ProseMirror node schema.

**Files to Create**:
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.ts`
- `src/plugins/standard-transclusion/index.ts`

**Key Implementation Details**:

#### remarkStandardTransclusion.ts

```typescript
/**
 * MDAST node type for standard transclusion.
 */
export interface StandardTransclusionMdastNode {
  type: 'standardTransclusion';
  target: string;
  alias: string;
}

/**
 * Regex pattern for standard transclusion: ![[target]] or ![[target|alias]]
 */
export const STANDARD_TRANSCLUSION_PATTERN = /!\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g;
```

**Key Decisions**:
1. Use same alias syntax as wiki links (`|`)
2. Parse within text nodes, replace with MDAST nodes
3. Block-level nodes break paragraphs (V1 behavior)

**Verification**:
- Unit test: Parse `![[note]]` in isolation
- Unit test: Parse `![[note|alias]]` with alias
- Unit test: Multiple transclusions in text
- Unit test: Mixed wiki links and transclusions

---

### Phase 4.2: Loop Detection Utility

**Goal**: Create pure function for loop detection that can be unit tested independently.

**File to Create**:
- `src/plugins/standard-transclusion/loopDetection.ts`

**Interface**:

```typescript
/**
 * Loop detection result.
 */
export interface LoopDetectionResult {
  readonly isLoop: boolean;
  /** Human-readable path string if loop detected, e.g., "A -> B -> A" */
  readonly loopPath?: string;
}

/**
 * Check if adding noteId to ancestorPath would create a loop.
 *
 * @param ancestorPath - Current ancestor note IDs (from context)
 * @param noteId - Note ID to check
 * @param getNoteTitle - Function to get display title for note ID (for human-readable path)
 */
export function detectLoop(
  ancestorPath: readonly string[],
  noteId: string,
  getNoteTitle?: (id: string) => string
): LoopDetectionResult;
```

**Algorithm**:
1. Check if `noteId` exists in `ancestorPath`
2. If found, build path string from start to current for display
3. Return result object

**Verification**:
- Unit test: No loop (noteId not in path)
- Unit test: Self-reference loop (noteId equals first element)
- Unit test: Mutual loop A -> B -> A
- Unit test: Deep loop A -> B -> C -> A
- Unit test: Path string formatting

---

### Phase 4.3: StandardTransclusionView Component

**Goal**: Create React NodeView with async content loading and nested Milkdown.

**Files to Create**:
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx`
- `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx`
- `src/plugins/standard-transclusion/standardTransclusionView.ts` (factory)

**Component Structure**:

```
StandardTransclusionView
  |
  +-- Header (clickable title, always shown)
  |
  +-- Content Area
        |
        +-- Loading state: "Loading..."
        +-- Loop detected: "Transclusion loop detected: A -> B -> A"
        +-- Error state: "Failed to load note"
        +-- Content: NestedMilkdownEditor
```

**State Machine**:
```
Initial: 'loading'

Sequence:
1. Fetch metadata (getMetadataForWikiLink) -> get noteId
2. Check if noteId in ancestorPath
   - If loop detected: transition to 'loopDetected', STOP (no content fetch)
   - If no loop: proceed to content fetch
3. Fetch content (getContent)
   - Success (content): transition to 'resolved'
   - Null: transition to 'notFound'
   - Error: transition to 'error'
```

**Critical**: Loop check happens AFTER metadata fetch (need noteId) but BEFORE content fetch (avoid wasted network call).

**Key Implementation Notes**:

1. **Sequential fetch for early abort**: Fetch metadata first, check loop, then fetch content only if no loop
2. **Metadata for header**: Title displayed in header comes from metadata (or alias if provided)
3. **Content area visibility**: Always show header; content area shows state-specific content
4. **ErrorBoundary wrap**: NestedMilkdownEditor MUST be wrapped in ErrorBoundary (see Error Handling Strategy)

#### NestedMilkdownEditor.tsx

Minimal read-only Milkdown editor for transcluded content:

```typescript
interface NestedMilkdownEditorProps {
  /** Raw markdown content to render */
  content: string;
  /** Note ID for extending ancestorPath */
  noteId: string;
}
```

**Key Implementation Notes**:

1. **Extend ancestorPath**: Create new WikiLinkContextProvider with `[...parentPath, noteId]`
2. **Read-only enforcement**: Configure Milkdown with `editable: false` via EditorView config
3. **Same plugins**: Load `wikiLinkPlugin` and `standardTransclusionPlugin` for recursive support
4. **No onUserEdit**: Read-only editor doesn't emit edits

**Critical Pattern - Extending Context**:

```typescript
// Inside NestedMilkdownEditor
const parentContext = useWikiLinkContext();

return (
  <WikiLinkContextProvider
    resolver={parentContext.resolver}
    currentNoteId={noteId}
    inheritedAncestorPath={parentContext.ancestorPath}  // REQUIRED for loop detection
    onWikiLinkClick={parentContext.onWikiLinkClick}
  >
    {/* Nested Milkdown here */}
  </WikiLinkContextProvider>
);
```

**Key**: The `inheritedAncestorPath` prop is REQUIRED for nested transclusions. Without it, the nested context would only see `[noteId]` instead of `[...parentPath, noteId]`, breaking loop detection.

**Note**: The current `WikiLinkContextProvider` creates `ancestorPath` from `currentNoteId` alone. For nested transclusion, we need to **inherit and extend** the parent's `ancestorPath`. This requires a minor modification to `WikiLinkContext.tsx` (Phase 4.4).

---

### Phase 4.4: WikiLinkContext Enhancement

**Goal**: Allow WikiLinkContextProvider to inherit parent context's ancestorPath.

**File to Modify**:
- `src/context/WikiLinkContext.tsx`

**Change**:

```typescript
export interface WikiLinkContextProviderProps {
  /** ... existing props ... */

  /**
   * Inherited ancestor path from parent context.
   * If provided, currentNoteId is appended to this path.
   * If not provided, ancestorPath is initialized as [currentNoteId].
   */
  readonly inheritedAncestorPath?: readonly string[];
}

// In provider implementation:
const ancestorPath = useMemo(() => {
  if (inheritedAncestorPath && currentNoteId) {
    return [...inheritedAncestorPath, currentNoteId];
  }
  return currentNoteId ? [currentNoteId] : [];
}, [inheritedAncestorPath, currentNoteId]);
```

**Alternative Approach**: Create a separate `NestedWikiLinkContextProvider` that explicitly extends the path. This keeps the main provider simpler.

**Recommendation**: Use the `inheritedAncestorPath` prop approach - it's cleaner and avoids a separate component.

**Verification**:
- Unit test: Top-level provider creates `[currentNoteId]`
- Unit test: Nested provider with inherited path creates `[...inherited, currentNoteId]`
- Unit test: Deeply nested path accumulation

---

### Phase 4.5: CSS Styling

**Goal**: Add CSS for transclusion container, header, and states.

**File to Create**:
- `src/plugins/standard-transclusion/standardTransclusion.css`

**CSS Classes**:

| Class | Description |
|-------|-------------|
| `.standardTransclusion` | Container element |
| `.standardTransclusion.loading` | Loading state |
| `.standardTransclusion.loopDetected` | Loop detected state (error border) |
| `.standardTransclusion.notFound` | Note not found state |
| `.standardTransclusion.error` | Error state |
| `.standardTransclusion.resolved` | Content loaded |
| `.standardTransclusionHeader` | Header bar |
| `.standardTransclusionHeaderLink` | Clickable title in header |
| `.standardTransclusionContent` | Content area |
| `.standardTransclusionLoopMessage` | Loop detection message text |

**Loop Detection CSS**:
```css
.standardTransclusion.loopDetected {
  border-color: var(--thorg-editor-error-color);
}

.standardTransclusionLoopMessage {
  color: var(--thorg-editor-error-color);
  font-style: italic;
  text-align: center;
  padding: var(--thorg-editor-spacing-md);
}
```

**Visual Design** (from high-level plan):
```
+----------------------------------------------------------+
|                                      [Note Title ->]      |  <- Header
+----------------------------------------------------------+
|                                                           |
|  Transcluded content (rendered markdown)                  |  <- Content
|                                                           |
+----------------------------------------------------------+
```

**Verification**:
- Visual test: Default transclusion appearance
- Visual test: Loop detected message styling
- Visual test: Hover states on header link

---

### Phase 4.6: Integration and Plugin Export

**Goal**: Wire up all components and export plugin.

**File to Modify**:
- `src/plugins/standard-transclusion/index.ts`
- `src/components/ThorgMarkdownEditor.tsx`

**Plugin Export Pattern** (following wiki-link):

```typescript
// src/plugins/standard-transclusion/index.ts

// Import CSS
import './standardTransclusion.css';

// Individual exports for testing
export { remarkStandardTransclusion } from './remarkStandardTransclusion';
export { standardTransclusionNode } from './standardTransclusionNode';
export { createStandardTransclusionView } from './standardTransclusionView';
export { StandardTransclusionView } from './StandardTransclusionView';
export { detectLoop } from './loopDetection';

// Combined plugin
export const standardTransclusionPlugin = [
  remarkStandardTransclusion,
  standardTransclusionNode,
].flat();
```

**ThorgMarkdownEditor Changes**:

```typescript
// Add import
import { standardTransclusionPlugin, createStandardTransclusionView } from '../plugins/standard-transclusion';

// In useEditor:
.use(standardTransclusionPlugin)
.use(resolver ? createStandardTransclusionView(nodeViewFactory) : [])
```

**Verification**:
- Integration test: `![[note]]` renders as block
- Integration test: Nested transclusion `![[a]]` containing `![[b]]`
- Integration test: Loop detection stops infinite recursion

---

### Phase 4.7: Input Rule (Optional)

**Goal**: Allow live typing of `![[target]]` to create transclusion nodes.

**File to Create**:
- `src/plugins/standard-transclusion/standardTransclusionInputRule.ts`

**Note**: This is lower priority than parsing from markdown. Can be deferred to V2 if time-constrained.

---

## 4. Technical Considerations

### Nested Milkdown - Read-Only Enforcement

ProseMirror's `editable` is set via EditorView config, not a prop. For Milkdown:

```typescript
Editor.make()
  .config((ctx) => {
    // After editor creation, access EditorView to set editable
    ctx.get(editorViewCtx).setProps({ editable: () => false });
  })
```

**Alternative**: Use `.config()` to set `editable` via `editorViewOptionsCtx`:

```typescript
import { editorViewOptionsCtx } from '@milkdown/core';

Editor.make()
  .config((ctx) => {
    ctx.update(editorViewOptionsCtx, (prev) => ({
      ...prev,
      editable: () => false,
    }));
  })
```

This approach is cleaner and sets the option before EditorView is created.

### Content Fetch Strategy

**Sequential fetch (chosen approach)**:

1. Fetch metadata (`getMetadataForWikiLink`) -> get noteId and title
2. Check if noteId in ancestorPath (loop detection)
   - If loop: STOP, show loop message (skip content fetch)
3. Fetch content (`getContent`)
4. Render nested Milkdown with content

**Rationale for sequential over parallel**:
- Allows early abort on loop detection (no wasted content fetch)
- Simpler error handling
- Performance difference is negligible (~10-30ms for metadata)
- Content fetch only happens if no loop detected

### Performance Considerations

1. **Deep nesting**: Milkdown creates EditorView per transclusion. Deeply nested content creates many views.
2. **Mitigation**: Loop detection naturally limits depth
3. **Future**: Could add max-depth limit as fallback (e.g., 10 levels)

### Error Handling Strategy

| Error Type | Handling | User Display |
|------------|----------|--------------|
| Loop detected | Don't fetch content, show message | "Transclusion loop detected: A -> B -> A" |
| Note not found | Show error state | "Note not found: [target]" |
| Network error | Show error state | "Failed to load: [target]" |
| Render error | Catch in ErrorBoundary | "Error rendering content" |

**Error Boundary (REQUIRED)**: Wrap `NestedMilkdownEditor` in React `ErrorBoundary`. Nested Milkdown rendering can fail in various ways (malformed content, plugin errors), and an unhandled error would crash the entire parent editor. The ErrorBoundary provides graceful degradation by showing an error message for just the affected transclusion.

---

## 5. Testing Strategy

### Unit Tests

**File: `loopDetection.test.ts`**

| Test Case | Input | Expected |
|-----------|-------|----------|
| No loop | path: ['a'], noteId: 'b' | `{ isLoop: false }` |
| Self-reference | path: ['a'], noteId: 'a' | `{ isLoop: true, loopPath: 'A -> A' }` |
| Mutual loop | path: ['a', 'b'], noteId: 'a' | `{ isLoop: true, loopPath: 'A -> B -> A' }` |
| Deep chain (no loop) | path: ['a', 'b', 'c'], noteId: 'd' | `{ isLoop: false }` |
| Deep loop | path: ['a', 'b', 'c'], noteId: 'b' | `{ isLoop: true, loopPath: 'A -> B -> C -> B' }` |

**File: `remarkStandardTransclusion.test.ts`**

| Test Case | Input | Expected MDAST |
|-----------|-------|----------------|
| Simple transclusion | `![[note]]` | `{ type: 'standardTransclusion', target: 'note', alias: '' }` |
| With alias | `![[note\|Title]]` | `{ type: 'standardTransclusion', target: 'note', alias: 'Title' }` |
| Multiple in text | `A ![[x]] B ![[y]] C` | Three text nodes + two transclusion nodes |
| Not transclusion (wiki link) | `[[note]]` | Unchanged (handled by wiki-link plugin) |
| ~~Escaped~~ | ~~`\![[note]]`~~ | ~~Text node (escaped, not transclusion)~~ (V2 - deferred) |

**File: `standardTransclusionNode.test.ts`**

| Test Case | Description |
|-----------|-------------|
| parseMarkdown | MDAST -> PM node conversion |
| toMarkdown | PM node -> `![[target]]` serialization |
| Attributes | target and alias stored correctly |

**File: `StandardTransclusionView.test.ts`**

| Test Case | Description |
|-----------|-------------|
| Loading state | Initial render shows loading |
| Loop detected | When noteId in ancestorPath, show loop message |
| Resolved state | Content rendered in nested editor |
| Not found state | When getContent returns null |
| Error state | When getContent rejects |
| Click handler | Header link triggers onWikiLinkClick |

### Integration Tests

**File: `standardTransclusion.integtest.ts`**

| Test Case | Description |
|-----------|-------------|
| Basic transclusion | `![[welcome]]` renders welcome note content |
| Wiki links in transcluded content | Links inside transcluded content are clickable |
| Nested transclusion | `![[deep-nest]]` which contains `![[features]]` renders both |
| Self-reference loop | `![[self-reference]]` shows loop message |
| Mutual loop | `![[loop-test-a]]` shows loop at B->A point |
| Read-only | Content inside transclusion is not editable |

### Visual Tests (Playwright)

| Test Case | Description |
|-----------|-------------|
| Default appearance | Border, header position, content area |
| Loop message styling | Red border, centered italic text |
| Header hover | Underline on hover |
| Nested transclusion visual | Nested blocks have correct indentation/borders |

---

## 6. File Structure Summary

```
src/
  context/
    WikiLinkContext.tsx             # MODIFY: Add inheritedAncestorPath prop

  plugins/
    standard-transclusion/          # NEW directory
      index.ts                      # Plugin exports
      remarkStandardTransclusion.ts # Remark plugin
      remarkStandardTransclusion.test.ts
      standardTransclusionNode.ts   # PM node schema
      standardTransclusionNode.test.ts
      StandardTransclusionView.tsx  # React NodeView
      StandardTransclusionView.test.tsx
      NestedMilkdownEditor.tsx      # Read-only nested editor
      standardTransclusionView.ts   # $view factory
      loopDetection.ts              # Pure function
      loopDetection.test.ts
      standardTransclusion.css      # Styling

  components/
    ThorgMarkdownEditor.tsx         # MODIFY: Add transclusion plugin
```

---

## 7. Open Questions / Decisions Needed

### Q1: Escape Sequence for Transclusion

Should `\![[note]]` be treated as escaped (literal text) or as a transclusion?

**Recommendation**: Treat as escaped (literal text). Consistent with markdown escape conventions.

**V1 Scope**: Defer escaped transclusion handling to V2. Same pattern as wiki-link escaping (PARETO principle - escape sequences are edge cases). V1 will simply render `\![[note]]` as transclusion (escape not recognized).

### Q2: Max Nesting Depth

Should we add a hard limit on transclusion nesting depth beyond loop detection?

**Recommendation**: Not in V1. Loop detection handles actual loops. Deep nesting without loops is legitimate use case (A -> B -> C -> D is valid).

**Future**: If performance issues arise, add configurable max-depth (e.g., 10) with message "Max nesting depth reached".

### Q3: Header Position

High-level plan shows header at top-right. Should it be top-left or top-right?

**Recommendation**: Top-right (as designed). Uses `justify-content: flex-end` in header.

### Q4: Alias Display in Header

When transclusion has alias `![[note|My Title]]`, should header show:
- (a) The alias "My Title"
- (b) The resolved note title
- (c) The alias, falling back to title if no alias

**Recommendation**: Option (c) - alias > resolved title > target. Consistent with wiki-link behavior.

---

## 8. Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Nested Milkdown performance | Medium | Medium | Loop detection limits depth; monitor perf |
| CSS conflicts with parent editor | Low | Medium | Scope CSS to `.standardTransclusionContent` |
| Context prop drilling issues | Low | Low | Well-tested context inheritance |
| Read-only enforcement fails | Low | High | Test thoroughly; EditorView config is reliable |

---

## 9. Implementation Order

1. **loopDetection.ts** + tests (pure function, easy to test)
2. **remarkStandardTransclusion.ts** + tests (parsing layer)
3. **standardTransclusionNode.ts** + tests (schema layer)
4. **WikiLinkContext enhancement** (inheritedAncestorPath)
5. **NestedMilkdownEditor.tsx** (isolated component)
6. **StandardTransclusionView.tsx** + tests (assembles everything)
7. **standardTransclusionView.ts** (factory)
8. **standardTransclusion.css** (styling)
9. **index.ts** exports
10. **ThorgMarkdownEditor.tsx** integration
11. **Integration tests** with DevWikiResolver
12. **Visual tests** with Playwright

---

## 10. Acceptance Criteria Checklist

From task definition:

- [ ] `![[note]]` on own line renders as bordered block with title header
- [ ] Transcluded content displays correctly (wiki links within content work)
- [ ] Nested transclusion renders (`![[a]]` containing `![[b]]` works)
- [ ] Self-reference loop detected and shows message
- [ ] Mutual loop detected: A->B->A shows message at B->A point
- [ ] Title header clickable, triggers `onWikiLinkClick`
- [ ] Transcluded content is read-only
- [ ] CSS classes applied: `.standardTransclusion`, `.standardTransclusionHeader`, etc.
- [ ] Inline context `text ![[note]] more` breaks into three parts (V1)
- [ ] Unit tests: loop detection algorithm with various path scenarios
- [ ] Integration tests: nested transclusion renders correctly
- [ ] Visual tests: transclusion styling matches design spec
