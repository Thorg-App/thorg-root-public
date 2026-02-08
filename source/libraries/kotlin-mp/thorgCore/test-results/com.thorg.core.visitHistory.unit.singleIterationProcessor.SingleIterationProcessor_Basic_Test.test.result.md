---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_Basic_Test"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- SingleIterationProcessor - Basic functionality
  - (1) GIVEN an empty processor
    - WHEN only a FOCUS event is enqueued (no UNFOCUS)
      - [PASS] THEN buffer should not be empty
      - [PASS] THEN getCurrentBufferSessionNoteId should return the focused note
      - [PASS] THEN no pairs should be written
  - (2) GIVEN an empty processor
    - WHEN multiple FOCUS+UNFOCUS pairs for different notes are processed
      - [PASS] THEN 2 pairs should be written in order
  - (3) GIVEN an empty processor
    - WHEN an UNFOCUS event arrives without a corresponding FOCUS
      - [PASS] THEN buffer should be empty (orphan UNFOCUS removed)
      - [PASS] THEN no pairs should be written
  - GIVEN an empty processor
    - WHEN a FOCUS+UNFOCUS pair is enqueued and processed
      - [PASS] THEN buffer should be empty
      - [PASS] THEN one pair should be written
