# Research Review - Private Notes

## Verification Work Performed

### Controller Count Verification
Search pattern `ThorgKernel[,\)]` in controller directory found 16 files:
- PingController.kt
- DevControllerDumpThorgState.kt
- ConcernAnalyzer.kt (2 occurrences - class and inner class)
- DumpLuceneIndexAction.kt
- ControllerDendronWebViewLinkReplier.kt
- ControllerGetNotePreviews.kt
- ControllerGetNotes.kt
- ControllerGraphVisualization.kt
- ControllerNewNote.kt
- ControllerNoteId.kt
- ControllerSync.kt
- ControllerVault.kt
- ControllerVisitHistory.kt
- DeepHealthCheckController.kt
- SimpleController.kt
- NoteFinderImpl.kt

### ServerThorgKernelFactory Location
- File: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`
- Class: `ServerThorgKernelFactory` (lines 31-119)
- Method: `getThorgKernel()` with `@Context` and `@Singleton` annotations

### DispatcherProvider Pattern
- File: `asgardCore/src/commonMain/kotlin/com/asgard/core/coroutines/DispatcherProvider.kt`
- Simple interface with `io()` and `default()` methods
- Good template for provider pattern

### Exception Hierarchy
- `AsgardBaseException` at `asgardCore/src/commonMain/kotlin/com/asgard/core/exception/base/AsgardBaseException.kt`
- `NonRetryableException` extends `AsgardBaseException`
- Supports structured logging with `Val` values

### PingResponse Analysis
- Has `forWorkspace()` companion function that takes `InitializationTracker`
- Uses `initializationTracker.getInitializationError()` to determine status
- `isReadyForVSC` checks for `SearchIsReady` and `DirectoriesAreBeingMonitored` states

## Notes for Implementation Phase

1. **Thread Safety**: The suggested implementation with `@Volatile` is acceptable but could be improved with `AtomicReference` for stricter guarantees.

2. **HTTP Status Codes**: Should decide on:
   - PingController: 200 with status in body (health check pattern)
   - Other controllers: 503 Service Unavailable when kernel not ready

3. **PingResponse Enhancement**: May need new status value "starting" to distinguish from "healthy" and "error".

4. **Key Constraint Reminder**: "At this time, `ThorgKernelProvider` will always return a valid kernel (preparing for future changes)" - this means initial implementation is simpler since kernel creation will still happen at startup.

## Decision Points for Planning

1. Where to put `ThorgKernelProvider` interface?
   - Option A: thorgCore (if needed by core components)
   - Option B: thorgServer (if only server needs it)

2. Where to put `KernelNotReadyException`?
   - Should extend `NonRetryableException`
   - Location: alongside other server exceptions

3. Migration strategy for 16+ controllers - batch or incremental?
