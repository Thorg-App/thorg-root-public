---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.DescendantReindexOnTitleChangeIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- Descendant re-indexing on title change
  - GIVEN parent modified without title change
    - [PASS] THEN descendants NOT unnecessarily re-indexed (verify no errors occur)
  - GIVEN parent with children
    - [PASS] WHEN parent title changes THEN children re-indexed with new ancestor path
  - GIVEN stub with descendants
    - [PASS] WHEN real note created at stub path THEN descendants re-indexed
