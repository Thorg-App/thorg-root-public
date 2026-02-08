# Task 01: Core Infrastructure - Completed

## Summary

Implemented the core infrastructure for Mermaid diagram support in the Thorg WYSIWYG editor.

## What Was Done

- Added `mermaid` npm package (v11.12.2) as a dependency
- Created `src/plugins/mermaid/` directory structure
- Implemented `remarkMermaid.ts` - remark plugin that transforms `code[lang=mermaid]` MDAST nodes to `mermaidDiagram` custom MDAST nodes
- Created `MermaidDiagramMdastNode` TypeScript interface for the custom MDAST node type
- Wrote comprehensive unit tests (14 tests) following BDD style GIVEN/WHEN/THEN pattern
- Created `index.ts` with public exports

## Files Created

```
src/plugins/mermaid/
  |- index.ts                    # Plugin exports
  |- remarkMermaid.ts            # MDAST: code[lang=mermaid] -> mermaidDiagram node
  |- remarkMermaid.test.ts       # 14 unit tests
```

## Key Implementation Details

### MermaidDiagramMdastNode Interface

```typescript
export interface MermaidDiagramMdastNode {
  type: 'mermaidDiagram';
  value: string;  // The Mermaid source code
}
```

### Remark Plugin

The `remarkMermaid` plugin:
- Uses `unist-util-visit` to traverse the MDAST tree
- Visits `code` nodes (already parsed by commonmark)
- Checks if `node.lang === 'mermaid'`
- Replaces matching nodes with `mermaidDiagram` MDAST nodes
- Preserves the original mermaid source code in the `value` property

### Test Coverage

Tests verify:
- Transforms mermaid code blocks correctly
- Ignores non-mermaid code blocks (javascript, python, etc.)
- Ignores code blocks without a language
- Handles empty mermaid blocks
- Handles whitespace-only mermaid blocks
- Handles mixed content with multiple block types
- Handles multiple mermaid blocks
- Preserves various diagram types (flowchart, sequence, pie, class)
- Case-sensitive language matching (MERMAID vs mermaid)

## Verification

```bash
npm run test:run src/plugins/mermaid/remarkMermaid.test.ts
# All 14 tests pass

npm run build
# TypeScript compiles successfully

npm run lint
# No lint errors
```

## Notes

- This task focuses ONLY on the remark transformation layer
- The ProseMirror node schema (`mermaidDiagramNode.ts`) is Task 02
- The rendering/view component is Task 03
- The mermaid package adds ~400KB to the bundle size (expected)

## Dependencies Added

- `mermaid`: ^11.12.2

## Next Steps (Task 02)

Create `mermaidDiagramNode.ts` with:
- ProseMirror node schema definition
- `parseMarkdown` handler to match `mermaidDiagram` MDAST nodes
- `toMarkdown` handler to serialize back to mermaid code blocks
