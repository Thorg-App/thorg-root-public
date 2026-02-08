# Implementation Review: ManualFileChangesEventEmitter emits IndexChangeRequestEvent

## Overall Assessment: APPROVE

The implementation correctly changes `ManualFileChangesEventEmitter` to emit `IndexChangeRequestEvent` instead of `FileNotificationEvent`, achieving the goal of giving manual file change events higher precedence in `FileChangeStagingArea`.

---

## Summary

The change is minimal, focused, and correct:
1. Imports updated from `FileNotificationEvent`/`FileWatcherEventType` to `IndexChangeRequestEvent`/`IndexIntent`
2. All three public methods (`emitFilesCreated`, `emitFilesModified`, `emitFilesDeleted`) now emit `IndexChangeRequestEvent` with appropriate `IndexIntent`
3. Private helper renamed from `emitUpdateType` to `emitWithIntent` to reflect new semantics
4. Extension functions unchanged (correctly delegate to the updated methods)

---

## No Critical Issues

The implementation is correct and complete.

---

## No Important Issues

The implementation follows CLAUDE.md standards and maintains clean architecture.

---

## Non-blocking Suggestions

None. The implementation is clean, focused, and follows SRP.

---

## Verification Notes

1. **Correctness**: The mapping is correct:
   - `emitFilesCreated` -> `IndexIntent.TO_INDEX` (correct - file needs indexing)
   - `emitFilesModified` -> `IndexIntent.TO_INDEX` (correct - file needs re-indexing)
   - `emitFilesDeleted` -> `IndexIntent.TO_DEINDEX` (correct - file needs removal from index)

2. **Event Flow Verified**: `IndexChangeRequestEvent` is handled by `IndexChangeRequestEventListener` which wraps it in `StagedEntrySource.FromExplicitRequest`, giving it higher precedence per the staging area logic in `FileChangeStagingAreaImplUnsynced.addSource()`.

3. **No API Changes**: Callers (`NoteMutatorImpl`, test tools) continue using the same public methods unchanged.

4. **Tests Pass**: Per IMPLEMENTOR report, `IndexChangeRequestEventIntegTest` and `NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest` pass.

---

## Files Reviewed

- `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt`

## Reference Files Consulted

- `IndexChangeRequestEvent.kt` - Event structure
- `FileChangeStagingArea.kt` - Precedence logic
- `StagedEntrySource.kt` - Source types (`FromExplicitRequest` vs `FromFileWatcher`)
- `IndexChangeRequestEventListener.kt` - Event handler that routes to staging area
- `NoteMutatorImpl.kt` - Primary caller of `ManualFileChangesEventEmitter`
