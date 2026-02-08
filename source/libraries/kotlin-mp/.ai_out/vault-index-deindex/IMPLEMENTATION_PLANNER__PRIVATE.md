# Implementation Planner Private Notes

## Files Examined

### Core Implementation Files
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`
  - Current constructor: lines 34-43 (8 params + outFactory)
  - `register()`: lines 46-83
  - `deregister()`: lines 85-100

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
  - `eventSystem` parameter: line 128
  - `pathToNoteMap` creation: line 150
  - `VaultInternalAPIImpl` instantiation: lines 441-450

### Supporting Files
- `EventEmitter` interface: lines 9-28 in EventSystem.kt
- `PathToNoteMap.getNotes()`: line 60 - suspend function returning `List<Note>`
- `Vault.noteCandidateFiles()`: line 27 - returns `List<File>`
- `Note.vault`: line 141 - provides access to vault for filtering
- `Note.filePath`: line 171 - provides FilePath for IndexChangeRequestEvent

### Test Reference Files
- `IndexChangeRequestEventIntegTest.kt` - pattern for testing with IndexChangeRequestEvent
- `VaultRegistration_IntegTest.kt` - existing registration tests
- `VaultDeregistration_IntegTest.kt` - existing deregistration tests
- `ManualFileChangesEventEmitter.kt` - pattern for using EventEmitter

## Key Implementation Details

### Path Comparison in deregister()
Use `directory.path.absoluteNormalizedPathStr` for comparison because:
1. Directory objects may not be `equals()` comparable even for same path
2. absoluteNormalizedPathStr provides canonical form
3. Pattern already used elsewhere in codebase

### Suspend Context
Both `register()` and `deregister()` are already `suspend fun`, which is required because:
- `PathToNoteMap.getNotes()` is a suspend function
- `EventEmitter.enqueueEventForEmission()` is a suspend function

### EventEmitter vs EventSystem
- `EventEmitter` is the interface (lines 9-28)
- `EventSystem` extends `EventEmitter` (line 36-37)
- Use `EventEmitter` as parameter type - follows DIP (Dependency Inversion Principle)
- Pass `eventSystem` instance at wiring time

## Potential Future Improvements (Out of Scope)

1. **Batch chunking for large vaults**: If memory becomes an issue, chunk events into batches of ~1000
2. **Progress reporting**: Could emit progress events for long-running vault registrations
3. **Cancellation support**: Could check for cancellation between event emissions

## Verification Notes

The plan aligns with:
- DRY: Reuses existing `IndexChangeRequestEvent` and `EventEmitter`
- SRP: VaultInternalAPIImpl handles orchestration; VaultManager handles registry
- KISS: Minimal changes, follows existing patterns
- Existing test patterns: Uses `kernel.awaitZeroOutstandingEventsWithoutDelay()` for async operations
