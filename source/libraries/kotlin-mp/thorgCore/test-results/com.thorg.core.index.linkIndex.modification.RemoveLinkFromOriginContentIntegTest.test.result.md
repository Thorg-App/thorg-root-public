---
spec: "com.thorg.core.index.linkIndex.modification.RemoveLinkFromOriginContentIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- RemoveLinkFromOriginContentIntegTest
  - WHEN we remove a link from origin NOTE
    - [PASS] THEN connection associated with another link that stayed in the note remain
    - [PASS] THEN connections associated with removed link are removed
