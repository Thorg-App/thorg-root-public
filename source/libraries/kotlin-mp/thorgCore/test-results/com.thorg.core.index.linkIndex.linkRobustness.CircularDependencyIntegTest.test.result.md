---
spec: "com.thorg.core.index.linkIndex.linkRobustness.CircularDependencyIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- Circular Dependencies: A.md contains [[B]], B.md contains [[A]]
  - [PASS] Note A should correctly resolve its link to Note B and have correct backlinks
  - [PASS] Note B should correctly resolve its link to Note A and have correct backlinks
  - [PASS] UnresolvedLinksIndex should be empty after successful resolution
