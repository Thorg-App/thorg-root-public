---
spec: "com.thorg.core.visitHistory.unit.visitSequenceBuffer.VisitSequenceBuffer_GetAndRemoveClosedFocusWindows_Test"
status: PASSED
total: 22
passed: 22
failed: 0
skipped: 0
---

- VisitSequenceBuffer.getAndRemoveClosedFocusWindows
  - GIVEN an empty buffer
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should remain empty
      - [PASS] THEN should return empty list
  - GIVEN buffer with FOCUS but no UNFOCUS
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should still contain the FOCUS event
      - [PASS] THEN should return empty list (no closed windows)
  - GIVEN buffer with FOCUS+UNFOCUS pairs for different notes
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should be empty
      - [PASS] THEN should return two closed windows
      - [PASS] THEN windows should be for correct notes
  - GIVEN buffer with events at same timestamp
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should be empty
      - [PASS] THEN should create valid closed window (zero duration)
  - GIVEN buffer with mixed closed and open windows
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should contain only the open FOCUS
      - [PASS] THEN should return one closed window
  - GIVEN buffer with multiple FOCUS events before UNFOCUS (same note)
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should be empty (all events in range removed)
      - [PASS] THEN should match earliest FOCUS with UNFOCUS
  - GIVEN buffer with multiple FOCUS+UNFOCUS pairs for same note
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should be empty
      - [PASS] THEN should return two closed windows
      - [PASS] THEN windows should be ordered by focus timestamp
  - GIVEN buffer with single FOCUS+UNFOCUS pair
    - WHEN getAndRemoveClosedFocusWindows is called
      - [PASS] THEN buffer should be empty after removal
      - [PASS] THEN closed window should have correct properties
      - [PASS] THEN should return one closed window
  - GIVEN calling getAndRemoveClosedFocusWindows multiple times
    - WHEN called first time
      - [PASS] THEN should return one window
      - WHEN called second time on same buffer
        - [PASS] THEN buffer should remain empty
        - [PASS] THEN should return empty list (already removed)
