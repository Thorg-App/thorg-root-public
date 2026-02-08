---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.AncestorTitleSearchIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- Search by ancestor title
  - GIVEN 3-level hierarchy: grandparent.parent.child with distinct titles
    - [PASS] WHEN searching child title THEN should find child note
    - [PASS] WHEN searching grandparent title THEN should find child note
    - [PASS] WHEN searching parent title THEN should find child note
  - GIVEN hierarchy with stub ancestor (no grandparent.md file)
    - [PASS] WHEN searching stub ancestor name THEN should find child via TITLE_WITH_ANCESTORS
  - GIVEN multiple children with same ancestor
    - [PASS] WHEN searching ancestor title THEN should find all children
