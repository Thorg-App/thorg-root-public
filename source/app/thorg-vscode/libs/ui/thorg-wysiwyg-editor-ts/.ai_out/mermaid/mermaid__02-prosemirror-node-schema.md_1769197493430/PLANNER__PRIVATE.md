# PLANNER Private Context - Task 02: ProseMirror Node Schema

## Session Context

- **Branch**: `mermaid__02-prosemirror-node-schema.md_1769197493430`
- **Date**: 2026-01-23
- **Task**: Create ProseMirror node schema for mermaid diagrams

## Reference Materials Reviewed

### Task 01 (Complete)
- `src/plugins/mermaid/remarkMermaid.ts` - MDAST node creation
- `MermaidDiagramMdastNode` interface with `type: 'mermaidDiagram'` and `value: string`
- Visits `code` nodes where `lang === 'mermaid'`, transforms to `mermaidDiagram` MDAST nodes

### Reference Pattern
- `src/plugins/standard-transclusion/standardTransclusionNode.ts` - main pattern to follow
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts` - test pattern

## Key Decisions Made

1. **Node Attributes**: Only `code: string` - no `identity` (ephemeral in component)
2. **Schema Pattern**: `group: 'inline', inline: true, atom: true` - matches transclusion
3. **Serialization**: Must produce `\`\`\`mermaid\n{code}\n\`\`\`` format exactly
4. **No Factory Function**: Unlike transclusion (which has config for alias position), mermaid node has no configuration, so no factory function needed

## Implementation Notes

### Key Difference from Transclusion
- Transclusion: Uses `serializeTransclusionSyntax()` helper for alias handling
- Mermaid: Simple inline serialization - no helper needed

### toDOM Considerations
- Using `<pre>` for placeholder instead of `<span>` for code display
- CSS class: `mermaidDiagramPlaceholder` (matches pattern: `standardTransclusionPlaceholder`)

### Type Safety
- Import `MermaidDiagramMdastNode` from `./remarkMermaid`
- Use type guard pattern in `parseMarkdown.match`

## Potential Issues to Watch

1. **Multi-line code handling**: Ensure newlines are preserved in attrs
2. **Empty code blocks**: Handle gracefully with default empty string - added explicit tests
3. **Special characters**: Backticks in diagram labels (rare edge case)
4. **Trailing whitespace**: Use `.trimEnd()` on code before serialization to ensure consistent round-trip

## Reviewer Feedback (2026-01-23)

**Verdict**: APPROVED WITH MINOR REVISIONS

### Changes Made
1. Added `.trimEnd()` to serialization logic - prevents double newlines if source has trailing whitespace
2. Added explicit test scenarios for empty code block handling (both parse and serialize directions)
3. Updated test scenario lettering (D -> E -> F) to accommodate new section

## Files to Create/Modify

### Create
- `src/plugins/mermaid/mermaidDiagramNode.ts`
- `src/plugins/mermaid/mermaidDiagramNode.test.ts`

### Modify
- `src/plugins/mermaid/index.ts` - add exports

## Next Tasks (After This One)

- Task 03: Mermaid Renderer Service (can parallelize)
- Task 04: React NodeView Component (depends on Tasks 02 + 03)
