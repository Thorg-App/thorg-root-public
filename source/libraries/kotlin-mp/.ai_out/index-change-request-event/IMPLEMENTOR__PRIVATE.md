# Implementation Notes: IndexChangeRequestEvent Feature

## Implementation Status: COMPLETE

All phases implemented and tested successfully.

## Commits Made
- `3ef29522a` - Main implementation (Phase 1-5)
- `e9b3d62d8` - Integration tests (Phase 6)

## Technical Notes

### Sealed Class Compilation Issue
Initially encountered error "Extending sealed classes or interfaces from a different module is prohibited" when compiling `IndexChangeRequestEvent`. This was a false positive from stale Gradle cache. Running `./gradlew clean` followed by recompilation resolved the issue.

### Thread Safety
The implementation maintains thread safety by:
- Using the existing `Mutex` pattern in `FileChangeStagingAreaImpl`
- The new `addSource()` method acquires mutex before delegating to unsynchronized implementation
- `IndexChangeRequestEventListener` shares the same `FileChangeOutstandingEventsCounter`

### Outstanding Events Tracking
Both `FileChangeEventListener` and `IndexChangeRequestEventListener` share:
- Same `FileChangeStagingArea` instance
- Same `FileChangeOutstandingEventsCounter` instance

This ensures `awaitZeroOutstandingEvents()` properly waits for both event types.

## Test Coverage

Integration tests in `IndexChangeRequestEventIntegTest.kt` cover:
1. TO_INDEX for untracked file
2. TO_INDEX for already indexed file (re-index)
3. TO_DEINDEX for indexed file
4. TO_DEINDEX for non-existent file (graceful no-op)
5. Deduplication of multiple explicit requests
6. Cross-type deduplication (FileNotification + IndexChangeRequest)

All tests pass (6/6, 0 failures).

## Future Considerations

If new `StagedEntrySource` variants are added:
1. Update `StagedEntry.copyWithUpdatedFileRevision()`
2. Update any other exhaustive `when` expressions on `StagedEntrySource`
