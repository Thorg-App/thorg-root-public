---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.minVisitThreshold.VisitHistory_MinVisitedThreshold_Default_IntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- Min-visitation time regular threshold testing
  - WHEN different note got FOCUS event before min visitation threshold was up
    - [PASS] THEN the first note should not have any recorded pairs
    - [PASS] THEN the second note should have 1 pair recorded
  - [PASS] WHEN the note got unfocus event before min visitation threshold was up THEN we should not record the pair
  - [PASS] WHEN user rapidly switches between 10 notes (Tab Surfer) THEN only notes paused >= 250ms are recorded
