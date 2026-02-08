# Plan Iteration 1: Response to PLAN_REVIEWER Feedback

## Summary

The PLAN_REVIEWER approved the plan with minor revisions. I evaluated each feedback point and made decisions to incorporate or reject based on technical accuracy and PARETO/KISS principles.

---

## Critical Issues

### Critical Issue #1: Remark Transformation Approach

**Feedback**: The plan describes transforming `code[lang=mermaid]` similar to wiki-link's text node transformation, but this is incorrect because fenced code blocks are already parsed as `code` MDAST nodes.

**Decision**: **ACCEPT**

**Rationale**: The reviewer is **technically correct**, BUT my private context (`PLANNER__PRIVATE.md`) already shows the correct approach:

```typescript
visit(tree, 'code', (node, index, parent) => {
  if (node.lang !== 'mermaid') return;
  // ...
});
```

The main PLAN.md narrative was unclear about this distinction. I will clarify the plan to explicitly state that we visit `code` nodes (not `text` nodes like wiki-link). This is indeed simpler than the wiki-link pattern.

---

### Critical Issue #2: Identity Generation Strategy Not Defined

**Feedback**: The plan mentions `identity: string` but doesn't specify how IDs are generated.

**Decision**: **ACCEPT** (with simplification)

**Rationale**: The reviewer correctly identifies this gap. I accept the recommendation to use **ephemeral IDs generated in the React component** rather than storing them in node attrs. This follows KISS:

- IDs only matter for mermaid's internal DOM operations
- No need for persistence across sessions
- Eliminates collision concerns on copy/paste

**Change**: Remove `identity` from node attrs entirely. Generate ephemeral ID in `MermaidDiagramView.tsx`:
```typescript
const mermaidId = useRef(`mermaid-${Date.now()}-${Math.random().toString(36).slice(2)}`);
```

---

## Major Concerns

### Major Concern #1: Block-Level Node in Inline Context

**Feedback**: Consider following transclusion pattern (`group: 'inline'`, CSS for block display) for consistency.

**Decision**: **ACCEPT**

**Rationale**: After reviewing `standardTransclusionNode.ts`, I confirm the transclusion uses `group: 'inline', inline: true` with CSS `display: block`. The comments explain this allows transclusion to be parsed inline but rendered as block. This is the established pattern. Mermaid should follow the same approach for consistency.

**Change**: Use `group: 'inline', inline: true` with CSS `display: block` instead of `group: 'block'`.

---

### Major Concern #2: Missing Input Rule

**Feedback**: Clarify whether an input rule is needed for mermaid.

**Decision**: **ACCEPT** (clarification)

**Rationale**: The reviewer is correct that no input rule is needed. The commonmark preset already handles fenced code block syntax (```) - users type normal code blocks. Our remark plugin intercepts these AFTER parsing. I will add explicit clarification that input rules are intentionally omitted.

---

### Major Concern #3: Test Mocking Strategy

**Feedback**: Define the mocking strategy for mermaid.js in tests.

**Decision**: **ACCEPT**

**Rationale**: Good point. Tests need a clear mocking strategy. I will add this to the Testing Strategy section:

1. **mermaidRenderer.test.ts**: Mock the `mermaid` package import
2. **MermaidDiagramView.test.tsx**: Mock `mermaidRenderer.ts` module
3. Create `__mocks__/mermaidRenderer.ts` for consistent component test mocking

---

## Simplification Opportunities

### Simplification #1: Remove `identity` from Node Attrs

**Decision**: **ACCEPT**

Already addressed in Critical Issue #2 above.

---

### Simplification #2: Phases 2 and 3 Can Be Parallelized

**Feedback**: Node schema and renderer service are independent.

**Decision**: **ACCEPT** (partial)

**Rationale**: Technically true, but I keep them as conceptually sequential phases for clearer documentation. The implementer can parallelize if desired. I will add a note that these phases have no blocking dependency.

---

### Simplification #3: Defer Toggle UI for True 80/20

**Feedback**: Ship view-only rendering first, add toggle later.

**Decision**: **REJECT**

**Rationale**: This changes the requirements significantly. The user explicitly asked for editing capability ("Support editing the mermaid source"). View-only rendering would be a 60/40 solution, not 80/20. The toggle is the critical interaction that makes this WYSIWYG rather than just a viewer. Rejecting to maintain requirement alignment.

However, I acknowledge this is a human decision point. I will flag it clearly in the Open Questions section.

---

## Minor Suggestions

### Minor #1: CSS File Naming

**Feedback**: Consider `mermaidDiagram.css` to match `standardTransclusion.css`.

**Decision**: **ACCEPT**

**Rationale**: Consistency matters. Changed from `mermaid.css` to `mermaidDiagram.css`.

---

### Minor #2: Error Message Content

**Feedback**: Define what error messages to show; mermaid errors can be cryptic.

**Decision**: **ACCEPT** (partial)

**Rationale**: Good point for UX. I will add guidance to parse common mermaid errors, but full error message beautification is Phase 6 polish work, not MVP.

---

### Minor #3: Theme Synchronization

**Feedback**: Consider reading from CSS variables for light/dark mode.

**Decision**: **DEFER**

**Rationale**: Out of scope for MVP. The editor currently uses Nord theme without dark mode toggle. This can be addressed when theme switching is added to the editor. Added to future considerations.

---

### Minor #4: Debounce Timing

**Feedback**: Suggest 300ms as default debounce.

**Decision**: **ACCEPT**

**Rationale**: 300ms is a reasonable default. Added to technical considerations.

---

### Minor #5: SVG Sanitization

**Feedback**: Document reliance on mermaid's internal DOMPurify.

**Decision**: **ACCEPT**

**Rationale**: Good security documentation practice. Added explicit note.

---

## Questions for Clarification (from reviewer)

### Q1: StandardTransclusionView.tsx Reference

**Feedback**: Is this the correct reference? The component has async content loading that won't apply to mermaid.

**Response**: The reference is appropriate for the **structure** (React NodeView, error boundary pattern), not the async content loading. Mermaid has its own async pattern (rendering). I will clarify this in the plan.

---

### Q2: Mermaid Click Interactions

**Feedback**: Should mermaid diagrams support click interactions (e.g., clicking nodes)?

**Response**: Out of scope for MVP. Mermaid supports `securityLevel: 'loose'` for click handlers but this introduces security risks. We use `strict` mode. Can be reconsidered if users request it.

---

### Q3: Identity Persistence Expectation

**Feedback**: Is there an expectation for diagram identity persistence across sessions?

**Response**: No. Ephemeral IDs are sufficient. Added to plan.

---

## Summary of Plan Changes

1. **Clarified** remark transformation visits `code` nodes (not `text` nodes)
2. **Removed** `identity` from node attrs; use ephemeral ID in component
3. **Changed** node schema to `group: 'inline', inline: true` with CSS block display
4. **Added** explicit note that input rules are intentionally omitted
5. **Added** test mocking strategy
6. **Added** note that Phases 2 & 3 can be parallelized
7. **Renamed** `mermaid.css` to `mermaidDiagram.css`
8. **Added** 300ms debounce recommendation
9. **Added** security note about mermaid's DOMPurify
10. **Clarified** StandardTransclusionView reference is for structure, not async loading
11. **Added** future consideration for theme synchronization

---

## Status

**The plan is ready for approval.**

All critical and major issues have been addressed. The plan now accurately reflects the implementation approach and follows codebase patterns.
