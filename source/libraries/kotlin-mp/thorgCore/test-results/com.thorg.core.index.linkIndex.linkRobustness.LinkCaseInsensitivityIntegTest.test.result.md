---
spec: "com.thorg.core.index.linkIndex.linkRobustness.LinkCaseInsensitivityIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- Case Sensitivity in Links vs. Note Names
  - [PASS] Origin1's link [[notename]] should resolve to NoteName.md
  - [PASS] Origin2's link [[NoteName]] should resolve to NoteName.md
  - [PASS] Origin3's link [[NOTENAME]] should resolve to NoteName.md
  - [PASS] UnresolvedLinksIndex should be empty
  - [PASS] target note NoteName.md should have incoming backlinks from all three origins
