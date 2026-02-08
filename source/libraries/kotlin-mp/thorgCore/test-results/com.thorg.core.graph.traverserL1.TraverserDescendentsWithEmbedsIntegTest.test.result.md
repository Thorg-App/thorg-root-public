---
spec: "com.thorg.core.graph.traverserL1.TraverserDescendentsWithEmbedsIntegTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- GIVEN a note hierarchy with embeds similar to bug report [BUG-stale-state-when-getting-descendents](thorg://notes/jyqc6lctexeh2aa0mj8zwyu)
  - WHEN transcluded note is updated
    - THEN descendentsWithEmbeds should return updated content
      - [PASS] direct note query should also return updated content
      - [PASS] should contain all expected notes
      - [PASS] should contain embedded notes
      - [PASS] should have updated content for modified transcluded note
      - [PASS] should return target note first
- GIVEN hierarchy like in [DescendentsWithEmbedsTraverser](thorg://notes/n2ofbfkzog3oroq1ixbfit6) diagram
  - WHEN we get descendentsWithEmbeds
    - [PASS] Finally right side of the tree is explored
    - [PASS] H3-I does not follow embeds as its in descendent tree, imidiate children follow embeds
    - [PASS] There is no extra elements or duplicates
    - [PASS] We should have DFS order hence descendents of h3i are followed by its children
    - [PASS] embeds follow top level note
    - [PASS] top level note is first
