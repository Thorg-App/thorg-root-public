# Plan Review: Mermaid Diagram Support

## Executive Summary

The plan is well-structured, follows existing codebase patterns closely, and makes sound architectural decisions. The recommended approach (live rendered diagrams, in-place editing, custom plugin, official mermaid-js) is appropriate and aligns with PARETO/KISS principles. There are a few technical concerns that need addressing before implementation, primarily around the unique identity generation and the remark transformation approach.

## Critical Issues (BLOCKERS)

### 1. Remark Transformation Approach is Fundamentally Different

**Issue**: The plan proposes transforming `code[lang=mermaid]` nodes in remark, but the existing wiki-link/transclusion patterns transform `text` nodes. Fenced code blocks are already parsed by commonmark as `code` MDAST nodes before any custom remark plugin runs.

**Impact**: The remarkMermaid plugin as described won't work. Code blocks are already separate MDAST nodes, not embedded in text.

**Recommendation**: The remark plugin should visit `code` nodes (not `text`) and check for `node.lang === 'mermaid'`, then transform them to `mermaidDiagram` nodes. This is actually simpler than the wiki-link pattern.

```typescript
// Correct approach
visit(tree, 'code', (node, index, parent) => {
  if (node.lang !== 'mermaid') return;
  if (parent === undefined || index === undefined) return;

  const mermaidNode: MermaidDiagramMdastNode = {
    type: 'mermaidDiagram',
    value: node.value,
  };

  parent.children.splice(index, 1, mermaidNode);
});
```

### 2. Identity Generation Strategy Not Defined

**Issue**: The plan mentions `identity: string // Unique ID for mermaid.render()` but doesn't specify how this ID will be generated or managed.

**Impact**: Mermaid's `render()` function requires globally unique IDs per diagram. If IDs collide (e.g., during copy/paste, multiple diagrams), rendering will fail or corrupt previous diagrams.

**Recommendation**: Define the strategy explicitly:
- Option A: Generate UUID on node creation (store in attrs)
- Option B: Generate deterministic ID from position (e.g., `mermaid-${getPos()}`)
- Option C: Generate ephemeral ID in the View component (not stored in attrs)

Option C is likely simplest and sufficient - generate `mermaid-${Date.now()}-${Math.random().toString(36).slice(2)}` in the React component.

## Major Concerns

### 1. Block-Level Node in Inline Context

**Concern**: The plan shows the node as block-level (`group: 'block'`), but markdown code blocks can appear in various contexts. The existing transclusion uses `group: 'inline', inline: true` with CSS for block display.

**Why**: Using `group: 'block'` may cause issues with the ProseMirror schema if mermaid blocks appear in contexts expecting inline content (though this is rare for code blocks).

**Suggestion**: Consider following the transclusion pattern (`group: 'inline'`, CSS for block display) for consistency, or verify that `group: 'block'` works correctly in all contexts. This should be tested early.

### 2. Missing Input Rule

**Concern**: The plan does not include an input rule for mermaid. While less critical than for wiki-links (users typically paste/type code blocks differently), it's inconsistent with the stated pattern.

**Suggestion**: Clarify whether an input rule is needed. For mermaid, it probably isn't - users don't typically type "```mermaid" and expect it to transform mid-typing. The commonmark preset already handles fenced code block creation. Mark this as intentionally omitted.

### 3. Test Mocking Strategy for mermaid.js

**Concern**: The plan mentions "may need to mock mermaid" in unit tests but doesn't elaborate.

**Suggestion**: Define the mocking strategy upfront:
- Mock at the `mermaidRenderer.ts` level for component tests
- Mock `mermaid` package imports for renderer unit tests
- Consider creating a `MermaidRenderer` interface if needed for DI

## Simplification Opportunities (PARETO)

### 1. Remove `identity` from Node Attrs

**Current**: Store `identity` in ProseMirror node attrs.

**Simpler**: Generate ephemeral IDs in the React component. The ID only matters for mermaid's internal DOM management, not for persistence or round-trip.

**Value**: One less attr to manage, simpler serialization, no collision concerns on paste/duplicate.

### 2. Phase 2 and 3 Can Be Parallelized

**Current**: Sequential phases - Phase 2 (Node Schema) then Phase 3 (Renderer Service).

**Simpler**: These are independent. The node schema doesn't depend on the renderer; the view component does.

**Value**: Could reduce implementation time if working in parallel.

### 3. Consider Deferring Toggle UI (Further PARETO)

**Current**: Build toggle between diagram/code view in MVP.

**Simpler Alternative**: For true 80/20, first ship view-only rendering. Users can edit mermaid in VSCode's text view. Add toggle in v2 if requested.

**Value**: Significantly simpler MVP. However, this changes the requirements - flagging for human decision.

## Minor Suggestions

1. **CSS file naming**: Consider `mermaidDiagram.css` to match other component patterns (e.g., `standardTransclusion.css`).

2. **Error message content**: Define what error messages to show. Mermaid's raw errors can be cryptic. Consider parsing for common issues (syntax errors, unknown diagram type).

3. **Theme synchronization**: The plan mentions using `neutral` theme. Consider reading from CSS variables or context if the editor supports light/dark mode switching.

4. **Debounce timing**: "Debounce rendering during rapid edits" - suggest 300ms as a reasonable default based on common practice.

5. **SVG sanitization**: While mermaid uses DOMPurify internally, document this assumption explicitly. If security requirements change, know where to add additional sanitization.

## Strengths

1. **Follows existing patterns**: The architecture mirrors wiki-link/transclusion structure exactly, making it predictable for maintainers.

2. **Sound decision rationale**: All four decision points have clear pros/cons tables and sensible recommendations.

3. **Phased approach**: Breaking into 6 phases with clear dependencies allows for incremental progress and early feedback.

4. **Comprehensive testing strategy**: Unit, integration, and visual tests are all planned with specific scenarios.

5. **Risk assessment**: Identifies realistic risks (bundle size, security, performance) with appropriate mitigations.

6. **Lazy loading**: Dynamic import for mermaid.js addresses the bundle size concern appropriately.

7. **Round-trip fidelity**: Correctly identifies this as a key requirement and plans for it.

## Questions for Clarification

1. The plan references `StandardTransclusionView.tsx` pattern - is this the correct reference? The actual component has async content loading and context dependencies that won't apply to mermaid.

2. Should mermaid diagrams support click interactions (e.g., clicking a node in a flowchart)? The plan doesn't mention this, and it's likely out of scope, but worth confirming.

3. For the "identity" attribute - is there an expectation that diagrams maintain identity across sessions (for caching, animation continuity, etc.)? If not, ephemeral IDs are fine.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Revision Required**: Address the **Critical Issue #1** (remark transformation approach) before implementation begins. The current description would lead to a non-working plugin. The fix is straightforward (visit `code` nodes, not `text`), but the plan should be updated to reflect this.

**Critical Issue #2** (identity generation) should have an explicit decision documented, though implementation can proceed with the simpler ephemeral approach.
