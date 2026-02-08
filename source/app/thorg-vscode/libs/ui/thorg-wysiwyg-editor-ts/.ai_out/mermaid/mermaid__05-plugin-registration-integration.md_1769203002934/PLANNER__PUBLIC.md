# Implementation Plan: Task 05 - Plugin Registration and Integration

**Revision 1**: Updated to include `createMermaidPlugin()` factory per task requirements and reviewer feedback.

## Problem Understanding

**Goal**: Wire together all existing mermaid plugin components and integrate them into ThorgMarkdownEditor so that:
1. Mermaid code blocks in markdown are parsed and rendered as interactive diagrams
2. Users can toggle between diagram view and code editing mode
3. Changes round-trip correctly (markdown -> editor -> markdown)

**Key Constraints**:
- All component pieces already exist and are tested in `src/plugins/mermaid/`
- Must follow existing wiki-link integration pattern for consistency (factory function)
- Mermaid requires no external config (unlike wiki-link which needs resolver)
- Mermaid should always be enabled (unlike wiki-link which is conditional)

**Assumptions**:
- The existing mermaid components are correct and tested
- CSS variables from `editor-variables.css` are already available (used by mermaid CSS)
- Integration follows the established pattern in ThorgMarkdownEditor

## High-Level Architecture

### Current Plugin Chain (ThorgMarkdownEditor.tsx)
```
Editor.make()
  .config(nord)
  .use(commonmark)      // Base markdown
  .use(gfm)             // Tables, task lists
  .use(listener)        // Change detection
  .use(tableControlsPlugin)
  .use(wikiFeaturePlugins.plugins)  // Transclusion + wiki-link
  .use(resolver ? createStandardTransclusionView(...) : [])
  .use(resolver ? createWikiLinkView(...) : [])
```

### Target Plugin Chain (with Mermaid)
```
Editor.make()
  .config(nord)
  .use(commonmark)      // Base markdown
  .use(gfm)             // Tables, task lists
  .use(listener)        // Change detection
  .use(tableControlsPlugin)
  .use(wikiFeaturePlugins.plugins)  // Transclusion + wiki-link
  .use(resolver ? createStandardTransclusionView(...) : [])
  .use(resolver ? createWikiLinkView(...) : [])
  .use(mermaidPlugin.plugins)     // NEW: remarkMermaid + mermaidDiagramNode
  .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))  // NEW: React view
```

Note: `mermaidPlugin` is created via `useMemo(() => createMermaidPlugin(), [])` in component body.

### Data Flow
```
Markdown Input
    |
    v
remarkMermaid ($remark)
    | Transforms ```mermaid ... ``` to mermaidDiagram MDAST nodes
    v
mermaidDiagramNode (parseMarkdown)
    | Converts MDAST to ProseMirror nodes
    v
createMermaidDiagramView ($view)
    | Replaces toDOM with MermaidDiagramView React component
    v
MermaidDiagramView
    | Renders SVG via mermaidRenderer service
    v
Visual Diagram with Edit Toggle
```

## Implementation Phases

### Phase 1: Add Factory Function to index.ts

**Goal**: Create `createMermaidPlugin()` factory and `MermaidPluginResult` type per task requirements

**Components Affected**:
- `src/plugins/mermaid/index.ts`

**Key Steps**:

1. Add import for `MilkdownPlugin` type:
   ```typescript
   import type { MilkdownPlugin } from '@milkdown/ctx';
   ```

2. Add `MermaidPluginResult` interface:
   ```typescript
   export interface MermaidPluginResult {
     readonly plugins: MilkdownPlugin[];
     readonly nodeSchema: typeof mermaidDiagramNode;
   }
   ```

3. Add `createMermaidPlugin()` factory function:
   ```typescript
   export function createMermaidPlugin(): MermaidPluginResult {
     return {
       plugins: [remarkMermaid, mermaidDiagramNode],
       nodeSchema: mermaidDiagramNode,
     };
   }
   ```

**Dependencies**: None (all underlying components exist)

**Verification**:
- TypeScript compiles without errors
- Exports are available from index.ts

### Phase 2: Editor Integration

**Goal**: Add mermaid plugins to ThorgMarkdownEditor plugin chain

**Components Affected**:
- `src/components/ThorgMarkdownEditor.tsx`

**Key Steps**:

1. Add imports for mermaid factory and view:
   ```typescript
   import {
     createMermaidPlugin,
     createMermaidDiagramView
   } from '../plugins/mermaid';
   ```

2. Add CSS import for mermaid styles:
   ```typescript
   import '../plugins/mermaid/mermaidDiagram.css';
   ```

3. In MilkdownEditorCore component body, create mermaid plugin instance:
   ```typescript
   const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
   ```

4. In useEditor, add mermaid plugins after wiki features:
   ```typescript
   .use(mermaidPlugin.plugins)
   .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
   ```

**Dependencies**: Phase 1 complete

**Verification**:
- Editor loads without errors
- Dev server shows mermaid diagrams rendering

### Phase 3: Integration Tests

**Goal**: Verify markdown round-trip fidelity

**Components Affected**:
- New file: `src/test/usecase/mermaid-integration.test.tsx`

**Key Scenarios to Test**:

