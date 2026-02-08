# Plan Review: Client Infrastructure for Markdown Editor Sync

## Executive Summary

This plan is well-structured and follows existing codebase patterns closely. The phased approach, clear separation of concerns, and commitment to using Kotlin types from `@thorg/kotlin-core-shared` align with project principles. Minor adjustments recommended around type aliasing and the testing strategy for server-dependent integration tests.

**Recommendation:** APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

None identified.

---

## Major Concerns

### 1. Type Re-export May Be Problematic

**Concern:** Phase 4 proposes re-exporting Kotlin types from the interface file:
```typescript
// Re-export Kotlin types for consumers
export type { MarkdownEditorChange, MarkdownEditorChangeApiResponse };
```

**Why:** The existing pattern in `ThorgSSEClient.ts` exports `NoteInFocusSseEvent` directly. However, looking at the actual import, it uses:
```typescript
type NoteInFocusSseEvent = com.thorg.core.shared.sse.NoteInFocusSseEvent;
export type { NoteInFocusSseEvent };
```

This creates a type alias that is then exported. The plan shows this pattern for the SSE event but the interface file snippet shows direct re-export. Need to ensure consistent pattern.

**Recommendation:** Use the same pattern as `ThorgSSEClient.ts` - create type aliases first, then export them. This is already shown correctly for `MarkdownContentChangedSseEvent` but should be verified for `MarkdownEditorChange` and `MarkdownEditorChangeApiResponse`.

### 2. Integration Test Skip Strategy

**Concern:** The plan states integration tests "should be marked as skipped with a clear TODO comment" if the server endpoints are not ready.

**Why:** Per deep memory `in_tests__fail_hard_never_mask.md`, tests must fail explicitly when dependencies are missing. Only entire test class enable/disable based on environment is allowed, NOT individual test skipping.

**Recommendation:** If server endpoints are not ready:
- Either delay creating these integration tests until server is ready
- Or create a test file that is completely disabled via environment check at the class/file level
- Do NOT use individual `it.skip()` patterns

---

## Simplification Opportunities (PARETO)

### 1. Consider Deferring EXT_HOST Stream Until Actually Needed

**Current:** Phase 3 adds `EXT_HOST` SSE stream path and `connectToExtHostStream()` method.

**Alternative:** Since this task is "NO view wiring - just client infrastructure", the webview-side SSE listener (`connectToMainWebviewStream`) already exists. The EXT_HOST stream is only needed when the extension host logic is wired up.

**Value:** Could defer Phase 3 to a later task, reducing scope. However, since the plan explicitly mentions both directions and it follows the existing pattern, this is a minor optimization.

**Verdict:** Keep as-is - the overhead is minimal and having the infrastructure ready is reasonable.

### 2. SseStreamId Type is Handwritten

**Current:** Plan updates `SseStreamId` in `SseTriggerTestEventRequest.ts` with:
```typescript
export type SseStreamId = 'ThorgMainWebview' | 'ThorgExtHost';
```

**Concern:** This is a handwritten type that mirrors Kotlin's `SseStreamId` enum but is not validated at test-time like `SseEventTypeValues`.

**Suggestion:** Consider adding a test that validates these values match the Kotlin enum, similar to `SseEventTypeValues.test.ts`. Low priority since this is only used for testing, but would catch drift.

---

## Minor Suggestions

### 1. Document Why Two Endpoints Exist

The plan explains the two endpoints but could benefit from a brief inline comment in the implementation explaining the design rationale (server writes disk only for webview changes, VSCode already writes for native changes). This is in the guide but a one-liner in the code would help future maintainers.

### 2. Phase Dependency Diagram

The plan has good textual dependencies ("Dependencies: Phase N") but a simple dependency graph would make parallel execution opportunities clearer:

```
Phase 1 -----> Phase 2 -----> Phase 3
                                |
Phase 4 -----> Phase 5 -----> Phase 6
                                |
                              Done
```

Phases 1-3 and Phases 4-5 can run in parallel.

### 3. Export Pattern in index.ts

**Current plan (Phase 4):**
```typescript
export { MarkdownEditorThorgServerClient, MarkdownEditorChange, MarkdownEditorChangeApiResponse } from './MarkdownEditorThorgServerClient';
```

**Existing pattern:**
The SSE client exports are more structured:
```typescript
// SSE Client
export {
  ThorgSSEClient,
  SseEventHandlers,
  // ...
} from './ThorgSSEClient';
```

**Suggestion:** Consider grouping with a comment like `// Markdown Editor Client` for consistency.

---

## Strengths

1. **Follows Existing Patterns:** The sub-client pattern (`VaultThorgServerClient` -> `VaultThorgServerClientImpl`) is followed exactly. Same for SSE event wiring.

2. **Uses Kotlin Types:** All API types come from `@thorg/kotlin-core-shared` as required. No TypeScript re-definitions of data structures.

3. **Clear Phase Breakdown:** Each phase has a single responsibility with clear verification criteria.

4. **Test Synchronization:** Adding `MARKDOWN_CONTENT_CHANGED` to `SseEventTypeValues.test.ts` ensures TypeScript stays in sync with Kotlin.

5. **Proper Layer Placement:**
   - Interface in `thorg-core-shared-ts` (browser-safe)
   - Integration tests in `thorg-core-ts` (Node-dependent)
   - All paths follow project structure

6. **Good Documentation:** The plan includes data flow diagrams, component diagrams, and acceptance criteria.

7. **No Over-Engineering:** The implementation is straightforward HTTP calls following the existing L0 client pattern. No unnecessary abstractions.

---

## Questions for Clarification

1. **Server Readiness:** Is the Kotlin server already deployed with these endpoints? This affects the integration test approach.

2. **Kotlin Types Availability:** Are `MarkdownEditorChange`, `MarkdownEditorChangeApiResponse`, and `MarkdownContentChangedSseEvent` already available in `@thorg/kotlin-core-shared`? The plan assumes they exist in the package path `com.thorg.core.shared.vsc.*` and `com.thorg.core.shared.sse.*`.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Integration Test Strategy:** Clarify the test approach based on server readiness. Either:
   - Delay integration tests until server is ready, OR
   - Use class-level environment-based disabling (not `it.skip`)

2. **Type Alias Pattern:** Ensure `MarkdownEditorChange` and `MarkdownEditorChangeApiResponse` use the same type-alias-then-export pattern as `NoteInFocusSseEvent`.

### Optional Improvements

- Add `SseStreamId` validation test (similar to `SseEventTypeValues.test.ts`)
- Add grouping comment in `index.ts` exports
- Add inline comment in implementation explaining the two-endpoint design rationale
