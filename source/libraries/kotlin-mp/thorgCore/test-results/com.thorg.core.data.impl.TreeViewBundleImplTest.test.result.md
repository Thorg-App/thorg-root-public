---
spec: "com.thorg.core.data.impl.TreeViewBundleImplTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- Initialization
  - Testing deeper hierarchy
    - WHEN all notes are in hierarchy
      - [PASS] We can get to real notes from top ancestor
      - [PASS] top ancestor has child that is empty
      - [PASS] top ancestor is empty
  - Testing simple hierarchy
    - WHEN top level composite is empty (not within the bundle)
      - [PASS] only one top ancestor
      - [PASS] top ancestor has two children
      - [PASS] top ancestor is empty
    - WHEN top level composite is within the bundle (holding 1 note)
      - [PASS] top level ancestor is holding one expected note
    - WHEN top level composite is within the bundle (holding 2 notes)
      - [PASS] Top ancestor is not empty
      - [PASS] only one top ancestor
      - [PASS] top ancestor has two children
      - [PASS] top ancestor has two notes
