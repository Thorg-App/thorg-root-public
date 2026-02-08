---
spec: "com.thorg.core.index.nameIndex.impl.DeletionLogicTest"
status: PASSED
total: 27
passed: 27
failed: 0
skipped: 0
---

- DeletionLogic
  - GIVEN a duplicate deletion event
    - WHEN depopulateNoteNameIndex is called for an already-deleted note
      - [PASS] THEN no stubs are added
      - [PASS] THEN no stubs are deleted
      - [PASS] THEN the direct index remains empty for that name
  - GIVEN a non-top-level note whose parent is a real note
    - WHEN the child note is deleted
      - [PASS] THEN a has no children in the children index
      - [PASS] THEN a.child is removed from the direct index
      - [PASS] THEN the real parent a is left alone in the direct index
  - GIVEN a non-top-level note whose parent is a stub with no other children
    - WHEN the leaf note is deleted
      - [PASS] THEN a.b.c is removed from the direct index
      - [PASS] THEN deleted stubs include a.b
      - [PASS] THEN no children remain for a
      - [PASS] THEN the real ancestor a remains in the direct index
      - [PASS] THEN the stub parent a.b is also recursively deleted
  - GIVEN a note with children
    - WHEN the parent note is deleted
      - [PASS] THEN a stub is created in place of the deleted note
      - [PASS] THEN the child still exists in the direct index
      - [PASS] THEN the stub is reported in addedStubs
  - GIVEN a note with children and a name alternate (same name in another vault or casing)
    - WHEN one of the name alternates is deleted
      - [PASS] THEN no stub is created because there is still a real note alternate
      - [PASS] THEN the remaining note is still in the direct index
  - GIVEN a top-level note with no children
    - WHEN depopulateNoteNameIndex is called
      - [PASS] THEN no stubs are added
      - [PASS] THEN no stubs are deleted
      - [PASS] THEN the note is removed from the direct index
  - GIVEN deep hierarchy with multiple stub ancestors
    - WHEN the leaf note is deleted and all ancestors are stubs
      - [PASS] THEN deleted stubs include a.b
      - [PASS] THEN deleted stubs include a.b.c
      - [PASS] THEN deleted stubs include a.b.c.d
      - [PASS] THEN exactly 3 stubs are deleted
      - [PASS] THEN stub a.b is recursively deleted
      - [PASS] THEN stub a.b.c is recursively deleted
      - [PASS] THEN stub a.b.c.d is recursively deleted
      - [PASS] THEN the real ancestor a remains
