---
spec: "com.thorg.core.index.nameIndex.impl.AdditionLogicTest"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- AdditionLogic
  - GIVEN a single top-level note
    - WHEN addNewNotes is called
      - [PASS] THEN no children index entries exist
      - [PASS] THEN no stubs are created
      - [PASS] THEN the note is added to the direct index
  - GIVEN added notes with parent-child relationships
    - WHEN checking children after adding a, a.b (stub), a.b.c
      - [PASS] THEN a.b (stub) is registered as child of a
      - [PASS] THEN a.b.c is registered as child of a.b
    - WHEN checking the children index after adding a and a.child
      - [PASS] THEN a.child is registered as a child of a
  - GIVEN note a.b.c with a.b existing as a real note
    - WHEN addNewNotes is called
      - [PASS] THEN a.b remains a real note in the direct index
      - [PASS] THEN no stubs are created
  - GIVEN note a.b.c with only ancestor a existing
    - WHEN addNewNotes is called with both a and a.b.c
      - [PASS] THEN a stub is created for a.b
      - [PASS] THEN a.b exists in the direct index
      - [PASS] THEN the created stub is actually a stub
      - [PASS] THEN the stub count is exactly 1
  - GIVEN note a.b.c.d with only ancestor a existing
    - WHEN addNewNotes is called with a and a.b.c.d
      - [PASS] THEN a stub is created for a.b
      - [PASS] THEN a stub is created for a.b.c
      - [PASS] THEN a.b is in the direct index as a stub
      - [PASS] THEN a.b.c is in the direct index as a stub
      - [PASS] THEN exactly 2 stubs are created
