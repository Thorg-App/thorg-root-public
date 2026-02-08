# Phase 4: Standard Transclusion - Plan Review

**Reviewer**: Plan Reviewer Agent
**Date**: 2026-01-22
**Plan**: `.ai_out/wiki-link/phase-4-plan.md`
**High-Level Design**: `plan/wiki-link/wiki-link-high-level-plan.md`

---

## Executive Summary

The Phase 4 plan is well-structured and aligns closely with the high-level design. The implementation approach is sound: separating loop detection into a pure function, extending WikiLinkContext for path inheritance, and using nested Milkdown with `editable: false` for read-only transcluded content. However, there are a few technical issues that need attention before implementation, particularly around the context extension approach and state machine completeness.

**Recommendation**: APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### 1. Context Extension Pattern May Not Work as Designed

**Issue**: The plan proposes adding `inheritedAncestorPath` prop to `WikiLinkContextProvider`, but the code example in Phase 4.3 shows:

```typescript
<WikiLinkContextProvider
  resolver={parentContext.resolver}
  currentNoteId={noteId}  // This will be appended to ancestorPath
  onWikiLinkClick={parentContext.onWikiLinkClick}
>
```

This does NOT pass `inheritedAncestorPath`, so the nested context would create `ancestorPath: [noteId]` (just the current note), not `[...parentPath, noteId]`.

**Impact**: Loop detection would fail for nested transclusions because each nested editor would only see its immediate note ID, not the full ancestor chain.

**Recommendation**: The `NestedMilkdownEditor` example needs to explicitly pass `inheritedAncestorPath`:

```typescript
<WikiLinkContextProvider
  resolver={parentContext.resolver}
  currentNoteId={noteId}
  inheritedAncestorPath={parentContext.ancestorPath}  // REQUIRED
  onWikiLinkClick={parentContext.onWikiLinkClick}
>
```

---

### 2. State Machine Missing State Transition for Loop Detection Timing

**Issue**: The state machine shows:
```
'loading' -> 'loopDetected'  when noteId in ancestorPath (checked first)
```

But the component needs the note's ID to check for loops, and the ID comes from `getMetadataForWikiLink()` (async). This creates a chicken-and-egg problem:

1. We need the note ID to check for loops
2. We get the note ID from metadata resolution
3. But the plan says to check loops "before fetch"

**Impact**: Implementation confusion - when exactly does loop detection happen?

**Recommendation**: Clarify the sequence:

```
Initial state: 'loading'
1. Fetch metadata (getMetadataForWikiLink) -> get noteId
2. Check if noteId in ancestorPath
   - If loop detected: transition to 'loopDetected', STOP (no content fetch)
   - If no loop: proceed to content fetch
3. Fetch content (getContent)
   - Success: 'resolved'
   - Null: 'notFound'
   - Error: 'error'
```

The loop check happens AFTER metadata fetch but BEFORE content fetch.

---

### 3. Alias Fallback Chain Inconsistent with WikiLinkView

**Issue**: Plan states header shows "alias > resolved title > target" but doesn't explicitly define what "resolved title" means for transclusion. Is it from metadata or from the alias parameter?

Looking at `WikiLinkView.tsx`:
```typescript
const displayText = alias || metadata?.title || target;
```

The transclusion header should follow the same pattern, but the plan's Q4 recommendation "(c) - alias > resolved title > target" needs to specify this is `metadata.title`.

**Impact**: Minor - potential inconsistency in display text handling.

**Recommendation**: Explicitly reference the same pattern as WikiLinkView in the plan.

---

## Simplification Opportunities (PARETO)

### 1. Parallel vs Sequential Fetch - Complexity vs Benefit

**Current**: Plan recommends `Promise.all()` for parallel fetch of metadata and content.

**Consideration**: Sequential fetch (metadata first, then content) is simpler and allows loop detection to abort early before content fetch. The performance difference is likely negligible since:
- Metadata is typically small and fast (~10-30ms)
- If there's a loop, we avoid the content fetch entirely

**Suggestion**: Start with sequential fetch. Parallel is premature optimization. Can add later if performance data shows need.

### 2. NestedMilkdownEditor Could Be Simpler

The plan creates a dedicated `NestedMilkdownEditor.tsx` component. Consider whether this is necessary or if the nested editor logic could live directly in `StandardTransclusionView.tsx`.

**Counter-argument**: Separate component improves testability and readability. Keep as planned.

---

## Minor Suggestions

### 1. Test File Naming Convention

