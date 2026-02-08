---
spec: "com.thorg.core.data.impl.NoteCompositeByNameFilteredMutableTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- title testing
  - GIVEN empty composite
    - WHEN there is a note in note index for empty composite
      - [PASS] a1 is empty
      - [PASS] empty a1 returns title from note name index
    - WHEN there is no note in the note index for empty composite
      - [PASS] empty a1 returns title based off of file name
      - [PASS] top ancestor is empty
  - GIVEN non empty composite
    - [PASS] title is the longest title
