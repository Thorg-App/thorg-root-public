---
spec: "com.thorg.core.visitHistory.unit.visitSequenceBuffer.VisitSequenceBuffer_GetLastEnqueuedToBufferTimestamp_Test"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- VisitSequenceBuffer.getLastEnqueuedToBufferTimestamp
  - GIVEN a newly created buffer
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should return 0 (no events enqueued yet)
  - GIVEN buffer after auto-unfocus injection
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should return timestamp of last event (FOCUS on note-2)
  - GIVEN buffer after enqueueing multiple events
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should return the most recent event timestamp
  - GIVEN buffer after enqueueing one event
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should return the event timestamp
  - GIVEN buffer after removing events
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should still return last enqueued timestamp (removal does not reset it)
  - GIVEN buffer when UNFOCUS is rejected (no matching focus)
    - WHEN attempting to enqueue UNFOCUS without prior FOCUS
      - [PASS] THEN event should be rejected
      - WHEN getLastEnqueuedToBufferTimestamp is called
        - [PASS] THEN should still return 0 (no successful enqueues)
  - GIVEN buffer when event is rejected (out of order)
    - WHEN attempting to enqueue earlier event
      - [PASS] THEN event should be rejected
      - [PASS] THEN should log WARN about rejecting out-of-order event
      - WHEN getLastEnqueuedToBufferTimestamp is called
        - [PASS] THEN should return the previous valid timestamp (not the rejected one)
  - GIVEN buffer with events at same timestamp
    - WHEN getLastEnqueuedToBufferTimestamp is called
      - [PASS] THEN should return the shared timestamp
