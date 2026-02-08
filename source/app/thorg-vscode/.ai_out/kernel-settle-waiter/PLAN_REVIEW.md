# Plan Review: WaiterForKernelToSettle

## Executive Summary

The plan is well-structured and follows existing codebase patterns. The interface design is clean, and the location choices are correct. However, there is one **critical architectural issue**: the VSCode implementation depends on `ThorgServerClient`, but the interface is in `thorg-core-shared-ts` which will need a webview implementation later that **cannot directly depend on ThorgServerClient** in the same way. The testing strategy is underdeveloped.

## Critical Issues (BLOCKERS)

### 1. VSCode Implementation Has Wrong Dependency Structure
- **Issue:** The plan places `ThorgServerClient` as a constructor dependency of `WaiterForKernelToSettleVSC`. However, the interface in `thorg-core-shared-ts` is meant to be implemented by both VSCode and webview. The webview cannot directly call `ThorgServerClient.awaitSettled()` - it would need to communicate via messages.
- **Impact:** The abstraction leaks implementation details. The VSCode impl works, but it's not truly platform-agnostic design.
- **Recommendation:** The interface is fine as-is. But clarify in the plan that the VSCode implementation is the *only* one that directly calls `awaitSettled()`. Webview implementations would have different internal mechanisms (message passing). The interface correctly abstracts over this - no code change needed, just documentation clarity.

**Verdict: NOT A BLOCKER** - On reflection, the interface design *is* correct. Different implementations can have different internal mechanisms. The interface just promises "wait for settle with progress" - how each platform achieves that is an implementation detail.

## Major Concerns

### 1. Data Duplication with Existing API Types
- **Concern:** The plan creates `WaitForKernelSettledRequest` with `{ message: string, timeoutMillis: number }`, but `AwaitSettledApiRequest` already has `{ timeoutMillis: number }`. The `message` is the only addition.
- **Why:** This is minor DRY violation, but acceptable since `WaitForKernelSettledRequest` is a UI-layer concern (includes message to display), while `AwaitSettledApiRequest` is API-layer.
- **Suggestion:** Keep as-is. The separation is appropriate - UI request vs API request are different abstractions.

### 2. Testing Strategy is Weak
- **Concern:** Plan admits "testing via `vscode.window.withProgress` is challenging" and suggests either integration tests or mocking without concrete approach.
- **Why:** The core logic (handling settled/timeout/error outcomes, showing error messages) needs testing. The VSCode API interaction is the secondary concern.
- **Suggestion:**
  - Extract the **logic** into a pure function that takes the API response and returns the result + side effects (what to notify). This can be unit tested easily.
  - The VSCode wrapper just calls `withProgress` and delegates to this logic.
  - Example refactoring:
    ```typescript
    // Pure logic - easily testable
    function processSettleResult(
      response: AwaitSettledApiResponse
    ): { outcome: KernelSettleOutcome; errorMessage?: string; shouldNotifyUser: boolean }

    // VSCode wrapper - integration test only
    class WaiterForKernelToSettleVSC {
      // calls processSettleResult internally
    }
    ```

### 3. Error Message is Generic
- **Concern:** The error message `'Operation timed out while waiting for kernel to settle'` does not include the original `request.message` context.
- **Why:** User won't know what operation timed out.
- **Suggestion:** Include context: `\`${request.message} - timed out while waiting for completion\`` or similar.

## Simplification Opportunities (PARETO)

### 1. Consider Reusing AsgardProgressExecutor
- **Current:** Creates new `WaiterForKernelToSettle` interface.
- **Alternative:** Could use existing `AsgardProgressExecutor.execute()` with a fixed operation.
  ```typescript
  // Instead of new abstraction
  progressExecutor.execute(async (progress) => {
    return serverClient.awaitSettled({ timeoutMillis });
  }, { title: message, cancellable: false });
  ```
- **Value:** Reuses existing progress infrastructure, zero new interfaces.
- **Counter-argument:** The plan correctly identifies this adds complexity for callers (they need to compose). The dedicated `WaiterForKernelToSettle` is simpler at call sites.
- **Verdict:** Keep the plan as-is. The dedicated abstraction is justified for a common operation.

### 2. Enum vs String Literal Union
- **Current:** `enum KernelSettleOutcome { SETTLED, TIMED_OUT, ERROR }`
- **Alternative:** String literal union `type KernelSettleOutcome = 'SETTLED' | 'TIMED_OUT' | 'ERROR'`
- **Value:** Avoids TypeScript enum complexity, better tree-shaking.
- **Verdict:** Minor preference, not blocking. Either works.

## Minor Suggestions

1. **Add example usage in TSDoc** - The plan mentions "Consider adding" but should commit to it. A quick example helps future implementers.

2. **Consider `warningMessage` instead of `errorMessage`** for timeout - Timeout is expected behavior, not an error. The outcome enum distinguishes them, but the field name could be clearer as `failureMessage`.

3. **Export organization** - Plan correctly identifies barrel file updates. Ensure `index.ts` exports follow alphabetical ordering convention if that's the codebase pattern.

## Strengths

1. **Follows existing patterns precisely** - Location (`userIO/outputToUser/`), naming (`WaiterForKernelToSettleVSC`), and structure (`data/` subdirectory) all match established patterns in `AsgardProgressReporter`.

2. **Result type over exceptions** - Correct choice. Timeout is expected, not exceptional. Callers can handle each outcome explicitly.

3. **No cancellation** - Correctly implements requirement. `cancellable: false` in VSCode progress is the right approach.

4. **Dependencies are correct** - `ThorgServerClient`, `UserNotifierL0`, `OutFactory` are all available in `thorg-core-shared-ts` and appropriate for the implementation.

5. **File structure is clean** - Separate files for data types, interface, implementation. Good separation of concerns.

6. **Error handling strategy is comprehensive** - Covers settled, timeout, and exception cases with appropriate actions for each.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions (Non-Blocking)

1. **Strengthen testing strategy** - Either:
   - Extract testable pure logic from VSCode implementation, OR
   - Commit to a specific VSCode integration test approach

2. **Include operation context in error message** - User should know what operation timed out.

### Recommended (Optional)

1. Add example usage to interface TSDoc
2. Consider string literal union instead of enum (minor)

---

**Summary:** The plan is solid and follows codebase conventions well. The architecture is appropriate for the requirements. Main feedback is around testing strategy and error message usability. Approve to proceed with minor improvements.
