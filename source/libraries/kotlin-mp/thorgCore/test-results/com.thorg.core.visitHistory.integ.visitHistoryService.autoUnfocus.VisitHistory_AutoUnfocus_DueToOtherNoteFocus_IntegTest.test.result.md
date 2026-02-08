---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus.VisitHistory_AutoUnfocus_DueToOtherNoteFocus_IntegTest"
status: PASSED
total: 1
passed: 1
failed: 0
skipped: 0
---

- VisitHistory_AutoUnfocus_DueToOtherNoteFocus_IntegTest
  - Auto unfocus
    - Auto Unfocus scenario: when some other note is focused
      - GIVEN 2 notes with 1st note having a single focus event (without unfocus)
        - WHEN we focus the second note without unfocusing the first
          - [PASS] THEN the first note should have an auto-unfocus (at the time of the 2nd note focus)
