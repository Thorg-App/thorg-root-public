# IMPLEMENTOR Public Notes - Visit History Compact Format

## Summary
Implementation of visit history compact format is complete. The system now stores complete `VisitPair` objects (focus timestamp + duration) instead of individual FOCUS/UNFOCUS events.

## Changes Made

### Core Data Structure Changes
1. **VisitPair serialization**: Added `compactSerialized()` and `uncompactDeserialize()` methods
   - Format: `<focusTimestampMillis>:<durationOfVisitMillis>`

2. **ClosedFocusWindow.toVisitPair()**: Added conversion method for creating VisitPairs from completed visits

3. **VisitPairWriteRequest**: New data class containing `VisitPair` + `NoteId` for channel-based async writes

4. **LastVisitPairsCache**: New cache class that stores last VisitPair per note with validation

### Write Path Updates
- `VisitWriteChannel` now uses `VisitPairWriteRequest` instead of `VisitHistoryEvent`
- `SingleIterationProcessor` sends `VisitPairWriteRequest` when a visit window closes
- `VisitHistoryChannelPersister` receives and persists `VisitPair` objects
- `VisitHistoryFile.appendVisitPair()` validates non-overlapping pairs before writing

### Read Path Updates
- `VisitEventsBundle` now contains `pairsForNote: Map<NoteId, List<VisitPair>>`
- `VisitHistoryFile.readAllVisitPairs()` reads and deserializes pairs from file
- `VisitHistoryPersistenceLayer.readAllVisitPairs()` aggregates pairs across all files

### Directory Structure Change
- Changed from `$HOME/.thorg/usr/{username}/qc/h/v/{vaultId}/` to `$HOME/.thorg/usr/{username}/qc/h/vh/{vaultId}/`

### Removed Features
- Self-healing logic removed (no longer needed with complete pairs stored atomically)
- `VisitHistoryFile_SelfHealingTest.kt` deleted

## Test Coverage
All existing tests updated to use pair-based API:
- Unit tests: VisitPair serialization, SingleIterationProcessor
- Integration tests: VisitHistoryFile, VisitHistoryService, auto-unfocus, min-visit threshold

## Verified Functionality
- VisitPair serialization/deserialization
- File append with overlap validation
- End-to-end visit recording and retrieval
- All tests pass
