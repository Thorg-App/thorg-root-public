# Task 01: Core Infrastructure - Private Context

## Status: COMPLETED

## Implementation Plan

1. [x] Add mermaid npm package as a dependency
2. [x] Create src/plugins/mermaid/ directory structure
3. [x] Implement remarkMermaid.ts with MermaidDiagramMdastNode type
4. [x] Write unit tests for remarkMermaid (BDD style)
5. [x] Create index.ts with exports
6. [x] Run tests and verify implementation

## Implementation Notes

### Pattern followed

Followed the pattern from `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` but simpler because:
- Mermaid transforms `code` nodes (already block-level, parsed by commonmark)
- Standard transclusion transforms `text` nodes (requires splitting text)

The mermaid remark plugin is much simpler - just visit code nodes and replace.

### Testing approach

Unlike wiki-link tests that test a helper function (`parseWikiLinksFromText`), the mermaid tests directly test the transformation logic. Created a test utility `applyMermaidTransformation` that replicates the plugin logic for isolated testing.

### Key decisions

1. **Case sensitivity**: The plugin uses exact match `node.lang === 'mermaid'`, so `MERMAID` or ` mermaid` won't match. This is intentional - follows markdown convention.

2. **Empty/whitespace content**: Preserved as-is. Empty mermaid blocks create nodes with empty value. The rendering layer (Task 03) can decide how to handle these.

3. **No validation**: The remark plugin doesn't validate mermaid syntax. That's the renderer's responsibility (Task 03).

## Files Created

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/remarkMermaid.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/remarkMermaid.test.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/index.ts`

## Files Modified

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/package.json` - added mermaid dependency

## Verification Results

- All 14 new tests pass
- All 285 project tests pass
- TypeScript compiles successfully
- Lint passes

## Handoff to Task 02

Task 02 will create `mermaidDiagramNode.ts` which needs to:
1. Import `MermaidDiagramMdastNode` type from this module
2. Create ProseMirror node with `parseMarkdown` that matches `type: 'mermaidDiagram'`
3. Create `toMarkdown` that outputs markdown code block with lang='mermaid'
