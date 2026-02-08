---
spec: "com.thorg.core.index.linkIndex.backlink.impl.IncomingBacklinksIndexImplTest"
status: PASSED
total: 16
passed: 16
failed: 0
skipped: 0
---

- IncomingBacklinksIndexImplTest
  - GIVEN multiple notes linking to same target
    - WHEN one source note is updated
      - THEN target should have backlinks from both sources with correct content
        - [PASS] non-updated source should have original content in backlink
        - [PASS] should have backlinks from both sources
        - [PASS] updated source should have updated content in backlink
  - GIVEN note A embeds note B (similar to bug scenario)
    - WHEN origin note A is updated
      - THEN getting backlinks to B should reflect A's updated content
        - [PASS] direct query should return updated content for A
        - [PASS] origin note in backlink should have updated content (this might fail due to stale data)
        - [PASS] should contain embed backlink from A to B
    - WHEN target note B is updated
      - THEN getting backlinks to B should still work correctly
        - [PASS] direct query should return updated content for B
        - [PASS] should still contain embed backlink from A to B
        - [PASS] when resolving target notes through DirectTargets, should get updated content
  - GIVEN note with link that gets changed to different target
    - WHEN source note is updated to link to different target
      - THEN backlinks should be updated correctly
        - [PASS] backlink should have updated content
        - [PASS] should have backlink to new target
        - [PASS] should have no backlinks to original target
  - GIVEN note with link that gets removed
    - WHEN source note is updated to remove the link
      - THEN target should have no backlinks from source
        - [PASS] should have no backlinks to target
  - GIVEN two notes where source links to target
    - WHEN source note content is updated
      - THEN target note in IncomingBacklinksIndex should have updated backlink content
        - [PASS] direct query should return updated content
        - [PASS] origin note in backlink should have updated content (this might fail due to stale data)
        - [PASS] should contain the backlink from source to target
