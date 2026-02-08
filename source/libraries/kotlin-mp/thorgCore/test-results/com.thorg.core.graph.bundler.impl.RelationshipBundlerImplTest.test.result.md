---
spec: "com.thorg.core.graph.bundler.impl.RelationshipBundlerImplTest"
status: PASSED
total: 13
passed: 13
failed: 0
skipped: 0
---

- RelationshipBundlerImpl
  - basic single direction relationship
    - [PASS] should create correct outgoing relationships for Origin -> A
  - bidirectional wiki-link relationship (A <-> B)
    - [PASS] should create separate bundled relationships for both directions
  - complex multi-path scenarios
    - [PASS] should handle multiple paths to same node and select shortest distance
  - empty relationship scenarios
    - [PASS] should handle isolated node with no connections gracefully
  - forward/backward relationship deduplication
    - [PASS] should drop backward relationship when forward relationship exists for same EvaluatedNoteLink
    - [PASS] should handle null EvaluatedNoteLink gracefully
    - [PASS] should keep both relationships when they have different EvaluatedNoteLink instances
  - incoming link types
    - [PASS] should flip UNNAMED_WIKI_LINK_INCOMING and preserve traversal direction
  - mixed link types in bidirectional relationships
    - [PASS] should create separate BundledRelationship objects for different link types
  - multiple relationships between same nodes
    - [PASS] should group different relationship types into single BundledRelationship
  - origin node distance calculation
    - [PASS] should calculate correct shortest distances from origin
  - step deduplication
    - [PASS] should deduplicate identical steps from multiple arrival paths
  - wiki-link with incoming backlink scenario
    - [PASS] should handle A -wiki-link> B and B -incoming-wiki-link> A correctly
