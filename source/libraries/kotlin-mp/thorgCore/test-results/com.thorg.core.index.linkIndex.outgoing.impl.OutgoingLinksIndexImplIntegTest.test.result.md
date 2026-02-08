---
spec: "com.thorg.core.index.linkIndex.outgoing.impl.OutgoingLinksIndexImplIntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- OutgoingLinksIndexImplIntegTest
  - GIVEN note A embeds note B (similar to bug scenario)
    - WHEN embedded note B is updated
      - THEN getting outgoing links from A should reflect B's updated content
        - [PASS] direct query should return updated content for B
        - [PASS] origin note in link should still be A
        - [PASS] should contain embed link from A to B
        - [PASS] when resolving target notes through DirectTargets, should get updated content
    - WHEN origin note A is updated
      - THEN origin note in OutgoingLinksIndex should have updated content
        - [PASS] direct query should return updated content for A
        - [PASS] origin note in EvaluatedNoteLink should have updated content (this might fail due to stale data)
        - [PASS] should still contain embed link from A to B
  - GIVEN two notes where source links to target
    - WHEN source note content is updated
      - THEN origin note in OutgoingLinksIndex should have updated content
        - [PASS] direct query should return updated content
        - [PASS] origin note in EvaluatedNoteLink should have updated content (this might fail due to stale data)
        - [PASS] should still contain the link from source to target
