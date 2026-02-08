---
spec: "com.thorg.core.index.linkIndex.modification.rename.RenameNoteMakesPreviouslyUnresolvedLinkResolvableIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- Test Case: Rename a note that makes a previously unresolved link resolvable
  - [PASS] THEN UnresolvedLinksIndex should no longer track the link from origin.md to 'non-existent' as unresolved for this origin
  - [PASS] THEN the link in origin.md should become resolved to the renamed note ('non-existent.md')
  - [PASS] THEN the renamed note ('non-existent.md') should have an incoming backlink from origin.md
  - [PASS] THEN the renamed note should have the new name 'non-existent' and its original ID
  - [PASS] initial state: origin.md should have an unresolved link to 'non-existent'
