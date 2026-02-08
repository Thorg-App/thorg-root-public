# IMPLEMENTOR_WITH_SELF_PLAN Private Notes

## Task Understanding
Implement `RecentlyCreatedNoteTracker` to restore the "close vicinity to create" functionality that was removed when `createdMillis` field was deleted. Notes should bypass the minimum visitation threshold when they were just created (within 5 seconds).

## Plan Executed

### Phase 1: Create Interface
- Created `RecentlyCreatedNoteTracker.kt` interface in `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/`
- Two methods: `recordNoteCreated(noteId)` and `isRecentlyCreated(noteId)`

### Phase 2: Create Implementation
- Created `RecentlyCreatedNoteTrackerImpl.kt` using `CaffeineTtlCache` with 5-second default TTL
- Created `NoOpRecentlyCreatedNoteTracker.kt` for tests that don't want the behavior

### Phase 3: Integrate with NewNoteFactory
- Added `recentlyCreatedNoteTracker` parameter to `NewNoteFactoryImpl`
- Updated `NewNoteFactory.standard()` companion method
- Calls `recordNoteCreated()` after successful note creation

### Phase 4: Update UnresolvedPendingVisitEventProcessorImpl
- Added `recentlyCreatedNoteTracker` parameter
- Restored close vicinity logic in `enqueueVisitEventInternal()`
- If FOCUS event and note is recently created, set `minThresholdDurationOverrideMillis = 0`

### Phase 5: Wire in ThorgKernelBuilder
- Added `recentlyCreatedNoteTracker` parameter with default `RecentlyCreatedNoteTrackerImpl.create()`
- Passed tracker to both `UnresolvedPendingVisitEventProcessorImpl` and `NewNoteFactory.standard()`

### Phase 6: Test Infrastructure
- Added `recentlyCreatedNoteTracker` to `ConfigOverrides` in test tools
- Default is `NoOpRecentlyCreatedNoteTracker` so existing tests aren't affected
- Updated `ThorgKernelTestSetup` to pass tracker to kernel builder

### Phase 7: Create Tests
- Unit test: `RecentlyCreatedNoteTrackerImplTest` - tests TTL expiration and basic functionality
- Integration test: `VisitHistory_MinVisitedThreshold_RecentlyCreated_IntegTest` - tests that recently created notes bypass min threshold

### Phase 8: Fix Broken Tests
- Fixed `NewNoteFactoryImplTest` - added mock for tracker with `coEvery`
- Fixed `NameIndexTestFixture` and `modificationUtil.kt` - added tracker parameter

## Key Decisions
1. Used NoOp tracker as default in tests to avoid breaking existing tests
2. Kept 5-second TTL (matching original in-close-vicinity threshold)
3. Preserved anchor point `anchor_point.NxnYlkiwJQsv7dUgwvTAbczq.E` for close vicinity logic

## Files Changed (count: 14)
- New files: 4
- Modified files: 10
