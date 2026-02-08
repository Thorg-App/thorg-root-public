---
spec: "com.thorg.core.graph.bundler.RelationshipBundlerIntegTest"
status: PASSED
total: 28
passed: 28
failed: 0
skipped: 0
---

- RelationshipBundler
  - Basic relationship bundling
    - Node A bundled relationships
      - [PASS] should have node A
      - [PASS] should have outgoing relationships to B
      - [PASS] should have shortest distance 1
      - [PASS] should not be marked as origin
    - Node B bundled relationships
      - [PASS] should have no outgoing relationships
      - [PASS] should have node B
      - [PASS] should have shortest distance 2
    - Origin node bundled relationships
      - [PASS] should be marked as origin
      - [PASS] should have origin node
      - [PASS] should have outgoing relationships to A
      - [PASS] should have shortest distance 0
      - [PASS] should have some outgoing relationships
    - [PASS] should have expected number of nodes
    - [PASS] should include all expected nodes
  - Forward/backward relationship deduplication
    - [PASS] should calculate correct shortest distances
    - [PASS] should drop backward relationship A→C and keep forward relationship C→A
    - [PASS] should have expected number of nodes
    - [PASS] should include all expected nodes
    - [PASS] should maintain other expected relationships
  - Multi-origin relationship bundling
    - Multiple origins behavior
      - [PASS] should mark both origins correctly
    - Node X with multiple incoming relationships
      - [PASS] should have node X
      - [PASS] should have shortest distance 1
      - [PASS] should have single outgoing relationship to Y
    - Node Y reachable from multiple origins
      - [PASS] should have node Y
      - [PASS] should have shortest distance 2
    - [PASS] should have expected number of nodes
  - Shortest distance calculation with multiple paths
    - [PASS] should calculate shortest distance correctly
    - [PASS] should have outgoing relationships from A, B, and Intermediate to C
