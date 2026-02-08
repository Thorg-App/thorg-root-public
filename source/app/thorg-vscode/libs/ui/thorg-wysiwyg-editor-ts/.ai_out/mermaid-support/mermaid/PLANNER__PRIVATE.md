# Mermaid Support - Private Context (PLANNER)

## Plan Status
**Iteration 1 Complete** - Plan revised based on PLAN_REVIEWER feedback. Ready for approval.

## Research Completed

### Milkdown Plugin-Diagram Status
- Package: `@milkdown/plugin-diagram` - **DEPRECATED/UNSUPPORTED**
- npm page says "Contact Support" - no longer maintained
- Source code exists at `github.com/Saul-Mirone/milkdown/tree/main/packages/plugin-diagram/src`
- Files: index.ts, node.ts, remark-mermaid.ts, shim.d.ts, style.ts, utility.ts
- Decision: Build custom plugin following our codebase patterns

### Mermaid.js Library
- Current version: 11.12.2 (as of January 2026)
- Recent security updates: CVE-2025-57347 fixed in dagre-d3-es, CVE-2025-26791 in DOMPurify
- Bundle size: ~2-3MB
- Requires browser DOM for SVG generation
- API: `mermaid.initialize()`, `mermaid.render()`, `mermaid.parse()`

### Mermaid API Key Points
```javascript
// Initialization (once)
mermaid.initialize({
  startOnLoad: false,
  securityLevel: 'strict',
  theme: 'neutral'
});

// Rendering (async)
const { svg, bindFunctions } = await mermaid.render(id, code);
element.innerHTML = svg;
if (bindFunctions) bindFunctions(element);

// Validation
const isValid = await mermaid.parse(code);
```

### Codebase Pattern Analysis

#### Plugin Structure Pattern (from wiki-link)
```
src/plugins/wiki-link/
  |- index.ts              # Exports, combined plugin
  |- remarkWikiLink.ts     # MDAST transformation ($remark)
  |- wikiLinkNode.ts       # ProseMirror schema ($node)
  |- wikiLinkInputRule.ts  # Input rule ($inputRule)
  |- wikiLinkView.ts       # $view registration
  |- WikiLinkView.tsx      # React component
  |- wikiLinkUtils.ts      # Utilities
  |- wikiLink.css          # Styles
```

#### Plugin Result Pattern
```typescript
export interface WikiLinkPluginResult {
  plugins: MilkdownPlugin[];
  nodeSchema: ReturnType<typeof createWikiLinkNode>;
}
```

#### View Registration Pattern
```typescript
export function createWikiLinkView(
  nodeViewFactory: ReturnType<typeof useNodeViewFactory>,
  nodeSchema: WikiLinkNodeSchema = wikiLinkNode
) {
  return $view(nodeSchema as $Node, () =>
    nodeViewFactory({
      component: WikiLinkView,
      as: 'span',
      contentAs: 'span',
    })
  );
}
```

### Key Technical Insights

1. **Remark transformation**: Use `$remark` to transform `code` nodes with `lang === 'mermaid'` to custom `mermaidDiagram` MDAST node

2. **CRITICAL (post-review)**: Mermaid visits `code` MDAST nodes (NOT `text` nodes like wiki-link). This is simpler - no text splitting, just node type transformation.

3. **Block vs Inline (post-review)**: Use `group: 'inline', inline: true` with CSS `display: block` - matches transclusion pattern for consistency.

4. **Identity attribute (post-review)**: REMOVED from node attrs. Generate ephemeral ID in React component using `useRef`.

