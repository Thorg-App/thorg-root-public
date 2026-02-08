---
spec: "com.thorg.core.index.nameIndex.NoteNameIndexAncestorDescendantTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- ancestorsAndMe
  - GIVEN a 2-level hierarchy (parent.child)
    - [PASS] THEN ancestorsAndMe of child returns [parent, child]
    - [PASS] THEN ancestorsAndMe of parent returns [parent]
  - GIVEN a 3-level hierarchy (grandparent.parent.child)
    - [PASS] THEN ancestorsAndMe of child returns [grandparent, parent, child] in root-first order
  - GIVEN a hierarchy with stub ancestor (stub parent, real child)
    - [PASS] THEN ancestorsAndMe includes stub ancestor
  - GIVEN a single root note (no ancestors)
    - [PASS] THEN ancestorsAndMe returns only self
- descendantsOf
  - GIVEN a 3-level hierarchy
    - [PASS] THEN descendantsOf grandparent returns all descendants
    - [PASS] THEN descendantsOf parent returns only child
  - GIVEN a branching hierarchy (parent with multiple children)
    - [PASS] THEN descendantsOf parent returns all descendants
  - GIVEN a childless note
    - [PASS] THEN descendantsOf returns empty list
  - GIVEN a parent with one child
    - [PASS] THEN descendantsOf child returns empty (excludes self)
    - [PASS] THEN descendantsOf parent returns [child]
