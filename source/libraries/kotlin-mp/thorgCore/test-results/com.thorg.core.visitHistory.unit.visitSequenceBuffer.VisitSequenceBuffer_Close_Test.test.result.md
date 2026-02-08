---
spec: "com.thorg.core.visitHistory.unit.visitSequenceBuffer.VisitSequenceBuffer_Close_Test"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- VisitSequenceBuffer.close
  - Close with note switching scenario
    - WHEN close is called
      - [PASS] THEN buffer should contain auto-unfocus for note-1 and final unfocus for note-2
      - [PASS] THEN should inject UNFOCUS for currently open note (note-2)
  - GIVEN buffer WHEN close is called with time progression
    - WHEN time advances and close is called
      - [PASS] THEN injected UNFOCUS should have current time (not focus time)
      - [PASS] THEN session duration should be (closeTime - focusTime)
  - GIVEN buffer after getAndRemoveClosedFocusWindows
    - WHEN close is called on empty buffer
      - [PASS] THEN should remain empty (nothing to close)
  - GIVEN buffer with closed window (FOCUS+UNFOCUS)
    - WHEN close is called
      - [PASS] THEN last event should still be original UNFOCUS
      - [PASS] THEN should not inject additional UNFOCUS (window already closed)
  - GIVEN buffer with multiple closed windows and open focus
    - WHEN close is called
      - [PASS] THEN last event should be UNFOCUS for note-3
      - [PASS] THEN should inject UNFOCUS only for open focus (note-3)
  - GIVEN buffer with open FOCUS
    - WHEN close is called
      - [PASS] THEN UNFOCUS timestamp should be current time
      - [PASS] THEN last event should be UNFOCUS
      - [PASS] THEN no open focus window should exist after close
      - [PASS] THEN should inject UNFOCUS event
  - GIVEN empty buffer
    - WHEN close is called
      - [PASS] THEN buffer should remain empty (no unfocus to inject)
      - [PASS] THEN no open focus window should exist
  - Multiple FOCUS events for same note
    - WHEN close is called
      - [PASS] THEN last event should be UNFOCUS for the note
      - [PASS] THEN should inject one UNFOCUS for the open focus
