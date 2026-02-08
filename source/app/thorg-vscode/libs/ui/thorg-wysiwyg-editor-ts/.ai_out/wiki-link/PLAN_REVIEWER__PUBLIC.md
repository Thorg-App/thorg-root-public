# Plan Review: Phase 3 - NodeView with Async Resolution

## Executive Summary

The plan is well-structured and comprehensive, covering all acceptance criteria with appropriate technical detail. The architecture follows established patterns from the high-level design and correctly leverages `@prosemirror-adapter/react` for NodeView integration. However, there are concerns about component over-engineering (4 separate state components) and missing clarity on the `WikiLinkConfig` interface which is referenced but not fully defined in existing types.

**Verdict: APPROVED WITH MINOR REVISIONS**

---

## Critical Issues (BLOCKERS)

None identified. The plan is technically sound and complete.

---

## Major Concerns

### 1. Over-engineered State Components - Violates KISS/80/20

**Concern:** The plan proposes 4 separate React components for state rendering:
- `WikiLinkLoading.tsx`
- `WikiLinkResolved.tsx`
- `WikiLinkBroken.tsx`
- `WikiLinkError.tsx`

**Why:** This creates 4 files with nearly identical structure (a `<span>` with a class and text). Given the ~30ms typical resolution time, most users will rarely see loading/error states. The 80/20 principle suggests simpler is better.

**Suggestion:** Consolidate into a single `WikiLinkView` component with inline conditional rendering:

```typescript
// Single component with conditional rendering
function WikiLinkView() {
  // ... state logic ...

  const stateClass = state; // 'loading' | 'resolved' | 'broken' | 'error'
  const displayText = alias || metadata?.title || target;

  return (
    <span
      className={`wikiLink ${stateClass}`}
      onClick={handleClick}
      contentEditable={false}
    >
      {displayText}
      {state === 'broken' && ' (create)'}
    </span>
  );
}
```

This is ~80% less code, 4 fewer files, same functionality. Extract to separate components only if they grow complex (which is unlikely for simple styled spans).

**Impact:** Reduced file count, simpler maintenance, aligns with KISS principle.

### 2. Missing `WikiLinkConfig` Interface Definition

**Concern:** The plan references `WikiLinkConfig` interface but it's not defined in `src/types/wiki-link.ts`. The plan mentions:
```typescript
const DEFAULT_CONFIG: WikiLinkConfig = {
  aliasPosition: 'afterTarget',
};
```

**Why:** The high-level plan shows `WikiLinkConfig` with `aliasPosition: 'afterTarget' | 'beforeTarget'`, but this type doesn't exist in the codebase yet. Phase 5 is "Alias configuration" so adding it now may be premature.

