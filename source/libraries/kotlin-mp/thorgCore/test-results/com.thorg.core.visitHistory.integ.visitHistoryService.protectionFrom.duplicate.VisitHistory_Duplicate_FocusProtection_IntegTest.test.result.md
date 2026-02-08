---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.duplicate.VisitHistory_Duplicate_FocusProtection_IntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- VisitHistory_Duplicate_FocusProtection_IntegTest
  - Duplicate focus protection
    - GIVEN a note with FOCUS
      - WHEN we try to record another FOCUS event
        - [PASS] THEN the duplicate FOCUS should be ignored, keeping only 1 pair with the first focus
    - GIVEN a note with no visit history
      - WHEN we record a FOCUS event on empty history
        - [PASS] THEN the FOCUS should be recorded (not ignored) as 1 pair
