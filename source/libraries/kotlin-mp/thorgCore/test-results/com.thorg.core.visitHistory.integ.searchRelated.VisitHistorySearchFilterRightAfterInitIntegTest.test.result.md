---
spec: "com.thorg.core.visitHistory.integ.searchRelated.VisitHistorySearchFilterRightAfterInitIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- VisitHistorySearchFilterRightAfterInitIntegTest
  - WHEN we just initialized without modification to the files
    - WHEN we filter by visit date
      - [PASS] search with filtering criteria matching note 1
      - [PASS] search with filtering criteria matching note 2
