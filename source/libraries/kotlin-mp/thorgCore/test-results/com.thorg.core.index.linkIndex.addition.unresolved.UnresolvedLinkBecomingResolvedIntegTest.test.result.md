---
spec: "com.thorg.core.index.linkIndex.addition.unresolved.UnresolvedLinkBecomingResolvedIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- UnresolvedLinkBecomingResolvedIntegTest
  - WHEN we add an unresolved vault-less link
    - [PASS] THEN origin should contain unresolved link as expected
    - WHEN matching target is added
      - [PASS] Origin does not have any unresolved links
      - [PASS] Unresolved index is cleaned up
  - WHEN you add unresolved fully qualified (with vault) link
    - [PASS] THEN the link from origin starts out as unresovled
    - WHEN we add matching note in the right vault
      - [PASS] THEN target added has backlink from origin
      - [PASS] THEN the link from origin is resolved
    - WHEN we add matching note name but in wrong vault
      - [PASS] THEN target in wrong vault has no backlinks
      - [PASS] THEN the link from origin remains as unresovled
