# Task 05: Implementation State (Private)

## Iteration 2 Complete

Fixed all TypeScript build errors from code review. Build and tests now pass.

## Iteration 1 Summary

All phases completed successfully.

## Key Technical Notes

### Object Identity Issue
The critical requirement for `createMermaidPlugin()` factory is that it returns the same `mermaidDiagramNode` instance in both `plugins` array and `nodeSchema`. Milkdown's `$view` matches by object identity, not type name.

Current implementation correctly handles this:
```typescript
export function createMermaidPlugin(): MermaidPluginResult {
  return {
    plugins: [remarkMermaid, mermaidDiagramNode],
    nodeSchema: mermaidDiagramNode,  // Same instance
  };
}
```

### Block vs Inline Schema Fix
Original design (Task 02) used inline schema which failed during integration because:
1. Mermaid transforms code blocks (block-level MDAST nodes)
2. The resulting mermaidDiagram nodes appeared at document root level
3. ProseMirror schema rejected inline nodes at root level

The fix changed mermaidDiagramNode to `group: 'block'` which correctly models that mermaid code blocks are block-level content.

### Integration Test Limitations
Round-trip tests (editing markdown and verifying output) are unreliable in jsdom because:
1. `fireEvent.input` doesn't trigger proper ProseMirror transactions
2. The editor's DOM change detection doesn't work the same as real browser

Tests focus on rendering verification, with visual Playwright tests for full functionality.

## Files Changed Summary

1. **src/plugins/mermaid/index.ts**
   - Added MilkdownPlugin import
   - Added internal imports for remarkMermaid, mermaidDiagramNode
   - Added MermaidPluginResult interface
   - Added createMermaidPlugin() factory

2. **src/plugins/mermaid/mermaidDiagramNode.ts**
   - Changed group from 'inline' to 'block'
   - Removed inline: true
   - Changed parseDOM tag from span to div
   - Changed toDOM to create div instead of span

3. **src/plugins/mermaid/mermaidDiagramNode.test.ts**
   - Updated schema definition tests from inline to block

4. **src/plugins/mermaid/mermaidDiagramView.ts**
   - Changed as: 'span' to as: 'div'
   - Removed contentAs: 'span'

5. **src/components/ThorgMarkdownEditor.tsx**
   - Added imports for createMermaidPlugin, createMermaidDiagramView
   - Added CSS import
   - Added mermaidPlugin with useMemo
   - Added .use() calls in editor chain

6. **src/test/usecase/mermaid-integration.test.tsx** (new)
   - 8 integration tests for rendering verification

## Playwright Screenshots

Saved to `.playwright-mcp/`:
- `mermaid-integration-visual-test.png` - Flowchart rendering
- `mermaid-integration-full-page.png` - Both diagrams
- `mermaid-code-edit-mode.png` - Code editing mode

## Iteration 2 Fixes Applied

### 1. vi.fn Generic Syntax
Vitest changed the generic signature. Old: `vi.fn<[Args], Return>()`. New: `vi.fn<(args) => Return>()`.

Files fixed:
- `src/plugins/mermaid/MermaidDiagramView.test.tsx:21`
- `src/plugins/mermaid/__mocks__/mermaidRenderer.ts:14`

### 2. MilkdownPlugin Type
`$remark` returns a tuple type `[$Ctx, MilkdownPlugin]`, not a direct `MilkdownPlugin`.
Fixed by flattening and casting: `[remarkMermaid, mermaidDiagramNode].flat() as MilkdownPlugin[]`

### 3. TypeScript Type Narrowing in Test
TypeScript narrows `let mode: MermaidViewMode = 'code'` to literal type `'code'`, making subsequent comparisons impossible.
Fixed by extracting toggle logic into a function that accepts the union type.

### 4. Mock Type Cast
Import returns actual Mermaid type but we expect mock type. Added `unknown` intermediate: `as unknown as typeof mockMermaid`

### 5. Deviation Documentation
Created `doc/ai_comm/mermaid/deviation/inline-to-block-node-change.md` per CLAUDE.md standards.

## Next Steps

Task 05 complete. Task 06 (E2E Testing) can proceed with round-trip verification using Playwright.
