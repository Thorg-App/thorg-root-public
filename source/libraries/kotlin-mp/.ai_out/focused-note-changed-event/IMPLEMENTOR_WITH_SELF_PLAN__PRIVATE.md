# PRIVATE: FocusedNoteChangedEvent Implementation

## Plan

**Goal**: Add FocusedNoteChangedEvent that is emitted when the focused note changes, with integration tests.

**Steps**:
1. [x] Create FocusedNoteChangedEvent class in data package
2. [x] Add FOCUSED_NOTE_CHANGED to EventType enum
3. [x] Wire EventEmitter into VisitSequenceBuffer (add constructor parameter)
4. [x] Update SingleIterationProcessor to pass EventEmitter to VisitSequenceBuffer
5. [x] Update ThorgKernelBuilder to pass EventEmitter to SingleIterationProcessor
6. [x] Update all unit test instantiations of VisitSequenceBuffer with mock/null EventEmitter
7. [x] Create integration tests for FocusedNoteChangedEvent emission

**Files touched**:
- thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/FocusedNoteChangedEvent.kt (NEW)
- thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/VisitSequenceBuffer.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SingleIterationProcessor.kt
- thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt
- Unit test files for VisitSequenceBuffer
- thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/eventEmission/ (NEW tests)

**Testing**: Integration tests for:
- Focus from no note -> emits event with previousNoteId=null, newNoteId=X
- Focus change between notes -> emits event with previousNoteId=A, newNoteId=B

## Current State
Implementation complete. All 6 steps done.

## Verification
- Main source compiles successfully
- Test source compiles successfully
- Unit tests for VisitSequenceBuffer pass
- Integration tests for FocusedNoteChangedEvent pass
