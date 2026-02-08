---
spec: "com.thorg.core.index.linkIndex.modification.move.MoveTargetToDifferentVaultMakesLinkUnresolvedIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- Test Case: Move a target note to a different vault, becomes unresolved.
  - [PASS] THEN UnresolvedLinksIndex should track the link from origin.md to 'vault1/target' as unresolved
  - THEN the link '[[vault1/target]]' in origin note 'origin' should become unresolved
    - [PASS] Origin should have no resolved links
    - [PASS] Origin should have one unresolved link
    - [PASS] Unresolved link in 'origin' should point to 'vault1/target'
  - [PASS] THEN the moved target note (now in 'vault2') should have no incoming backlinks for the original link '[[vault1/target]]'
  - [PASS] THEN the moved target note should be in the new vault ('vault2') with its original ID and name
