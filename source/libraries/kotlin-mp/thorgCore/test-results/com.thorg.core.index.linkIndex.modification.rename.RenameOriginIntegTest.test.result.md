---
spec: "com.thorg.core.index.linkIndex.modification.rename.RenameOriginIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- We start out with 1 origin pointing to 2 targets
  - We rename the origin note (delete it and add it again with different name)
    - Sanity check that the origin that was renamed is searchable
      - [PASS] Should be in name index
      - [PASS] Should be retrievable by id
      - [PASS] Should be searchable by id
    - [PASS] The target notes should have origin with new name
    - [PASS] Updated origin note should point to targets
