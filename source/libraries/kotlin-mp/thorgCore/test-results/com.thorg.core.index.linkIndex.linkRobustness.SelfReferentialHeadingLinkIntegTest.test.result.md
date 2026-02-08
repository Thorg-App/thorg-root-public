---
spec: "com.thorg.core.index.linkIndex.linkRobustness.SelfReferentialHeadingLinkIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- Self-Referential Link self referenced heading: A.md contains [[#heading-link]]
  - [PASS] A.md should have an incoming backlink from itself with the correct anchor
  - [PASS] A.md should have an outgoing link to itself with the correct anchor
  - [PASS] Link should resolve to A.md (itself) with the correct anchor
  - [PASS] UnresolvedLinksIndex should be empty after successful resolution
  - WHEN the self-referential link is removed from A.md
    - [PASS] THEN A.md should have no incoming backlinks (from itself for that link)
    - [PASS] THEN A.md should have no outgoing links
    - THEN all relevant link indexes should be empty
      - [PASS] IncomingBacklinksIndex should be empty
      - [PASS] OutgoingLinksIndex should be empty
      - [PASS] UnresolvedLinksIndex should be empty
