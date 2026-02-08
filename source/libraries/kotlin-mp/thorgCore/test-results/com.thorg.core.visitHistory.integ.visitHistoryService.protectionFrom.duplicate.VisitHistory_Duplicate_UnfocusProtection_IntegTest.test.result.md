---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.duplicate.VisitHistory_Duplicate_UnfocusProtection_IntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- VisitHistory_Duplicate_UnfocusProtection_IntegTest
  - Duplicate unfocus protection
    - GIVEN a note with FOCUS event
      - WHEN we record a valid UNFOCUS event
        - [PASS] THEN the UNFOCUS should be recorded (not ignored) as 1 pair
    - GIVEN a note with FOCUS followed by UNFOCUS
      - WHEN we try to record another UNFOCUS event
        - [PASS] THEN the duplicate UNFOCUS should be ignored, keeping only 1 pair
    - GIVEN a note with no visit history
      - WHEN we record an UNFOCUS event on empty history
        - [PASS] THEN the UNFOCUS should NOT be recorded (did not have matching focus)
    - GIVEN a note with only UNFOCUS (no prior FOCUS)
      - WHEN we try to record another UNFOCUS event
        - [PASS] Still 0 pairs as unfocus are ignored without focus.
