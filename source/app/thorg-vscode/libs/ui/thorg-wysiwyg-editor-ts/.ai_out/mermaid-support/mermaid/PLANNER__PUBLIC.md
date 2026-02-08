# Mermaid Support - Public Context (PLANNER)

## Plan Status

**Current State**: Iteration 1 Complete - Ready for Approval

The plan has been reviewed and revised based on PLAN_REVIEWER feedback. All critical and major issues have been addressed.

## Key Decisions Made

### Recommended Approach
1. **Rendering**: Live rendered diagrams with toggle to code edit mode
2. **Editing**: In-place code editing (click to toggle, blur to render)
3. **Library**: Official mermaid-js package (v11.x)
4. **Integration**: Build custom Milkdown plugin (not use deprecated @milkdown/plugin-diagram)

### Technical Approach (Post-Review)
- **`group: 'inline', inline: true`** with CSS block display (matches transclusion pattern)
- **Ephemeral IDs** generated in React component (not stored in node attrs)
- **No input rules** needed - commonmark handles code block creation
- **Remark visits `code` nodes** (not `text` nodes like wiki-link) - simpler pattern

### Rationale
- Follows 80/20 principle - live rendering delivers most value
- Custom plugin follows existing codebase patterns (wiki-link, transclusion)
- Official mermaid package has best security/support
- Deprecated Milkdown plugin is not maintained

## Architecture Summary

```
src/plugins/mermaid/
  |- index.ts                  # Plugin exports
  |- remarkMermaid.ts          # MDAST transformation (visits code nodes)
  |- mermaidDiagramNode.ts     # ProseMirror schema (inline with CSS block)
  |- mermaidDiagramView.ts     # $view registration
  |- MermaidDiagramView.tsx    # React component (ephemeral ID generation)
  |- mermaidRenderer.ts        # Mermaid.js wrapper
  |- mermaidDiagram.css        # Styling (display: block)
  |- __mocks__/
      |- mermaidRenderer.ts    # Test mock
```

## Implementation Phases

1. **Core Infrastructure** - Remark plugin, add mermaid dependency
2. **ProseMirror Node** - Schema definition, markdown round-trip (can parallelize with 3)
3. **Renderer Service** - Mermaid initialization and rendering (can parallelize with 2)
4. **React NodeView** - Interactive diagram component
5. **Integration** - Wire into ThorgMarkdownEditor
6. **Polish** - Visual testing, edge cases

## Reviewer Feedback Status

| Feedback | Decision | Status |
|----------|----------|--------|
| Remark visits `code` nodes, not `text` | ACCEPT | Clarified in plan |
| Ephemeral IDs, not stored in attrs | ACCEPT | Updated interfaces |
| Use `group: 'inline'` like transclusion | ACCEPT | Updated node schema |
| Add test mocking strategy | ACCEPT | Added to Testing section |
| Defer toggle UI (view-only MVP) | REJECT | Maintains requirements |
| Rename CSS file | ACCEPT | Changed to `mermaidDiagram.css` |
| 300ms debounce | ACCEPT | Added to technical notes |
| Document DOMPurify reliance | ACCEPT | Added security section |

## Open Questions for Human

1. Should diagrams be editable in WYSIWYG (toggle mode) or only in VSCode text view?
2. Which mermaid theme? (`neutral`, `dark`, or `default`)
3. Should we follow @milkdown/plugin-diagram config format for compatibility?
4. Bundle size (~2-3MB) acceptable?
5. View-only MVP as scope reduction option? (flagged by reviewer)

## Dependencies Added

- `mermaid` package (~2-3MB, lazy loaded via dynamic import)

## Files Changed

- `package.json` - add mermaid
- `ThorgMarkdownEditor.tsx` - add mermaid plugin
- `DevBootstrapApp.tsx` - add examples

## Related Documents

- [Full Implementation Plan](../../../plan/mermaid/PLAN.md)
- [Iteration 1 Response](./PLAN_ITERATION_1.md)
- [Plan Review](./PLAN_REVIEW.md)
- [Mermaid.js Docs](https://mermaid.js.org/)
