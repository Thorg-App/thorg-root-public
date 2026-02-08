---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_AutoUnfocus_Test"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- SingleIterationProcessor - Auto-unfocus functionality
  - Note-switch auto-unfocus
    - GIVEN a focused note
      - WHEN a different note is focused without unfocusing the first
        - [PASS] THEN note1 should have auto-UNFOCUS injected at note2 focus time
        - [PASS] THEN note2 should have FOCUS+UNFOCUS pair
    - GIVEN a focused note that is manually unfocused
      - WHEN note is unfocused, then another note is focused
        - [PASS] THEN note1 should have manual UNFOCUS (no auto-unfocus on note switch)
        - [PASS] THEN note2 should not be written (no UNFOCUS yet)
    - GIVEN rapid note switching (3 notes)
      - WHEN user rapidly switches between notes without unfocusing
        - [PASS] THEN note1 should have auto-UNFOCUS at note2 focus time
        - [PASS] THEN note2 should have auto-UNFOCUS at note3 focus time
        - [PASS] THEN note3 should have FOCUS+UNFOCUS
  - TTL-based auto-unfocus
    - GIVEN a focused note
      - WHEN the note is focused and TTL expires
        - [PASS] THEN an auto-UNFOCUS should be injected at TTL expiry time
    - GIVEN a focused note just under TTL threshold
      - WHEN processOnce is called just before TTL expires
        - [PASS] THEN no auto-UNFOCUS should be injected yet
    - GIVEN a focused note with manual UNFOCUS before TTL
      - WHEN the note is manually unfocused before TTL expires
        - [PASS] THEN only manual UNFOCUS should be written (no auto-UNFOCUS)
