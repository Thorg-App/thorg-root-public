---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.EmptySpaceInQueryPrioritizesVisitedDataIntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- WHEN using empty query (space) ' '
  - WHEN we search under hierarchy with empty query
    - [PASS] n1 not having visit event should come last
    - [PASS] n2 being visited last should come at top
    - [PASS] n3 being visited before n2 should come second
    - [PASS] should have 3 results
  - When a couple regular notes have updated visited history
    - [PASS] THEN should fill out the requested size
    - unvisited notes testing
      - [PASS] THEN all unvisited notes should have lastVisitedMillis of 0
      - [PASS] THEN unvisited notes should have expected count
    - visit date testing
      - [PASS] THEN those notes should come out on top in the order of most recently visited
  - empty query works with timestamp cut offs
    - [PASS] should include note with visit after cut off
    - [PASS] should not include note with visit before cut off