**Issue**: Plan shows `StandardTransclusionView.test.tsx` but earlier phases used collocated tests like `remarkWikiLink.test.ts` (without `__tests__/` directory). Ensure consistency.

**Recommendation**: Confirm test files are collocated alongside source files, not in a separate `__tests__/` folder.

### 2. Error Boundary Mention

**Issue**: Plan mentions "Consider wrapping NestedMilkdownEditor in React ErrorBoundary" but doesn't commit to it.

**Recommendation**: Make this a definite requirement. Nested Milkdown rendering can fail in various ways, and an unhandled error would crash the entire editor.

### 3. Input Rule Priority

**Issue**: Phase 4.7 marks input rule as "Optional" and "lower priority". For V1, users primarily input transclusion by typing - not parsing existing markdown.

**Recommendation**: Elevate input rule to Phase 4.6 or ensure it's included. Without it, users can't type `![[note]]` to create transclusions - they'd need to paste markdown.

**Update**: Re-reading the acceptance criteria, this IS covered: "Inline context `text ![[note]] more` breaks into three parts (V1)". The remark plugin handles parsing, and users typing will trigger that. Input rule is indeed optional enhancement.

### 4. CSS Class for Loop Detection

**Issue**: Plan references `.standardTransclusion.loopDetected` but CSS section shows this as state modifier. The loop message styling should include visual indicator (e.g., different border color).

**Recommendation**: Add explicit CSS variable usage:
```css
.standardTransclusion.loopDetected {
  border-color: var(--thorg-editor-error-color);
}
```

### 5. Escaped Transclusion (`\![[note]]`)

**Issue**: Q1 recommends treating `\![[note]]` as escaped text, but implementation details not specified.

**Recommendation**: Add test case and implementation note that the regex should check for preceding backslash and skip those matches. Same pattern as wiki-link escaping.

---

## Strengths

1. **Excellent separation of concerns**: Loop detection as pure function (`detectLoop.ts`) is exactly right for testability.

2. **Clear state machine**: The loading/loopDetected/resolved/notFound/error states are well-defined and match the WikiLinkView pattern established in Phase 3.

3. **Good risk assessment**: Performance concerns with nested Milkdown, CSS conflicts, and read-only enforcement are all identified.

4. **Proper scoping**: V1 block-only rendering is correct 80/20 decision. True inline rendering deferred to V2.

5. **Implementation order is logical**: Starting with pure functions (loopDetection) before complex components (StandardTransclusionView) enables incremental testing.

6. **DevWikiResolver already has test data**: `loop-test-a`, `loop-test-b`, `self-reference`, `deep-nest` notes are pre-defined for transclusion testing.

7. **Aligns with high-level design**: All key decisions (nested Milkdown, path-based loop detection, read-only via `editable: false`) match the approved design.

---

## Alignment Check

| High-Level Requirement | Plan Coverage | Status |
|------------------------|---------------|--------|
| `![[note]]` syntax | remarkStandardTransclusion | OK |
| Block rendering | standardTransclusionNode (group: 'block') | OK |
| Nested Milkdown | NestedMilkdownEditor.tsx | OK |
| Read-only via `editable: false` | editorViewOptionsCtx | OK |
| Path-based loop detection | detectLoop() + WikiLinkContext | OK |
| Title header (clickable) | StandardTransclusionView header | OK |
| Inline context breaks to block | V1 behavior documented | OK |
| CSS classes | standardTransclusion.css | OK |

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Fix context extension example** (Major Concern #1): Update the code example in Phase 4.3 to explicitly pass `inheritedAncestorPath`.

2. **Clarify loop detection timing** (Major Concern #2): Update state machine to show loop check happens after metadata fetch, before content fetch.

3. **Add Error Boundary requirement**: Make wrapping NestedMilkdownEditor in ErrorBoundary a definite requirement, not a "consider".

### Optional Improvements

- Consider sequential fetch (metadata -> content) over parallel for simplicity
- Add explicit CSS for loop detection state
- Document escaped transclusion handling

---

## Appendix: Files Reviewed

- `.ai_out/wiki-link/phase-4-plan.md` - Main plan
- `plan/wiki-link/wiki-link-high-level-plan.md` - High-level design
- `plan/wiki-link/tasks/todo/4_standard-transclusion.md` - Task definition
- `src/context/WikiLinkContext.tsx` - Current implementation
- `src/components/ThorgMarkdownEditor.tsx` - Integration target
- `src/plugins/wiki-link/WikiLinkView.tsx` - Existing async NodeView pattern
- `src/dev/DevWikiResolver.ts` - Test data for transclusion
- `src/styling/editor-variables.css` - CSS variables
