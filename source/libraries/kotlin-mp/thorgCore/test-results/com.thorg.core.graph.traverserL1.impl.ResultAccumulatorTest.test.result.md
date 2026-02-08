---
spec: "com.thorg.core.graph.traverserL1.impl.ResultAccumulatorTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- GIVEN accumulator with duplicate final steps of different path lengths
  - WHEN buildResult
    - [PASS] THEN deduplication keeps exactly one path
    - [PASS] THEN the kept path is the shortest (1 step)
- GIVEN accumulator with non-origin note
  - WHEN buildResult
    - [PASS] THEN non-origin node has isOriginNote = false
- GIVEN accumulator with origin note arrival
  - WHEN buildResult
    - [PASS] THEN origin node has isOriginNote = true
- GIVEN accumulator with paths having different final step identities
  - WHEN buildResult
    - [PASS] THEN both paths are preserved because they have different final step identities
- GIVEN accumulator with single arrival
  - WHEN buildResult
    - [PASS] THEN result has one node
- GIVEN accumulator with single path to node
  - WHEN buildResult
    - [PASS] THEN no deduplication occurs and path is preserved
- GIVEN accumulator with traversal time
  - WHEN buildResult with traversalTimeMs = 42
    - [PASS] THEN metadata has correct totalNodesDiscovered
    - [PASS] THEN metadata has correct traversalTimeMs
