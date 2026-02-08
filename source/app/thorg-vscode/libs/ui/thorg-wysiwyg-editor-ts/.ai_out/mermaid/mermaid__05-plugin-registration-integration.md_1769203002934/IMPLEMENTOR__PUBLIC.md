# Task 05: Plugin Registration and Integration - Implementation Summary

## Status: COMPLETE (Iteration 2)

All acceptance criteria have been met. TypeScript build issues from Iteration 1 have been resolved.

## Iteration 2 Fixes

Fixed TypeScript build errors identified by code review:

1. **vi.fn generic syntax** - Updated to new Vitest syntax:
   - Changed `vi.fn<[string, string], Promise<RenderResult>>()`
   - To `vi.fn<(id: string, code: string) => Promise<RenderResult>>()`
   - Files: `MermaidDiagramView.test.tsx`, `__mocks__/mermaidRenderer.ts`

2. **MilkdownPlugin type mismatch** - Added proper type handling:
   - `$remark` returns a tuple type, not a direct `MilkdownPlugin`
   - Added `.flat() as MilkdownPlugin[]` cast in `createMermaidPlugin()`
   - File: `src/plugins/mermaid/index.ts`

3. **View mode comparison warning** - Restructured test to avoid TypeScript narrowing:
   - Extracted toggle logic into a function to prevent type narrowing
   - File: `MermaidDiagramView.test.tsx` line 98-104

4. **Mock type cast** - Fixed mermaid mock type assertion:
   - Added `unknown` intermediate cast for proper type conversion
   - File: `mermaidRenderer.test.ts`

5. **Deviation documentation** - Created per CLAUDE.md standards:
   - `doc/ai_comm/mermaid/deviation/inline-to-block-node-change.md`

## Completed (Iteration 1)

### Phase 1: Factory Function
- Added `createMermaidPlugin()` factory function to `src/plugins/mermaid/index.ts`
- Added `MermaidPluginResult` interface with `plugins` and `nodeSchema` properties
- Re-exported necessary types from the index file

### Phase 2: Editor Integration
- Integrated mermaid plugin in `src/components/ThorgMarkdownEditor.tsx`
- Imported CSS styles (`../plugins/mermaid/mermaidDiagram.css`)
- Created plugin instance with `useMemo(() => createMermaidPlugin(), [])`
- Added to editor chain with `.use(mermaidPlugin.plugins)` and `.use(createMermaidDiagramView(...))`

### Phase 3: Integration Tests
- Created `src/test/usecase/mermaid-integration.test.tsx`
- Tests verify:
  - Single mermaid diagram renders
  - Multiple mermaid diagrams render
  - Mixed content (mermaid + wiki-links + transclusions) renders
  - Non-mermaid code blocks are not converted
  - Toggle button is present

### Phase 4: Visual Verification
- Verified with Playwright MCP
- Screenshots captured showing:
  - Flowchart diagram rendering correctly
  - Sequence diagram rendering correctly
  - Code edit mode working
  - Toggle button functionality

## Deviation

**Changed mermaidDiagramNode from inline to block-level**

The original Task 02 implementation defined `mermaidDiagramNode` as:
```typescript
group: 'inline',
inline: true,
```

This caused integration failures because code blocks (which mermaid transforms from) are block-level elements in MDAST. When Milkdown tried to place the mermaidDiagram node in the document, it failed with "Cannot create node for doc" because inline nodes cannot be direct children of the document root.

Changed to:
```typescript
group: 'block',
// (no inline: true)
```

Also updated:
- `parseDOM` tag from `span[data-mermaid-diagram]` to `div[data-mermaid-diagram]`
- `toDOM` return type from `HTMLSpanElement` to `HTMLDivElement`
- `createMermaidDiagramView` from `as: 'span'` to `as: 'div'`
- Unit tests in `mermaidDiagramNode.test.ts` to reflect block-level schema

This is the correct design since mermaid code blocks are naturally block-level content in Markdown.

## Files Modified

| File | Change |
|------|--------|
| `src/plugins/mermaid/index.ts` | Added `createMermaidPlugin()` factory, `MermaidPluginResult` type |
| `src/plugins/mermaid/mermaidDiagramNode.ts` | Changed from inline to block-level node |
| `src/plugins/mermaid/mermaidDiagramNode.test.ts` | Updated tests for block-level schema |
| `src/plugins/mermaid/mermaidDiagramView.ts` | Changed container from span to div |
| `src/components/ThorgMarkdownEditor.tsx` | Added mermaid plugin integration |
| `src/test/usecase/mermaid-integration.test.tsx` | New file - integration tests |

## Test Results

All 368 tests pass, including:
- 8 new mermaid integration tests
- 21 mermaidDiagramNode unit tests (updated)
- 42 MermaidDiagramView unit tests
- All existing tests unchanged

## Build Status

`npm run build` - SUCCESS
`npm run test:run` - 368/368 tests pass

## Files Modified in Iteration 2

| File | Change |
|------|--------|
| `src/plugins/mermaid/MermaidDiagramView.test.tsx` | Fixed vi.fn syntax, fixed type narrowing test |
| `src/plugins/mermaid/__mocks__/mermaidRenderer.ts` | Fixed vi.fn syntax |
| `src/plugins/mermaid/index.ts` | Fixed MilkdownPlugin type cast |
| `src/plugins/mermaid/mermaidRenderer.test.ts` | Fixed mock type cast |
| `doc/ai_comm/mermaid/deviation/inline-to-block-node-change.md` | NEW - deviation documentation |
