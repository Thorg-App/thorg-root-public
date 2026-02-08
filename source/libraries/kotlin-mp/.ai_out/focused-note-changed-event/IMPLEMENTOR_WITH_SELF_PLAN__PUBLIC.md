# PUBLIC: FocusedNoteChangedEvent Implementation

## Summary

Successfully implemented `FocusedNoteChangedEvent` that is emitted when the focused note changes in the visit history system.

## What Was Done

1. **Created FocusedNoteChangedEvent class**
   - Location: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/FocusedNoteChangedEvent.kt`
   - Contains `previousNoteId` (nullable) and `newNoteId` fields
   - Extends the sealed `Event` class

2. **Added EventType enum value**
   - Added `FocusedNoteChanged` to `EventType` enum in `EventType.kt`

3. **Wired event emission in VisitSequenceBuffer**
   - Added `EventEmitter` as constructor parameter (nullable for tests)
   - Updated `HasFocusNoteChangedHelperLogic` to track previous note ID
   - Event is emitted via `enqueueEventForEmission()` when focus changes

4. **Updated dependency chain**
   - `ThorgKernelBuilder` passes `eventSystem` to `SingleIterationProcessor`
   - `SingleIterationProcessor` passes `eventEmitter` to `VisitSequenceBuffer`

5. **Updated all unit tests**
   - All `VisitSequenceBuffer` instantiations now pass `eventEmitter = null`
   - All `SingleIterationProcessor` test helper updated

6. **Created integration tests**
   - `VisitHistory_FocusedNoteChangedEvent_IntegTest.kt` - Tests focus from no note
   - `VisitHistory_FocusedNoteChangedEvent_BetweenNotes_IntegTest.kt` - Tests focus change between notes

## Files Modified

- `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/FocusedNoteChangedEvent.kt` (NEW)
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/VisitSequenceBuffer.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SingleIterationProcessor.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/unit/singleIterationProcessor/SingleIterationProcessorTestHelpers.kt`
- Multiple `VisitSequenceBuffer_*_Test.kt` files in unit tests
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/eventEmission/` (NEW directory with 2 test files)

## Tests

All tests pass:
- Unit tests for VisitSequenceBuffer (verified)
- Integration tests for FocusedNoteChangedEvent (verified)
  - Focus from no note emits event with `previousNoteId=null`
  - Focus change between notes emits event with `previousNoteId=previousNote.id`

## Design Decisions

1. **EventEmitter is nullable in VisitSequenceBuffer** - This allows unit tests to pass `null` without needing to mock the EventEmitter.

2. **Event is emitted asynchronously** - Uses `enqueueEventForEmission()` to enqueue the event, not synchronous emission.

3. **HasFocusNoteChangedHelperLogic tracks both scenarios** - Distinguishes between focus from no note (previousNoteId=null) and focus change from another note (previousNoteId=oldNoteId).
