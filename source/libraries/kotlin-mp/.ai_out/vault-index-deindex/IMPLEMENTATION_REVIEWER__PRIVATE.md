# Implementation Reviewer Private Notes

## Review Performed: 2026-01-16

### Key Files Reviewed

1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
   - New dependencies: `eventEmitter: EventEmitter`, `pathToNoteMap: PathToNoteMap`
   - `register()`: Emits `IndexChangeRequestEvent(TO_INDEX)` for `vault.noteCandidateFiles()`
   - `deregister()`: Retrieves notes BEFORE vault removal, emits `IndexChangeRequestEvent(TO_DEINDEX)`

2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
   - Lines 449-450: Added `eventEmitter = eventSystem`, `pathToNoteMap = pathToNoteMap`

3. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/ProcessingDecider.kt`
   - **Unplanned change**: De-index events now always processed regardless of vault status
   - This was necessary because vault is removed BEFORE async de-index events are processed
   - Good comment explaining WHY

4. Test files were comprehensive with GIVEN/WHEN/THEN structure

### Potential Edge Cases Considered

1. **Large vault with many files**: Events are batched via `enqueueEventForEmission()` which accepts a list. This should handle large vaults efficiently as EventSystem already handles batching.

2. **Race condition during deregister**: Notes retrieved synchronously in same suspend function before vault removal. No interleaving possible.

3. **Empty vault**: Both registration and deregistration handle empty cases gracefully with `if (noteCandidates.isNotEmpty())` checks.

4. **Multiple vaults**: Isolation test in `VaultDeregistration_IntegTest.kt` verifies that de-indexing one vault doesn't affect notes in other vaults.

### Things I Checked But Didn't Flag

1. The implementation doesn't add unit tests (only integration tests). This is acceptable given the complexity of mocking `PathToNoteMap` and `EventEmitter` interactions, and the integration tests provide good coverage.

2. The debug logging uses lazy blocks `out.debug("...") { listOf(...) }` which is correct for performance.

3. No `@AnchorPoint` annotations were added/needed for this change.

### Decision Rationale

APPROVE because:
- Implementation matches plan
- Critical ordering requirement (notes before vault removal) is satisfied
- ProcessingDecider change is a valid bug fix discovered during implementation
- Tests are comprehensive
- Code follows project patterns (structured logging, event system usage)
- No security concerns
