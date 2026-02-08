---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.close.VisitHistoryService_Close_IntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- VisitHistoryService_Close_IntegTest
  - WHEN we close the kernel without UNFOCUS event from note
    - [PASS] Restart the kernel
    - [PASS] THEN the pair should have the correct focus timestamp
    - [PASS] THEN the unfocus should have been timestamped in last minute
    - [PASS] THEN we should record 1 pair (FOCUS + auto-UNFOCUS on close)
    - WHEN we close the kernel again AND restart it
      - [PASS] THEN we should still have 1 pair for the note
