---
spec: "com.thorg.core.data.impl.PathToNoteMapImplTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- FileToNoteMapImpl functionality
  - [PASS] adds new notes and replaces existing ones
  - getNoteForFileIfExists
    - [PASS] returns null if not there in the map
    - [PASS] returns the note if it exists in the map
  - [PASS] removes specified notes and retains others
  - [PASS] sets and retrieves notes using a list
  - [PASS] sets and retrieves notes using a map
