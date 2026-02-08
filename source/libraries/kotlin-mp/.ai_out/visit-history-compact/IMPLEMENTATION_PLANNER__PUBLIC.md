# Implementation Planner Public Context

## Overview
Plan created for changing visit history serialization from individual FOCUS/UNFOCUS events to compact VisitPair format.

## Current State
- Format: `F:<timestamp>` and `U:<timestamp>` as separate lines
- Directory: `.../v/<vaultId>/...`
- Write flow: `ClosedFocusWindow` -> two `ResolvedPendingVisitEvent` -> channel -> persistence -> file
- Read flow: file -> `VisitHistoryEvent` list -> `toVisitPairs()` -> `VisitPair` list

## Target State
- Format: `<focusTimestampMillis>:<durationOfVisitMillis>` as single line per visit
- Directory: `.../vh/<vaultId>/...`
- Write flow: `ClosedFocusWindow` -> `VisitPair` -> channel -> persistence -> file
- Read flow: file -> `VisitPair` list (no conversion needed)

## Key Changes Summary

### Phase 1-2: Foundation
- Add `compactSerialized()` and `uncompactDeserialize()` to `VisitPair`
- Add `toVisitPair()` to `ClosedFocusWindow`

### Phase 3: File Operations
- Add `appendVisitPair()`, `readAllVisitPairs()`, etc. to `VisitHistoryFile`

### Phase 4-5: Write/Read Paths
- Change channel type from `ResolvedPendingVisitEvent` to `VisitPairWriteRequest`
- Update persistence layer to handle `VisitPair`

### Phase 6: Directory
- Change `"v"` to `"vh"` in `VisitHistoryFileLocator`

### Phase 7: Cleanup
- Remove self-healing logic (no longer needed with atomic pair writes)

### Phase 8: Tests
- Update existing tests
- Add `VisitPairSerializationTest`
- Remove `VisitHistoryFile_SelfHealingTest`

## Files to Modify
- `VisitPair.kt` - add serialization
- `Windows.kt` - add `toVisitPair()`
- `VisitHistoryFile.kt` - add pair methods
- `VisitHistoryFileLocator.kt` - change directory
- `VisitWriteChannel.kt` - change channel type
- `VisitHistoryPersistenceLayer.kt` - change persistence method
- `VisitHistoryChannelPersister.kt` - update consumption
- `SingleIterationProcessor.kt` - change write call
- Various test files

## Out of Scope
- Migration from previous format
- Thorg note documentation changes
