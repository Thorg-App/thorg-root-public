---
spec: "com.thorg.core.index.nameIndex.NoteNameIndexDirectTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- NoteNameIndexDirectTest
  - Edge Cases Result Testing
    - WHEN updating real notes with no stub changes
      - [PASS] THEN result should have empty AddedStubs
      - [PASS] THEN result should have empty DeletedStubs
  - Stub Addition Result Testing
    - GIVEN empty index (no parent note exists)
      - WHEN adding 'addition-result-test.stub-1.stub-2.leaf' via updateIndexWithNotes
        - [PASS] THEN result should contain 'addition-result-test', 'addition-result-test.stub-1' and 'addition-result-test.stub-1.stub-2' in AddedStubs
        - [PASS] THEN result should have empty DeletedStubs
  - Stub Deletion Result Testing
    - GIVEN deep hierarchy with 'deletion-result-test.stub-1.stub-2.stub-3.leaf'
      - WHEN deleting 'deletion-result-test.stub-1.stub-2.stub-3.leaf' via updateIndexWithNotes
        - [PASS] THEN result should contain 'deletion-result-test.stub-1', 'deletion-result-test.stub-1.stub-2', 'deletion-result-test.stub-1.stub-2.stub-3' in DeletedStubs
        - [PASS] THEN result should have empty AddedStubs
    - GIVEN hierarchy with 'replacement-test.stub-1.stub-2.leaf'
      - WHEN adding a real note at 'replacement-test.stub-1.stub-2'
        - [PASS] THEN result should contain 'replacement-test.stub-1.stub-2' DeletedStubs
        - [PASS] THEN result should have empty AddedStubs
