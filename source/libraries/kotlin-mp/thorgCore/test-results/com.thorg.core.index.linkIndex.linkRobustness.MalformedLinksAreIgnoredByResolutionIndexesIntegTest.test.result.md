---
spec: "com.thorg.core.index.linkIndex.linkRobustness.MalformedLinksAreIgnoredByResolutionIndexesIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- Scenario: Links like [[]], ![[]], # (empty tag), [[ ]] (target is whitespace)Expected: Graceful handling – all of these should NOT show up resolved, or unresolved indexes, they should not be seen as links.
  - [PASS] THEN the global link indexes should remain empty or unaffected by these malformed constructs
  - [PASS] THEN the note itself should report no outgoing links (resolved, unresolved, or total)
