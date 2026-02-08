---
spec: "com.thorg.core.index.nameIndex.impl.UpdateLogicTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- UpdateLogic
  - GIVEN a non-top-level note
    - WHEN updateNotes is called
      - [PASS] THEN no stubs are deleted
      - [PASS] THEN the children index is also updated
      - [PASS] THEN the direct index is updated
  - GIVEN a note that replaces a stub
    - WHEN updateNotes is called
      - [PASS] THEN a.b is now a real note in the direct index
      - [PASS] THEN the stub is returned as a DeletedStub
  - GIVEN an existing note in the index
    - WHEN updateNotes is called with a newer version of the note
      - [PASS] THEN no stubs are deleted
      - [PASS] THEN the note is replaced in the direct index
