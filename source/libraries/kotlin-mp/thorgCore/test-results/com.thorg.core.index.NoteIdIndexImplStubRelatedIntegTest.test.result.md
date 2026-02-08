---
spec: "com.thorg.core.index.NoteIdIndexImplStubRelatedIntegTest"
status: PASSED
total: 22
passed: 22
failed: 0
skipped: 0
---

- NoteIdIndexImplStubRelatedIntegTest
  - GIVEN a note with stubs in hierarchy prior to initialization
    - THEN we are able to get stub notes from note id index
      - [PASS] stub1 should be retrievable from note id index
      - [PASS] stub2 should be retrievable from note id index
    - THEN we can sanity test that the hierarchy has stubs and leaf node
      - [PASS] stub1 is stub
      - [PASS] stub1 parent is not a stub
      - [PASS] stub2 is stub
    - WHEN delete stub2 by deleting the leaf note
      - [PASS] Leaf note should be gone from note id index
      - [PASS] THEN note that replaced stub1 should have no children now
      - [PASS] THEN stub2 should not be in note id index
    - WHEN we delete stub1 note by adding a real note
      - [PASS] THEN stub1 should be gone from note id index after being replaced by real note
      - [PASS] THEN stub2 should have a real note as parent now
      - [PASS] THEN we should be able to get new real note from note id idx
  - GIVEN that we added stub hierarchy after initialization
    - WHEN we add a new hierarchy with stubs
      - THEN we are able to get stub notes from note id index
        - [PASS] post-init stub1 should be retrievable from note id index
        - [PASS] post-init stub2 should be retrievable from note id index
      - THEN we can sanity test that the hierarchy has stubs and leaf node
        - [PASS] postInitStub1 is stub
        - [PASS] postInitStub1 parent is not a stub
        - [PASS] postInitStub2 is stub
      - WHEN delete post-init stub2 by deleting the leaf note
        - [PASS] Leaf note should be gone from note id index
        - [PASS] THEN note that replaced post-init stub1 should have no children now
        - [PASS] THEN post-init stub2 should not be in note id index
      - WHEN we delete post-init stub1 note by adding a real note (replace stub with note)
        - [PASS] THEN post-init stub1 should be gone from note id index after being replaced by real note
        - [PASS] THEN post-init stub2 should have a real note as parent now
        - [PASS] THEN we should be able to get new real note from note id idx
