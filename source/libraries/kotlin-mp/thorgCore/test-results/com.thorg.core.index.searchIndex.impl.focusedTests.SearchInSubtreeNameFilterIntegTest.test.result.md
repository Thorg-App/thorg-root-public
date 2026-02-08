---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.SearchInSubtreeNameFilterIntegTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- GIVEN workspace with pre set notes
  - when inSubtreeNameFilter matches middle segment of note path
    - [PASS] returns only notes that start with the hierarchy filter, not notes containing it in middle
  - when searching for note that exactly matches the inSubtreeNameFilter
    - [PASS] also returns child notes of the matching parent
    - [PASS] returns the parent note itself when it matches search criteria
  - when searching note content with inSubtreeNameFilter
    - [PASS] returns all notes matching content search when no hierarchy filter is set
    - [PASS] returns empty when hierarchy filter excludes all notes containing search term
    - [PASS] returns notes that match both content search and hierarchy filter
  - when searching with 'tech' query string
    - [PASS] returns all matching notes across all hierarchies when no inSubtreeNameFilter is set
    - [PASS] returns all notes under hierarchy when searchString is empty but inSubtreeNameFilter is set
    - [PASS] returns all notes under hierarchy when searchString is single space but inSubtreeNameFilter is set
    - [PASS] returns empty results when inSubtreeNameFilter points to non-existent hierarchy
    - [PASS] returns only notes from research hierarchy when inSubtreeNameFilter='research'
    - [PASS] returns only notes within specified hierarchy when inSubtreeNameFilter is set
