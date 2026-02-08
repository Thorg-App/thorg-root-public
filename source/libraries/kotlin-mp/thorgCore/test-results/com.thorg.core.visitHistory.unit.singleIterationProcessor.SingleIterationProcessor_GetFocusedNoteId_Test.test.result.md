---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_GetFocusedNoteId_Test"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- SingleIterationProcessor - getFocusedNoteId
  - After processing with threshold filtering
    - (1) GIVEN a processor with 250ms threshold
      - WHEN a note is focused for above threshold and remains open
        - [PASS] THEN should still be focused after processing
    - GIVEN a processor with 250ms threshold
      - WHEN a note is focused for less than threshold then unfocused
        - [PASS] THEN should be focused before processing
        - [PASS] THEN should not be focused after processing (discarded)
  - Complex scenario: multiple notes with processing
    - GIVEN a processor with 250ms threshold
      - WHEN multiple notes are focused/unfocused with various durations
        - [PASS] THEN note3 should be focused before processing
        - [PASS] THEN note3 should still be focused after processing
  - Empty buffer
    - GIVEN a processor with no events
      - WHEN getFocusedNoteId is called
        - [PASS] THEN should return null
  - FOCUS followed by UNFOCUS
    - GIVEN a processor with FOCUS then UNFOCUS
      - WHEN getFocusedNoteId is called
        - [PASS] THEN should return null (no open window)
  - Multiple FOCUS events (note switching)
    - GIVEN a processor with three FOCUS events
      - WHEN getFocusedNoteId is called
        - [PASS] THEN should return the third note (latest)
    - GIVEN a processor with two FOCUS events
      - WHEN a second note is focused
        - [PASS] THEN should return the second note (latest)
  - Same note refocused
    - GIVEN a processor with same note focused twice
      - WHEN same note is focused, unfocused, then focused again
        - [PASS] THEN should be focused after refocus
        - [PASS] THEN should not be focused after unfocus
  - Single FOCUS event
    - GIVEN a processor with one FOCUS event
      - WHEN getFocusedNoteId is called
        - [PASS] THEN should return the focused note id
