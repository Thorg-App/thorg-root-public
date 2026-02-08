---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_MinVisitThreshold_Test"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- SingleIterationProcessor - Minimum visit threshold
  - Basic threshold enforcement
    - (1) GIVEN a processor with 250ms threshold
      - WHEN a session is exactly at threshold (250ms)
        - [PASS] THEN one pair should be written
    - (2) GIVEN a processor with 250ms threshold
      - WHEN a session is above threshold (500ms)
        - [PASS] THEN one pair should be written
    - GIVEN a processor with 250ms threshold
      - WHEN a session is below threshold (100ms)
        - [PASS] THEN buffer should be empty (events discarded)
        - [PASS] THEN no pairs should be written
  - Override threshold per event
    - (1) GIVEN a processor with 250ms default threshold
      - WHEN a FOCUS event has 500ms threshold override
        - [PASS] THEN no pairs should be written (300ms < 500ms override)
    - GIVEN a processor with 250ms default threshold
      - WHEN a FOCUS event has 0ms threshold override (new note)
        - [PASS] THEN pair should be written (override threshold used)
  - Rapid tab surfing scenario
    - GIVEN a processor with 250ms threshold
      - WHEN user rapidly switches between 6 notes with varying durations
        - [PASS] THEN only notes meeting threshold should be written
        - [PASS] THEN total written pairs should be 3
  - Threshold with note-switch auto-unfocus
    - GIVEN a processor with 250ms threshold
      - WHEN note1 is focused for 100ms then note2 is focused for 300ms
        - [PASS] THEN note1 should not be written (below threshold)
        - [PASS] THEN note2 should be written (above threshold)
  - Zero duration sessions
    - GIVEN a processor with 0ms threshold override
      - WHEN FOCUS and UNFOCUS have same timestamp with 0ms override
        - [PASS] THEN pair should be written (0ms >= 0ms)
    - GIVEN a processor with 1ms threshold
      - WHEN FOCUS and UNFOCUS have same timestamp
        - [PASS] THEN no pairs should be written (0ms < 1ms)
