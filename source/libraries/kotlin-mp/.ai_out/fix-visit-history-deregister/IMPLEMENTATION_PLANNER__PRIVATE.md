# Implementation Planner Private Context

## Status
**COMPLETE** - Planning phase done. Public plan written.

## Session Summary

### Problem Analysis
- Bug: Vault deregistration fails when a note from that vault is currently in FOCUS
- Root cause: `VaultInternalAPIImpl.deregister()` removes notes from `PathToNoteMap` before UNFOCUS is processed
- When UNFOCUS comes later, `VaultIdProviderImpl.getVaultId()` fails because note is gone

### Solution Design
1. Add `dropFocusForNotesInVault(directory: Directory)` method to `VisitHistoryService`
2. Call it in `VaultInternalAPIImpl.deregister()` BEFORE de-indexing
3. Method clears pending visit events for notes belonging to the vault

### Key Files Identified
| File | Purpose |
|------|---------|
| `thorgCore/.../visitHistory/VisitHistoryService.kt` | Interface - add new method |
| `thorgCore/.../visitHistory/impl/VisitHistoryServiceImpl.kt` | Implementation |
| `thorgCore/.../processing/resolved/ResolvedPendingVisitEventProcessor.kt` | Interface for inner layer |
| `thorgCore/.../sequenceBasedProcessor/SequencedResolvedPendingVisitEventProcessor.kt` | Implementation |
| `thorgCore/.../sequenceBasedProcessor/SingleIterationProcessor.kt` | Core logic |
| `thorgCore/.../sequenceBasedProcessor/VisitSequenceBuffer.kt` | Buffer with removeAll() |
| `thorgCore/.../internalApi/VaultInternalAPIImpl.kt` | Wire and call new method |
| `thorgCore/.../lifecycle/init/ThorgKernelBuilder.kt` | Dependency injection wire-up |
| `thorgCoreTestTools/.../visitHistory/VisitHistoryServiceTestExtensions.kt` | Test helper |
| `thorgCore/jvmTest/.../VaultDeregistration_IntegTest.kt` | Integration test |

### Technical Decisions Made
1. **Predicate-based removal**: Use `dropEventsMatching(predicate)` pattern for flexibility
2. **NoteIdIndex lookup**: Look up notes by ID to check vault membership
3. **Await before drop**: Wait for unresolved events to be processed first
4. **Polling in test extension**: Use simple polling loop instead of AsgardAwaitility (commonMain compatibility)

### Open Items for Implementor
1. May want to make timeout configurable instead of hardcoded 5s
2. Test extension uses polling - watch for flakiness in CI

## Artifacts Produced
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/.ai_out/fix-visit-history-deregister/IMPLEMENTATION_PLANNER__PUBLIC.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/.ai_out/fix-visit-history-deregister/IMPLEMENTATION_PLANNER__PRIVATE.md`
