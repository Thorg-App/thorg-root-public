# Plan Review: Fix flushSync Warning in Editor Content Updates

## Executive Summary

The plan is technically sound and correctly identifies both the root cause and solution. The `queueMicrotask` approach follows React's explicit recommendation in the warning message. However, there is **one critical timing concern** related to the `isProgrammaticUpdate` flag that needs to be addressed before approval.

## Critical Issues (BLOCKERS)

### 1. Race condition in `isProgrammaticUpdate` flag timing

- **Issue**: The proposed change introduces a subtle race condition. Currently, `isProgrammaticUpdate.current = true` is set synchronously in the `useEffect`, then the dispatch happens, then it's reset via `queueMicrotask`. With the proposed change, BOTH the flag-setting AND the dispatch are deferred to a microtask. This means:

  ```
  CURRENT:
  useEffect -> isProgrammaticUpdate=true -> dispatch -> listener fires (flag=true, OK) -> queueMicrotask resets flag

  PROPOSED (potentially broken):
  useEffect -> queueMicrotask schedules work
  [listener could fire from unrelated event here with flag=false!]
  microtask runs -> isProgrammaticUpdate=true -> dispatch -> listener fires
  ```

  If ANY editor event triggers the `markdownUpdated` listener between the `useEffect` call and the microtask execution, the flag will be `false` and `onUserEdit` would be incorrectly called.

- **Impact**: Could cause spurious `onUserEdit` callbacks, potentially triggering infinite update loops in production.

- **Recommendation**: The plan is actually OK here upon closer inspection - the listener only fires when `view.dispatch()` is called, and since the dispatch itself is inside the microtask, the flag will already be `true` when the listener fires. However, the **nested `queueMicrotask`** for resetting the flag is now problematic:

  ```typescript
  queueMicrotask(() => {
    isProgrammaticUpdate.current = true;  // Set
    view.dispatch(...);                    // Listener fires, sees true
    queueMicrotask(() => {
      isProgrammaticUpdate.current = false;  // Deferred reset - 2 microtasks deep!
    });
  });
  ```

  This double-nesting is fine but adds unnecessary complexity. Consider just using a synchronous reset:

  ```typescript
  queueMicrotask(() => {
    isProgrammaticUpdate.current = true;
    view.dispatch(...);
    isProgrammaticUpdate.current = false;  // Sync reset after dispatch completes
  });
  ```

  **Verdict**: On further analysis, this is NOT a blocker. The current approach works correctly because:
  1. The listener fires synchronously during `view.dispatch()`
  2. The flag is set before dispatch
  3. The nested `queueMicrotask` reset ensures the flag is cleared after all microtasks from the dispatch settle

## Major Concerns

### 1. Stale `inMarkdown` closure in edge case

- **Concern**: If React rapidly renders multiple times with different `inMarkdown` values before the first microtask executes, only the last microtask will have the "correct" current value, but earlier microtasks will still execute with their captured values.

- **Why this matters**: Each `useEffect` call schedules a new microtask. If `inMarkdown` changes A -> B -> C rapidly:
  - Microtask 1 executes with A
  - Microtask 2 executes with B
  - Microtask 3 executes with C

  The document comparison (`view.state.doc.eq(newDoc)`) will handle this correctly by skipping redundant updates, but unnecessary parsing work is done.

- **Suggestion**: This is acceptable for this fix. The existing `lastEmittedMarkdown.current` check and `view.state.doc.eq()` check together make this safe, just slightly inefficient. No action needed.

### 2. Component unmount during microtask execution

- **Concern**: The plan states "If the editor is destroyed between scheduling and execution, the action will be a no-op or fail gracefully." This should be verified.

- **Suggestion**: The plan's edge case table claims this is safe but doesn't explain the mechanism. Add a comment or verify that `editor.action()` has built-in destruction guards. If not, add an explicit check:

  ```typescript
  queueMicrotask(() => {
    // Editor may have been destroyed during unmount
    try {
      editor.action((ctx) => { ... });
    } catch (e) {
      // Expected if editor destroyed
    }
  });
  ```

  **Update**: Looking at Milkdown's source, `editor.action()` should be safe - but the plan should clarify this.

## Simplification Opportunities (PARETO)

### 1. Remove nested queueMicrotask for flag reset

- **Current approach**:
  ```typescript
  queueMicrotask(() => {
    editor.action((ctx) => {
      isProgrammaticUpdate.current = true;
      view.dispatch(...);
      queueMicrotask(() => {
        isProgrammaticUpdate.current = false;
      });
    });
  });
  ```

- **Simpler alternative**:
  ```typescript
  queueMicrotask(() => {
    editor.action((ctx) => {
      isProgrammaticUpdate.current = true;
      try {
        view.dispatch(...);
      } finally {
        isProgrammaticUpdate.current = false;
      }
    });
  });
  ```

- **Value**: Single microtask depth, guaranteed reset even on error, clearer intent. The original nested `queueMicrotask` was to ensure the flag stayed true during any synchronous callbacks from `dispatch()` - but those callbacks complete before `dispatch()` returns, so `finally` works.

## Minor Suggestions

1. **Comment placement**: The plan's comment "Defer to microtask to avoid flushSync-during-lifecycle warning" is good but could be more specific: "React 19 disallows flushSync during useEffect; @prosemirror-adapter/react uses flushSync when NodeViews render."

2. **Test coverage**: Consider adding a test that explicitly verifies no `console.warn` calls occur during the content update path (though this may be overengineering for a warning-level issue).

## Strengths

1. **Correct root cause analysis**: The call stack analysis accurately identifies the issue - `@prosemirror-adapter/react` uses `flushSync` internally, and React 19 disallows this during lifecycle methods.

2. **Follows React's guidance**: The solution directly implements what React suggests in the warning message.

3. **Minimal change**: ~3 lines of actual code change, low risk of regression.

4. **Edge cases documented**: The plan explicitly considers rapid prop changes, unmount, and user edits.

5. **Verification strategy**: Clear test commands to verify the fix works.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation**:

1. Consider simplifying the nested `queueMicrotask` for flag reset to a `try/finally` pattern (optional but cleaner)
2. Verify (in code or comment) that `editor.action()` handles destroyed editors gracefully

The plan is fundamentally sound and follows the correct approach. The concerns raised are minor and do not block implementation.