**Suggestion:** Two options:
1. **Defer `WikiLinkConfig`**: Remove config from Phase 3 scope entirely (it's not in acceptance criteria). Add it in Phase 5.
2. **Add minimal type now**: If needed for future-proofing, add minimal interface but don't use it in Phase 3 logic.

Recommend Option 1 - simpler, follows phased approach.

### 3. Unclear Conditional Plugin Loading Strategy

**Concern:** The plan states:
> "Plugin conditionally loaded when resolver provided"

But the current implementation always loads `wikiLinkPlugin`:
```typescript
// ThorgMarkdownEditor.tsx line 87
.use(wikiLinkPlugin)
```

**Why:** The plan's architecture shows conditional loading but doesn't specify HOW. Section 4.5 shows `createWikiLinkView(nodeViewFactory)` being called conditionally based on resolver, but the underlying `wikiLinkPlugin` (remark + node + inputRule) must still load for markdown parsing to work.

**Suggestion:** Clarify the distinction:
- `wikiLinkPlugin` (parsing/schema) - ALWAYS loaded (static wiki-link rendering)
- `wikiLinkView` (React NodeView) - Conditionally loaded when resolver provided

The plan seems to imply this in Section 4.5 but could be clearer. The phrase "Plugin conditionally loaded when resolver provided" is misleading.

---

## Simplification Opportunities (PARETO)

### 1. State Components -> Single Component

**Current:** 4 separate component files + barrel export
**Simpler:** 1 component with conditional CSS class
**Value:** 80% less code, no abstraction overhead, same UX

### 2. Remove Phase 3.4 as Separate Phase

**Current:** "Phase 3.4: CSS State Styling" as its own sub-phase
**Simpler:** Include CSS changes in Phase 3.3 alongside component work
**Value:** Reduces artificial phase boundaries, CSS is minimal (~10 lines)

### 3. Skip `WikiLinkConfig` Until Phase 5

**Current:** Plan adds `WikiLinkConfig` to context and props
**Simpler:** Defer to Phase 5 (alias configuration phase)
**Value:** Reduces Phase 3 scope, follows existing phase structure

---

## Minor Suggestions

### 1. Test Strategy Enhancement

The test strategy is good but could benefit from:
- **Error boundary test**: Verify component doesn't crash on unexpected errors
- **Re-resolution test**: Explicitly test that changing `target` triggers re-resolution

### 2. Clarify "(create)" Indicator Placement

The plan mentions `WikiLinkBroken` shows "(create)" indicator but doesn't specify:
- Is it rendered as `[[target]] (create)` or just `target (create)`?
- What's the exact text format?

Suggest: `{displayText} (create)` format, matching Obsidian convention.

### 3. Click Handler in Static Fallback

The plan states:
> "Static fallback behavior: Click still triggers `onWikiLinkClick`"

Clarify: When no resolver is provided, `onWikiLinkClick` may also be undefined. Ensure the click handler guards against undefined callback.

### 4. Naming Consistency

Minor: `wikiLinkView.ts` (lowercase) vs `WikiLinkView.tsx` (PascalCase). Suggest both use PascalCase for consistency: `WikiLinkView.ts` for the `$view` registration.

---

## Strengths

1. **Comprehensive Data Flow Diagrams**: The ASCII diagrams clearly illustrate component hierarchy, context flow, and state machine transitions.

2. **Correct Milkdown/$view Integration**: The plan correctly identifies that `useNodeViewFactory` must be called inside a component wrapped by `MilkdownProvider`, and proposes the right approach (Option A - create view inside MilkdownEditorCore).

3. **Proper Async Cleanup Pattern**: The `let cancelled = false` pattern in useEffect is correct for preventing state updates after unmount.

4. **Clear Acceptance Criteria Mapping**: Section 7 directly maps to task requirements with checkboxes.

5. **Thoughtful Technical Considerations**: Section 8 addresses real concerns (useNodeViewFactory integration, async timing, memory leaks, re-resolution, error boundaries) with reasoned decisions.

6. **Implementation Order**: The 7-phase breakdown enables incremental verification and reduces risk.

7. **Notes for Implementor**: Practical guidance on click handler removal, static fallback, CSS naming convention - reduces ambiguity.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

---

## Convergence Signal

**Ready to proceed with implementation** after addressing:

1. **Required**: Clarify state components approach - recommend consolidating into single `WikiLinkView` component
2. **Required**: Clarify conditional plugin loading vs conditional view loading
3. **Optional**: Defer `WikiLinkConfig` to Phase 5 (reduces scope, follows existing phase structure)

The plan is fundamentally sound. The revisions are simplifications that reduce complexity without changing functionality. Once the above clarifications are made, implementation can proceed.

---

## Files Reviewed

| File | Path |
|------|------|
| Plan | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/.ai_out/wiki-link/PLANNER__PUBLIC.md` |
| Task | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/plan/wiki-link/tasks/todo/3_nodeview-async-resolution.md` |
| High-level | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/plan/wiki-link/wiki-link-high-level-plan.md` |
| wikiLinkNode | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLinkNode.ts` |
| ThorgMarkdownEditor | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx` |
| DevBootstrapApp | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/dev/DevBootstrapApp.tsx` |
| DevWikiResolver | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/dev/DevWikiResolver.ts` |
| wiki-link index | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/index.ts` |
| wiki-link types | `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/types/wiki-link.ts` |
