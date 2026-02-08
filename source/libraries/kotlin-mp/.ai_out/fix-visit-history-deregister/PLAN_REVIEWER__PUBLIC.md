# Plan Review: Fix Visit History with Deregister

## Overall Assessment: APPROVED WITH MINOR REVISIONS

The plan is well-structured, follows KISS principles, and addresses the root cause correctly. The approach of clearing stale buffer data before de-indexing is the right solution - it prevents errors without masking legitimate issues.

## Critical Issues (must fix)

None identified.

## Major Concerns

### 1. Test Extension Polling Loop (Step 9)

**Concern**: The `focusNoteForTestWithoutUnfocus` extension uses `delay(10)` in a polling loop. Per CLAUDE.md deep memory (`dont_use_blind_delays.md`), blind delays should be avoided.

**Mitigating factors**:
- The justification in the plan is valid: `AsgardAwaitility` is JVM-only (uses Java's awaitility library), and this extension is in `commonMain`
- The delay is small (10ms) and bounded (100 attempts = 1 second max)
- This is a polling loop with condition check, not a blind delay

**Verdict**: **Acceptable** given the constraints. The plan acknowledges this trade-off.

### 2. Hardcoded Timeout in dropFocusForNotesInVault (Step 5)

**Concern**: The 5-second timeout for `unresolvedPendingVisitEventProcessor.await()` is hardcoded.

**Suggestion**: Consider making this timeout a parameter or deriving it from `VisitationHistoryConfig`. However, for a deregistration operation (rare), a hardcoded 5s is likely fine.

**Verdict**: **Non-blocking**. The open question in the plan already acknowledges this.

## Simplification Opportunities (PARETO)

### Already Addressed

The plan correctly notes that using `VisitSequenceBuffer.removeAll()` is the simplest approach. This leverages existing code rather than adding new complexity.

### Consider: Direct Buffer Access

Currently the plan propagates `dropEventsMatching` through three layers:
1. `VisitHistoryService.dropFocusForNotesInVault()`
2. `ResolvedPendingVisitEventProcessor.dropEventsMatching()`
3. `SingleIterationProcessor.dropEventsMatching()`
4. `VisitSequenceBuffer.removeAll()`

This is **correct** for maintaining abstraction boundaries. The alternative (exposing buffer directly) would violate encapsulation.

## Minor Suggestions

### 1. Test Placement

The new test in Step 10 should go in `VaultDeregistration_WithVisitHistory_IntegTest.kt` rather than `VaultDeregistration_IntegTest.kt`, since:
- The existing `VaultDeregistration_WithVisitHistory_IntegTest` already sets up `minVisitationMillis = 0L` (required for the test extension)
- The existing test already allows ERROR logs (the fix will eliminate this need)
- It groups related visit-history tests together

### 2. CLAUDE.md Update (Step 11)

Minor improvement: Also document the invariant that `dropFocusForNotesInVault()` must be called BEFORE de-indexing occurs. This is a key ordering constraint.

### 3. Verify noteIdIndex Storage

Step 6 states: "Need to store `noteIdIndex` as property for use in `dropFocusForNotesInVault`".

I verified that `noteIdIndex` is currently passed to the constructor but only used during `init` block (for `VisitHistoryPersistenceLayer.create()`). The plan correctly identifies it needs to be stored as a property.

## Strengths

1. **Root Cause Analysis**: The plan correctly identifies that the issue is stale buffer data, not error handling deficiency.

2. **Clean State Management**: Clearing buffer BEFORE de-indexing is the right approach - it prevents the race condition entirely.

3. **Follows Architecture**: Propagates through proper abstraction layers (`Service -> Processor -> SingleIterationProcessor -> Buffer`).

4. **Leverages Existing Code**: Uses `VisitSequenceBuffer.removeAll()` which already exists at line 118-120.

5. **Test Strategy**: Writing a failing test first ensures the fix is validated.

6. **Documentation**: Updates CLAUDE.md and adds proper KDoc.

7. **Acknowledges Trade-offs**: The Open Questions section shows awareness of edge cases and timeout configurability.

## Verdict

**APPROVED WITH MINOR REVISIONS**

Required changes before implementation:
- None (all concerns are non-blocking)

Recommended changes:
1. Place the new test in `VaultDeregistration_WithVisitHistory_IntegTest.kt` instead of `VaultDeregistration_IntegTest.kt`
2. After the fix, verify that `VaultDeregistration_WithVisitHistory_IntegTest` can be updated to use standard log level verification (no longer needing to allow ERROR logs)

The plan is ready for implementation.
