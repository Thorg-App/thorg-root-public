# Implementation Summary: IndexChangeRequestEvent Feature

## Overview

Successfully implemented the `IndexChangeRequestEvent` feature that enables explicit index/de-index requests independent of file system events.

## Changes Made

### Phase 1: Data Layer
- **Added** `@Serializable` annotation to `IndexIntent` enum
- **Created** `IndexChangeRequestEvent.kt` - new event data class
- **Added** `IndexChangeRequest` enum entry to `EventType.kt`
- **Added** `FromExplicitRequest` variant to `StagedEntrySource.kt`

### Phase 2: Staging Area Refactor (DRY)
- **Refactored** `FileChangeStagingArea.kt`:
  - Added `addSource(StagedEntrySource)` method to interface
  - Refactored implementation to use `addSource` as core method
  - Made `add(FileNotificationEvent)` delegate to `addSource`

### Phase 3: Event Listener
- **Created** `IndexChangeRequestEventListener.kt` - mirrors `FileChangeEventListener`

### Phase 4: Wiring
- **Modified** `Initializer.kt` - registered new listener

### Phase 5: Downstream Handling
- **Modified** `StagedEntry.kt` - updated `copyWithUpdatedFileRevision()` for exhaustive when expression

### Phase 6: Integration Tests
- **Created** `IndexChangeRequestEventIntegTest.kt` with 6 test scenarios

## Files Created

| File | Purpose |
|------|---------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt` | New event data class |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt` | Event listener |
| `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt` | Integration tests |

## Files Modified

| File | Changes |
|------|---------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/IndexIntent.kt` | Added @Serializable |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` | Added IndexChangeRequest entry |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt` | Added FromExplicitRequest variant |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt` | Added addSource() method, refactored add() |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt` | Updated copyWithUpdatedFileRevision() |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt` | Registered new listener |

## Key Design Decisions

1. **Reused existing counter**: `FileChangeOutstandingEventsCounter` is shared between both event types since they feed the same processing pipeline.

2. **DRY refactor**: Extracted `addSource(StagedEntrySource)` as the core method, with `add(FileNotificationEvent)` as a convenience wrapper.

3. **copyWithUpdatedFileRevision behavior**: Returns unchanged for `FromExplicitRequest` since explicit requests have deliberate intent and don't need front matter revision logic.

## Test Results

All 6 integration tests pass:
- SHOULD index file that exists but was not previously indexed
- SHOULD re-index file that is already indexed with updated content
- SHOULD de-index file that is currently indexed
- SHOULD handle de-index request for non-indexed file gracefully
- SHOULD deduplicate multiple IndexChangeRequestEvents for same file path
- SHOULD deduplicate IndexChangeRequestEvent with FileNotificationEvent for same path

## Commits

1. `3ef29522a` - Add IndexChangeRequestEvent feature for explicit index/de-index requests
2. `e9b3d62d8` - Add integration tests for IndexChangeRequestEvent feature
