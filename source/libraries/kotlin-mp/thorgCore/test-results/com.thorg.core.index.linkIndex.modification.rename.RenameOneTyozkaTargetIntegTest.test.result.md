---
spec: "com.thorg.core.index.linkIndex.modification.rename.RenameOneTyozkaTargetIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- GIVEN origin links to two Tyozka targets ([[target]] -> vault1/target.md, vault2/target.md)
  - WHEN one Tyozka target (vault1/target.md) is renamed to vault1/new-name.md
    - [PASS] THEN UnresolvedLinksIndex should be empty as the link [[target]] still resolves to vault2/target.md
    - [PASS] THEN origin note's link [[target]] should resolve only to the remaining target (vault2/target.md)
    - [PASS] THEN the remaining target note (vault2/target.md) should still have its backlink from origin, and this backlink should now only point to vault2/target.md
    - [PASS] THEN the renamed note (vault1/new-name.md) should have no incoming backlinks from the origin note for the link [[target]]
  - [PASS] initial state should be correct: origin links to both targets, and both targets have backlinks reflecting this
