---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_Duplicate_Test"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- SingleIterationProcessor - Duplicate event protection
  - Duplicate FOCUS events
    - GIVEN a processor with a focused note
      - WHEN a second FOCUS event arrives for the same note
        - [PASS] THEN only one pair should be written (using earliest FOCUS)
    - GIVEN a processor with no focused note
      - WHEN a FOCUS event arrives on empty history
        - [PASS] THEN the pair should be written
  - Duplicate UNFOCUS events
    - GIVEN a processor with a FOCUS+UNFOCUS pair
      - WHEN a second UNFOCUS event arrives after the first
        - [PASS] THEN only one pair should be written (using first UNFOCUS)
  - Interleaved events for multiple notes
    - GIVEN a processor with events for 2 notes
      - WHEN events are interleaved correctly
        - [PASS] THEN no duplicate pairs should exist
        - [PASS] THEN note1 should have one pair (FOCUS + auto-UNFOCUS)
        - [PASS] THEN note2 should have one pair (FOCUS + UNFOCUS)
  - Multiple processOnce calls
    - GIVEN a processor with a FOCUS+UNFOCUS pair already processed
      - WHEN processOnce is called multiple times
        - [PASS] THEN pairs should only be written once
  - Out-of-order timestamp rejection
    - GIVEN a processor that has processed an event at time 10000
      - WHEN an event with earlier timestamp arrives after processing
        - [PASS] THEN only the first note's pair should be written
        - [PASS] THEN the out-of-order event should be rejected
    - GIVEN an empty processor
      - WHEN FOCUS and UNFOCUS have equal timestamps
        - [PASS] THEN no pair should be written (0ms session below 1ms threshold)
