---
spec: "com.thorg.core.kernel.noteLifeCycle.createNewNote.CreateNewNote_ActualCreation_IntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- CreateNewNote_ActualCreation_IntegTest
  - GIVEN a note in another vault with the same name exists
    - WHEN we use a different VAULT but same NAME
      - [PASS] THEN note is created
    - WHEN we use the same VAULT as existing note and same NAME
      - [PASS] THEN note is NOT created and appropriate exception is thrown
  - GIVEN the note does not exist
    - WHEN we create a new note with existing VAULT
      - [PASS] THEN note is created
    - WHEN we create a new note with non-existing VAULT
      - [PASS] THEN note is NOT created and appropriate exception is thrown
