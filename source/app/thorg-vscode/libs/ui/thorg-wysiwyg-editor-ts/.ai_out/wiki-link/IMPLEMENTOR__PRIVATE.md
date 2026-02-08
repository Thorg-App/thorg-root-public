# IMPLEMENTOR Private Context - Wiki Link Feature

## Current State

**Phase 0: COMPLETE**
**Phase 1: COMPLETE**
**Phase 2: COMPLETE**
**Phase 3: COMPLETE**
**Phase 4: COMPLETE**

All Phase 0, 1, 2, 3, and 4 deliverables implemented and verified.

## Implementation Notes

### Type Definitions Location

Types are in `src/types/` (not `src/dev/`) because they will be used by production code in later phases:
- `src/types/wiki-link.ts` - All wiki link interfaces
- `src/types/index.ts` - Barrel export

### DevWikiResolver Mock Notes

8 mock notes in `DEV_NOTES` keyed by target name:

| Key | ID | Purpose |
|-----|-----|---------|
| `welcome` | `note-001` | Basic link |
| `getting-started` | `note-002` | Multi-link |
| `features` | `note-003` | Transclusion |
| `tips-and-tricks` | `note-004` | Embedded content |
| `loop-test-a` | `note-005` | Loop detection (A->B) |
| `loop-test-b` | `note-006` | Loop detection (B->A) |
| `deep-nest` | `note-007` | Nested transclusion |
| `self-reference` | `note-008` | Self-loop detection |

### DevBootstrapApp Wiring

Phase 3 will need to wire these props to ThorgMarkdownEditor:
```typescript
wikiLinkResolver={devWikiResolver}
currentNoteId={currentNoteId}
onWikiLinkClick={handleWikiLinkClick}
```

Currently marked with TODO comment in JSX.

### Test Environment Issue

The jsdom test environment has a pre-existing ESM module issue with `html-encoding-sniffer`. Workaround for pure TypeScript tests:
- Add `@vitest-environment node` directive at top of test file
- This does not affect tests that don't need DOM access

## Files Changed in Phase 2

### Created:
- `src/constants/ThorgMarkdownEditorConstants.ts` - WIKI_LINK_ALIAS_DIVIDER, WIKI_LINK_PATTERN_CORE
- `src/constants/index.ts` - Barrel export
- `src/plugins/wiki-link/remarkWikiLink.ts` - Remark plugin for MDAST parsing
- `src/plugins/wiki-link/remarkWikiLink.test.ts` - 15 tests
- `src/plugins/wiki-link/wikiLinkNode.ts` - ProseMirror node schema
- `src/plugins/wiki-link/wikiLinkNode.test.ts` - 17 tests
- `src/plugins/wiki-link/wikiLinkInputRule.ts` - Input rule for live typing
- `src/plugins/wiki-link/wikiLinkInputRule.test.ts` - 13 tests
- `src/plugins/wiki-link/wikiLink.css` - Global CSS styles
- `src/plugins/wiki-link/index.ts` - Plugin barrel export

### Modified:
- `src/components/ThorgMarkdownEditor.tsx` - Added wikiLinkPlugin import and .use()

## Phase 2 Technical Details

### Shared Regex Pattern
`WIKI_LINK_PATTERN_CORE` in constants ensures consistent parsing between:
- `remarkWikiLink` (with global flag)
- `wikiLinkInputRule` (with $ anchor)

### Global CSS vs CSS Module
Phase 2 uses global `.wikiLink` class because:
- `toDOM` returns static DOM elements
- CSS modules require JavaScript to apply class names
- Phase 3 will switch to CSS modules with React NodeViews

### Click Handler
Currently logs to console:
```typescript
console.log(`Wiki link clicked: [[${attrs.target}]]`);
```
Phase 3 will wire to `onWikiLinkClick` prop.

### MDAST Node Structure
Custom properties on MDAST nodes:
```typescript
interface WikiLinkMdastNode {
  type: 'wikiLink';
  target: string;  // Note: direct property, not in data
  alias: string;   // Note: direct property, not in data
}
```
This structure was verified to survive the remark pipeline in tests.

## Phase 3 Implementation Notes

### Context Architecture

WikiLinkContext wraps MilkdownProvider and provides:
- `resolver: WikiLinkResolver | null`
- `onWikiLinkClick?: (target: WikiLinkTarget) => void`
- `ancestorPath: readonly string[]` (initialized with currentNoteId)

### Conditional View Loading

The `wikiLinkView` is conditionally loaded in MilkdownEditorCore:
```typescript
.use(resolver ? createWikiLinkView(nodeViewFactory) : [])
```

This requires access to `useNodeViewFactory()` which must be called inside MilkdownProvider.

### State Machine

WikiLinkView uses useState for state management:
- Initial state: `'loading'`
- Transitions via useEffect async resolution
- No synchronous setState in effect body (lint rule compliance)

### CSS Classes

