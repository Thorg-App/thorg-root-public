---
spec: "com.thorg.core.index.linkIndex.deletion.ResolvedUnresolvedResolvedIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- UNRESOLVED -> RESOLVED -> UNRESOLVED -> RESOLVED scenario
  - WHEN we add target noteB
    - AND WHEN later on we delete noteB
      - NOW we add note B back (a different ID note B)
        - [PASS] THEN links should resolve
      - [PASS] THEN links from A should go into unresolved state
      - [PASS] THEN there should NOT be any links left over in backlink index
    - [PASS] THEN links should resolve
  - [PASS] When we just added an origin note with a link it should have unresolved link