5. **No InputRule needed**: Unlike wiki-link, mermaid blocks are created by typing ``` not by special syntax. Commonmark handles this already.

6. **Error boundary**: Follow TransclusionErrorBoundary pattern for React error handling

### Milkdown Code Block Handling

Commonmark preset handles fenced code blocks. The `code` MDAST node has:
- `type: 'code'`
- `lang: string` (the language identifier like 'mermaid')
- `value: string` (the code content)

Our remark plugin needs to intercept `code` nodes where `lang === 'mermaid'` and transform to `mermaidDiagram`.

### Security Considerations

1. Mermaid's securityLevel options:
   - `strict` (default): Disables clicks, encodes HTML
   - `antiscript`: Allows HTML except scripts
   - `loose`: Allows all HTML
   - `sandbox`: Iframe isolation (beta)

2. Recommendation: Use `strict` for security
3. Mermaid uses DOMPurify internally - we rely on this for SVG sanitization

### Bundle Size Strategy

Options considered:
1. **Direct import**: Full size on initial load
2. **Dynamic import**: Lazy load when first diagram encountered (RECOMMENDED)
3. **CDN**: Load from CDN (adds external dependency)

Recommendation: Dynamic import in mermaidRenderer.ts

## Questions Resolved Internally

Q: Should we support real-time preview during code editing?
A: No for MVP. Follow PARETO - in-place toggle is 80% value with 20% complexity. Can add live preview later if requested.

Q: Should we create an input rule like `:::mermaid`?
A: No. Commonmark already handles ``` syntax. Don't duplicate functionality.

Q: How to handle code block vs mermaid block conflict?
A: Remark plugin transforms MDAST AFTER commonmark processes it. We visit existing `code` nodes.

Q: How to generate unique IDs for mermaid.render()?
A: Generate ephemeral IDs in React component. No need for persistence. Pattern: `mermaid-${Date.now()}-${Math.random().toString(36).slice(2)}`

## Implementation Notes

### Remark Plugin Structure (CORRECTED)
```typescript
// Visits 'code' nodes, NOT 'text' nodes
export const remarkMermaid = $remark('remarkMermaid', () => () => (tree) => {
  visit(tree, 'code', (node, index, parent) => {
    if (node.lang !== 'mermaid') return;
    if (parent === undefined || index === undefined) return;

    const mermaidNode: MermaidDiagramMdastNode = {
      type: 'mermaidDiagram',
      value: node.value,
    };

    parent.children.splice(index, 1, mermaidNode);
  });
});
```

### Node Schema Structure (CORRECTED)
```typescript
export const mermaidDiagramNode = $node('mermaidDiagram', () => ({
  // Inline with CSS block display - matches transclusion pattern
  group: 'inline',
  inline: true,
  atom: true,
  // No identity attr - ephemeral ID in component
  attrs: {
    code: { default: '' },
  },
  // ...parseDOM, toDOM, parseMarkdown, toMarkdown
}));
```

### Component ID Generation
```typescript
// In MermaidDiagramView.tsx
const mermaidId = useRef(`mermaid-${Date.now()}-${Math.random().toString(36).slice(2)}`);
```

### Component State Machine
```
Initial -> loading (render requested)
loading -> rendered (SVG received)
loading -> error (mermaid error)
rendered/error -> code (user clicks edit)
code -> loading (user finishes edit)
```

## Risks Identified

1. **Mermaid version upgrades**: May change API. Pin version or handle gracefully.
2. **Large diagrams**: May cause performance issues. Consider max size or timeout.
3. **Concurrent renders**: Mermaid uses DOM, concurrent renders may conflict. Queue or lock.
4. **Theme mismatch**: Mermaid theme vs Nord theme. Test different options.

## Feedback Processing Summary

### Accepted Feedback
- Clarified remark visits `code` nodes
- Removed `identity` from node attrs
- Changed to `group: 'inline'` with CSS block display
- Added test mocking strategy
- Renamed CSS to `mermaidDiagram.css`
- Added 300ms debounce recommendation
- Added security documentation for DOMPurify

### Rejected Feedback
- Defer toggle UI for view-only MVP: Rejected to maintain requirements. Flagged for human decision if scope reduction needed.

## Next Steps
Plan ready for human approval. Implementation can begin after approval.
