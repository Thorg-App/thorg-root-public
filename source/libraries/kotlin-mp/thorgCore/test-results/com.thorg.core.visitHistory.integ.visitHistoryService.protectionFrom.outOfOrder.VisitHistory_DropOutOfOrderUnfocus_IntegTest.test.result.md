---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.outOfOrder.VisitHistory_DropOutOfOrderUnfocus_IntegTest"
status: PASSED
total: 1
passed: 1
failed: 0
skipped: 0
---

- VisitHistory_DropOutOfOrderUnfocus_IntegTest
  - GIVEN 2 valid notes
    - WHEN we have note1 in focus
      - WHEN we receive out of order UNFOCUS for note2
        - AND finally enqueue a valid UNFOCUS for note1
          - [PASS] THEN the out of order UNFOCUS for note2 should be dropped, leaving only 1 valid pair for note1
