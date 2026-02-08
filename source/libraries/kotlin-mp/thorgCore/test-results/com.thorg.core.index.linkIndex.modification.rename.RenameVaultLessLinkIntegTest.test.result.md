---
spec: "com.thorg.core.index.linkIndex.modification.rename.RenameVaultLessLinkIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- We start out with one note pointing to a target
  - WHEN we rename the link
    - [PASS] Previous target should not have backlinks
    - [PASS] There should be no unresovled entries
    - [PASS] We should point to updated target
  - [PASS] sanity check that links are as expected