1. **Basic parsing**: Mermaid code block in markdown renders as diagram
2. **Round-trip fidelity**: Input markdown === Output markdown (after normalization)
3. **Multiple diagrams**: Document with multiple mermaid blocks works correctly
4. **Mixed content**: Mermaid blocks alongside other content (headers, paragraphs, wiki-links)
5. **Empty code block**: `\`\`\`mermaid\n\`\`\`` handles gracefully

**Test Pattern** (following bracket-escaping.test.tsx):
```typescript
describe('Mermaid Diagram Integration', () => {
  describe('GIVEN markdown with mermaid code block', () => {
    it('WHEN rendered THEN diagram component appears', async () => {
      // Render editor with mermaid markdown
      // Wait for editor to load
      // Assert mermaidDiagram element exists
    });

    it('WHEN user edits content THEN markdown round-trips correctly', async () => {
      // Render with mermaid code block
      // Trigger edit (add space somewhere)
      // Verify onUserEdit output contains original mermaid block
    });
  });
});
```

**Dependencies**: Phase 2 complete

**Verification**: All tests pass

### Phase 4: Visual Verification with Playwright

**Goal**: Confirm visual rendering works correctly

**Key Scenarios**:
1. Navigate to dev server with mermaid content
2. Take screenshot showing rendered diagram
3. Click edit toggle, verify code editor appears
4. Make edit, verify diagram updates

**Dependencies**: Phase 2 complete, dev server running

## Technical Considerations

### Plugin Loading Order

The mermaid plugins must load **after** commonmark because:
- remarkMermaid visits `code` nodes which are created by commonmark
- If remarkMermaid loads before commonmark, there are no code nodes to transform

Recommended position: After wiki features, before the end of the chain.

```typescript
.use(wikiFeaturePlugins.plugins)
.use(resolver ? createStandardTransclusionView(...) : [])
.use(resolver ? createWikiLinkView(...) : [])
// Mermaid: always enabled, no conditional
.use(mermaidPlugin.plugins)
.use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
```

### Object Identity for $view

CRITICAL: The `createMermaidDiagramView` function must receive the exact same `mermaidDiagramNode` instance that was passed to `.use()`. This is why we use the factory pattern:

```typescript
const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
// ...
.use(mermaidPlugin.plugins)  // Uses mermaidDiagramNode from factory
.use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))  // Same instance
```

The factory returns `{ plugins, nodeSchema }` where:
- `plugins` contains the remarkMermaid and mermaidDiagramNode instances
- `nodeSchema` is the same mermaidDiagramNode for view registration

This ensures object identity is preserved.

### Why Use Factory (Matching Wiki-Link Pattern)

Even though mermaid has no configuration, we use the factory pattern to:
1. Follow the established wiki-link pattern for consistency
2. Ensure object identity between plugin registration and view registration
3. Meet the explicit task acceptance criteria

### Error Handling

The mermaidRenderer service already handles errors gracefully:
- Invalid mermaid syntax shows error message in component
- Component remains editable (user can fix the code)
- No editor crashes

### Performance Considerations

- Mermaid rendering is async and debounced (300ms in code mode)
- Initial render happens once when node mounts
- Re-renders only when code attribute changes
- SVG output is cached in component state

## Testing Strategy

### Unit Tests (Already Done)
- remarkMermaid.test.ts - MDAST transformation
- mermaidDiagramNode.test.ts - Schema and serialization
- mermaidRenderer.test.ts - Rendering service
- MermaidDiagramView.test.tsx - React component

### Integration Tests (This Task)
Location: `src/test/usecase/mermaid-integration.test.tsx`

Test categories:
1. **Rendering**: Diagram appears in DOM
2. **Round-trip**: Markdown fidelity preserved
3. **Coexistence**: Works with other plugins (wiki-links, tables)

### Visual Tests (Manual via Playwright)
- Screenshot comparison
- Interactive editing flow

## Open Questions / Decisions Needed

None - all design decisions are determined by existing patterns:
1. Integration pattern: Follow wiki-link example
2. Plugin order: After wiki features
3. Always enabled: No conditional loading
4. CSS import: Direct import in ThorgMarkdownEditor.tsx

## Files to Create/Modify

| File | Action | Description |
|------|--------|-------------|
| `src/plugins/mermaid/index.ts` | MODIFY | Add `createMermaidPlugin()` factory and `MermaidPluginResult` type |
| `src/components/ThorgMarkdownEditor.tsx` | MODIFY | Add mermaid imports and plugin chain using factory |
| `src/test/usecase/mermaid-integration.test.tsx` | CREATE | Integration tests for round-trip |

## Estimated Effort

- Phase 1 (Factory): ~10 minutes
- Phase 2 (Integration): ~15 minutes
- Phase 3 (Tests): ~30 minutes
- Phase 4 (Visual): ~15 minutes

Total: ~1 hour

This is a straightforward integration task following established patterns.

## Acceptance Criteria Checklist

From task requirements:
- [ ] `src/plugins/mermaid/index.ts` exports `createMermaidPlugin()`
- [ ] `createMermaidDiagramView()` exported (already done in Task 04)
- [ ] Types exported: `MermaidDiagramNodeAttrs` (already done), `MermaidPluginResult` (new)
- [ ] Mermaid plugin integrated in `ThorgMarkdownEditor.tsx`
- [ ] CSS imported in editor
- [ ] Mermaid diagrams render in dev bootstrap
- [ ] `onUserEdit` fires when diagram code is modified
- [ ] Integration tests pass
