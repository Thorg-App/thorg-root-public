# IMPLEMENTATION_PLANNER Private Notes

## Session Summary

Created detailed implementation plan for `ThorgKernelProvider` feature based on research document findings.

**Iteration 2**: Addressed PLAN_REVIEWER feedback (APPROVED WITH MINOR REVISIONS).

## Key Design Decisions Made

### 1. Separate Factory Class
- Decided to create `ServerThorgKernelProviderFactory` as separate class from `ServerThorgKernelFactory`
- Rationale: SRP - one factory for provider, one for kernel
- Alternative considered: Adding provider to same factory - rejected due to circular dependency concerns

### 2. Interface Location in thorgCore
- `ThorgKernelProvider` interface goes in `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/`
- Rationale: Keeps server-agnostic, allows other consumers if needed
- Same package as `ThorgKernel` for discoverability

### 3. AsgardAtomicReference over @Volatile
- Per review feedback in task description
- Thread-safe and Kotlin MP compatible
- Already used in codebase (SearchIndexStateTracker)

### 4. "starting" vs "initializing" Status
- Chose `status = "starting"` for PingResponse when kernel not ready
- Distinct from "healthy" (all good) and "error" (init failed)
- Clear semantic: server process started, kernel not yet instantiated

### 5. HTTP 200 for Not Ready State
- PingController returns 200 even when kernel not ready
- Rationale: Server IS responding, just not fully initialized
- Task mentioned 503 but decided against for now - can add later if needed

## Iteration 2 Decisions (Review Feedback)

### 6. ShutdownCleanupListener - EXCLUDED (Required Revision #1)

**Decision**: Explicitly exclude from migration, document rationale.

**Rationale**:
- ShutdownCleanupListener is a shutdown handler - only runs during server shutdown
- At shutdown, kernel is guaranteed to exist (server completed startup)
- Adding provider indirection adds complexity with zero benefit
- If kernel weren't available at shutdown, provider would just throw - same failure mode

**File examined**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/shutdown/ShutdownCleanupListener.kt`
- Injects `ThorgKernel` directly
- Uses it in `closeIfErrorLogDontThrow(thorgKernel)` during shutdown cleanup

### 7. Exception Strategy - REUSE NotYetInitializedException (Required Revision #2)

**Decision**: Reuse existing `NotYetInitializedException` instead of creating new `KernelNotReadyException`.

**Rationale (DRY)**:
1. `NotYetInitializedException` already exists with right semantic meaning
2. "Non-retryable" semantics not required:
   - VSCode extension already polls `/ping` endpoint
   - HTTP 200 with `status="starting"` already signals "wait and retry"
3. Creating new exception just for inheritance hierarchy = over-engineering
4. PARETO: simpler solution delivers same value

**Existing exception examined**:
```kotlin
class NotYetInitializedException(
  messageWithValues: MessageWithValues,
) : AsgardBaseException(messageWithValues)
```

### 8. Thread-Safety Test Added (Non-Blocking Suggestion #1 - INCORPORATED)

Added explicit thread-safety test to `ServerThorgKernelProviderFactoryTest`:
- Tests concurrent `setKernel()` and `getKernel()` calls
- Uses `CountDownLatch` for synchronization
- Validates `AsgardAtomicReference` thread-safety

### 9. ConcernAnalyzer Verified (Non-Blocking Suggestion #3 - VERIFIED)

**Finding**: Only ONE class (`ConcernAnalyzer`) injects `ThorgKernel`. The nested/internal classes (`NoteIdToNoteMapAndLuceneDocsConcernGenerator`, `VaultFilesVsNoteMapConcernGenerator`) receive the kernel as a constructor parameter FROM `ConcernAnalyzer`.

**Action**: No change to plan - correctly identified as single update needed.

## Non-Blocking Suggestions Evaluation

| Suggestion | Decision | Rationale |
|------------|----------|-----------|
| Fix NonRetryableException constructor | N/A | Not using NonRetryableException anymore - reusing NotYetInitializedException |
| Add thread-safety test | INCORPORATED | Low effort, validates design |
| Verify ConcernAnalyzer class count | VERIFIED | Only one class needs change |

## Controllers Count (Final)

16 controllers to update (unchanged from v1):
1. PingController (special handling)
2. ControllerGetNotes
3. ControllerGetNotePreviews
4. ControllerVault
5. ControllerNewNote
6. ControllerNoteId
7. ControllerSync
8. ControllerVisitHistory
9. ControllerGraphVisualization
10. ControllerDendronWebViewLinkReplier
11. DeepHealthCheckController
12. SimpleController
13. DevControllerDumpThorgState
14. ConcernAnalyzer
15. DumpLuceneIndexAction
16. NoteFinderImpl

**Explicitly EXCLUDED**: ShutdownCleanupListener (with documented rationale)

## Implementation Order Rationale

1. **Foundation first**: Interface can be created without affecting anything
2. **Provider factory next**: New class, no impact on existing code
3. **Wire-up**: Modify existing factory, but kernel still works the same
4. **PingController first**: Special case, good test of the pattern
5. **Batch remaining**: Alphabetical for consistency, batch size 2-3 to limit blast radius

## Open Questions Not Addressed

From research doc - these are intentionally out of scope:
1. Deferred workspace path - not relevant for "always returns valid kernel" implementation
2. Initialization timing - keeping current eager behavior
3. Multiple workspaces - future consideration
4. Graceful degradation beyond ping - future consideration
5. VSCode extension impact - should be minimal, existing polling behavior
6. Error response format (503) - decided 200 with status field for now

## Potential Issues to Watch

1. **Micronaut DI ordering**: `ServerThorgKernelProviderFactory` must be created before `ServerThorgKernelFactory` tries to inject it. Micronaut should handle this automatically.

2. **Test injection**: Integration tests use Micronaut DI - should automatically get provider instead of kernel after migration.

3. **NoteFinder is not a Controller**: It's under `supporter/impl/` not `controller/`. Still needs migration since it injects ThorgKernel.

## Files to Create/Modify Summary

### New Files (v2 - removed KernelNotReadyException)
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/ThorgKernelProvider.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgKernelProviderFactory.kt`
- `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgKernelProviderFactoryTest.kt`

### Modified Files
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/PingController.kt`
- All 16 controllers listed above

### Unchanged (Explicit Exclusion)
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/shutdown/ShutdownCleanupListener.kt`

## Version History

- **v1**: Initial plan created
- **v2**: Addressed PLAN_REVIEWER feedback:
  - Added ShutdownCleanupListener exclusion with rationale
  - Changed to reuse NotYetInitializedException (DRY)
  - Added thread-safety test
  - Verified ConcernAnalyzer has only one injection point
