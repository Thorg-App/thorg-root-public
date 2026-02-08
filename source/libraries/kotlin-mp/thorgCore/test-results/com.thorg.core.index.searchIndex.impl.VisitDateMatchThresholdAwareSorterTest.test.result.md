---
spec: "com.thorg.core.index.searchIndex.impl.VisitDateMatchThresholdAwareSorterTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- sortResultsByVisitDateWithinThreshold
  - GIVEN results with DIFFERENT scores outside threshold
    - WHEN sorted with a small threshold
      - [PASS] THEN score order is preserved because items are in different groups
  - GIVEN results with the same score AND the same visit date
    - WHEN sorted
      - [PASS] THEN the original order is preserved (stable sort)
  - GIVEN results with the same score but DIFFERENT visit dates
    - WHEN sorted
      - [PASS] THEN results are ordered by visit date descending (most recently visited first)