Using compound classes `.wikiLink.loading` (not BEM `.wikiLink--loading`) to match existing patterns.

### Test Environment

Tests use `@vitest-environment node` directive to avoid jsdom ESM module issues.
This allows testing component logic without DOM rendering.

## Phase 4 Implementation Notes

### Plugin Load Order - CRITICAL

Transclusion plugin MUST be loaded BEFORE wiki-link plugin:
```typescript
.use(standardTransclusionPlugin)   // FIRST
.use(wikiLinkPlugin)                // SECOND
```

This is because:
- Transclusion pattern: `![[target]]` - includes the `!`
- Wiki-link pattern: `[[target]]` - no `!`
- If wiki-link loads first, `![[target]]` is parsed as `!` + `[[target]]` wiki-link

### Inline Node with CSS Block Display

The transclusion node is defined as inline (`group: 'inline', inline: true`) but displayed as block via CSS (`display: block`). This is because:
- Block-level nodes inside paragraphs cause "Cannot create node for paragraph" errors
- Inline allows `![[note]]` to appear anywhere in text
- CSS handles the visual block rendering

### Context Inheritance

`WikiLinkContextProvider` accepts `inheritedAncestorPath` to extend the ancestor path:
```typescript
<WikiLinkContextProvider
  resolver={parentContext.resolver ?? undefined}
  currentNoteId={noteId}
  inheritedAncestorPath={parentContext.ancestorPath}
  onWikiLinkClick={parentContext.onWikiLinkClick}
>
```

The context computes `ancestorPath` as:
```typescript
const ancestorPath = useMemo(() => {
  if (inheritedAncestorPath && currentNoteId) {
    return [...inheritedAncestorPath, currentNoteId];
  }
  return currentNoteId ? [currentNoteId] : [];
}, [inheritedAncestorPath, currentNoteId]);
```

### TypeScript Null Safety in Async Closures

When using `resolver` inside an async function after a null check, TypeScript complains because the variable could become null during the async operation. Fix by capturing in a local const:
```typescript
// BAD - TypeScript error
if (!resolver) return;
const meta = await resolver.getMetadataForWikiLink(...);  // Error: resolver possibly null

// GOOD - Captured in local const
const currentResolver = resolver;
if (!currentResolver) return;
const meta = await currentResolver.getMetadataForWikiLink(...);  // OK
```

### Files Created in Phase 4

- `src/plugins/standard-transclusion/loopDetection.ts` - Pure function, easy to test
- `src/plugins/standard-transclusion/loopDetection.test.ts` - 14 tests
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` - Remark plugin
- `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts` - 18 tests
- `src/plugins/standard-transclusion/standardTransclusionNode.ts` - ProseMirror schema
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts` - 21 tests
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx` - React NodeView
- `src/plugins/standard-transclusion/standardTransclusionView.ts` - $view factory
- `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` - Read-only nested editor
- `src/plugins/standard-transclusion/standardTransclusion.css` - Styling
- `src/plugins/standard-transclusion/index.ts` - Plugin exports

### Files Modified in Phase 4

- `src/components/ThorgMarkdownEditor.tsx` - Plugin/view imports and load order
- `src/context/WikiLinkContext.tsx` - `inheritedAncestorPath` prop

## Phase 4 Post-Implementation: inheritedAncestorPath Tests Added

Added 8 unit tests to `WikiLinkContext.test.tsx` for the `inheritedAncestorPath` prop:

1. **Top-level provider tests** (no inheritedAncestorPath):
   - `WHEN only currentNoteId is provided THEN ancestorPath is [currentNoteId]`
   - `WHEN currentNoteId is not provided THEN ancestorPath is empty`

2. **Nested provider tests** (with inheritedAncestorPath):
   - `WHEN both inheritedAncestorPath and currentNoteId provided THEN ancestorPath is [...inherited, currentNoteId]`
   - `WHEN inheritedAncestorPath provided but currentNoteId missing THEN ancestorPath is empty`
   - `WHEN inheritedAncestorPath is empty array and currentNoteId provided THEN ancestorPath is [currentNoteId]`

3. **Deeply nested path accumulation**:
   - `WHEN three levels of nesting THEN ancestorPath accumulates correctly`
   - `WHEN path reaches maximum practical depth THEN accumulation continues correctly`

4. **Immutability**:
   - `WHEN ancestorPath is computed THEN original inheritedAncestorPath is not mutated`

Total tests in WikiLinkContext.test.tsx: 19 (previously 11).

## Future Considerations

- **Error Boundaries**: Currently no React Error Boundary around NestedMilkdownEditor. If a nested editor throws, the error propagates. Consider adding for robustness.
- **Performance**: Each transclusion creates a new Milkdown instance. For deeply nested or many transclusions, this could impact performance. Consider lazy loading or virtualization for V2.
- **Caching**: No content caching - each transclusion fetches independently. Consider a cache layer if same note is transcluded multiple times.
