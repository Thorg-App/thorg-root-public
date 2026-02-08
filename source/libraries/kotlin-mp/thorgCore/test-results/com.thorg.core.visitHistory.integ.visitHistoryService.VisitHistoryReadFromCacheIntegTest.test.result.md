---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.VisitHistoryReadFromCacheIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- VisitHistoryReadFromCacheIntegTest
  - TEST: able to get visit history pair from cache after initialization
    - Sanity check
      - [PASS] note exists
    - WHEN we call for known pair
      - [PASS] has correct unfocus timestamp
      - [PASS] it is not null
  - TEST: to get visit history pair from cache after write
    - WHEN we wrote additional pair to visit history
      - [PASS] THEN new pair should be in cache
