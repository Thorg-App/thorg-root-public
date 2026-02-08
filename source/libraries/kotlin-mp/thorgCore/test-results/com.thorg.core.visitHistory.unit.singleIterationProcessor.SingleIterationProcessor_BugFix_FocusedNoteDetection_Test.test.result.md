---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_BugFix_FocusedNoteDetection_Test"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- AGAINST BUG: Currently focused note detection
  - GIVEN FOCUS followed by UNFOCUS, then new FOCUS for different note
    - [PASS] SHOULD correctly identify B as focused (not inject duplicate unfocus for A)
  - GIVEN TTL auto-unfocus scenario with already unfocused note
    - [PASS] SHOULD NOT inject TTL auto-unfocus for A (A already manually unfocused)
  - GIVEN buffer with FOCUS+UNFOCUS pair
    - [PASS] SHOULD NOT inject duplicate UNFOCUS for A (A already unfocused)
    - [PASS] SHOULD return null for getCurrentBufferSessionNoteId (A is unfocused)
  - GIVEN empty buffer after all events processed
    - [PASS] SHOULD return null when buffer is empty (all events processed)
  - GIVEN multiple FOCUS+UNFOCUS pairs in buffer
    - [PASS] SHOULD return note-C as currently focused (only one without UNFOCUS after)
