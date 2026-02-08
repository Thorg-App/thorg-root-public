---
spec: "com.thorg.core.index.linkIndex.linkRobustness.SelfReferentialLinkWithNoteNameIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- Self-Referential Links: A.md contains [[A]]
  - [PASS] A.md should have an incoming backlink from itself
  - [PASS] A.md should have an outgoing link to itself
  - [PASS] Link should resolve to A.md (itself)
  - [PASS] UnresolvedLinksIndex should be empty after successful resolution
