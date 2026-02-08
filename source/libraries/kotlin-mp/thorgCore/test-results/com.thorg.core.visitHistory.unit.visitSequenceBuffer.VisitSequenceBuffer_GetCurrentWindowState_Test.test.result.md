---
spec: "com.thorg.core.visitHistory.unit.visitSequenceBuffer.VisitSequenceBuffer_GetCurrentWindowState_Test"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- VisitSequenceBuffer.getCurrentWindowState
  - GIVEN an empty buffer
    - WHEN getCurrentWindowState is called
      - [PASS] THEN openFocusWindow should be null
  - GIVEN buffer with FOCUS+UNFOCUS pair (closed window)
    - WHEN getCurrentWindowState is called
      - [PASS] THEN openFocusWindow should be null (window is closed)
  - GIVEN buffer with multiple FOCUS events before any UNFOCUS
    - WHEN getCurrentWindowState is called
      - [PASS] THEN openFocusWindow should be the last FOCUS event
  - GIVEN buffer with multiple FOCUS+UNFOCUS pairs and open FOCUS at end
    - WHEN getCurrentWindowState is called
      - [PASS] THEN openFocusWindow should be the last FOCUS event
  - GIVEN buffer with only UNFOCUS events
    - WHEN UNFOCUS is enqueued (will be dropped but test the state anyway)
      - [PASS] THEN UNFOCUS should be dropped
      - WHEN getCurrentWindowState is called on empty buffer
        - [PASS] THEN openFocusWindow should be null
  - GIVEN buffer with single FOCUS event
    - WHEN getCurrentWindowState is called
      - [PASS] THEN openFocusWindow should have correct properties
      - [PASS] THEN openFocusWindow should not be null
