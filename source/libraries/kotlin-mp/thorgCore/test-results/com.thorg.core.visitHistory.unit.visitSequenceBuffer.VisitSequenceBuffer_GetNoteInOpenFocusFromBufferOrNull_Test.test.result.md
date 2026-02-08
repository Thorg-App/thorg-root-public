---
spec: "com.thorg.core.visitHistory.unit.visitSequenceBuffer.VisitSequenceBuffer_GetNoteInOpenFocusFromBufferOrNull_Test"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- VisitSequenceBuffer.getNoteInOpenFocusFromBufferOrNull
  - GIVEN an empty buffer
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return null
  - GIVEN buffer after all windows have been removed
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return null (buffer is empty after removal)
  - GIVEN buffer ending with FOCUS event
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return the FOCUS event
  - GIVEN buffer ending with UNFOCUS event
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return null (window is closed)
  - GIVEN buffer with multiple FOCUS+UNFOCUS pairs and ending with FOCUS
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return the last FOCUS event
  - GIVEN buffer with multiple sequential FOCUS events (no UNFOCUS)
    - WHEN getNoteInOpenFocusFromBufferOrNull is called
      - [PASS] THEN should return the last FOCUS event
  - GIVEN buffer with only dropped UNFOCUS attempt
    - WHEN attempting to enqueue UNFOCUS without prior FOCUS
      - [PASS] THEN UNFOCUS should be dropped
      - WHEN getNoteInOpenFocusFromBufferOrNull is called
        - [PASS] THEN should return null
