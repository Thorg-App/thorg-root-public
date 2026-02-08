---
spec: "com.thorg.core.kernel.noteLifeCycle.createNewNote.CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest
  - GIVEN kernel with note1
    - WHEN we search for 'my note' with spaces (and note 'my-note' exists)
      - [PASS] THEN isEligibleForNewNote is false (spaces converted to dashes match existing note)
      - [PASS] THEN noteCreationEligibility.noteNameForCreation is my-note
    - WHEN we search for 'new note' with spaces (non-existent)
      - [PASS] THEN isEligibleForNewNote is true
      - [PASS] THEN noteCreationEligibility.noteNameForCreation is new-note
    - WHEN we search for note1 (existing)
      - [PASS] THEN isEligibleForNewNote is false
      - [PASS] THEN noteCreationEligibility.noteNameForCreation is note1
      - [PASS] THEN noteCreationEligibility.reasonWhyNotEligible contains note1
    - [PASS] WHEN we search for note2 (non existent) BUT we filtered by update date THEN isEligibleForNewNote=true
    - [PASS] WHEN we search for note2 (non existent) and we filtered by visit date THEN isEligibleForNewNote=true
    - WHEN we search for note2 (non-existent)
      - [PASS] THEN isEligibleForNewNote is true
      - [PASS] THEN noteCreationEligibility.noteNameForCreation is note2
      - [PASS] THEN noteCreationEligibility.reasonWhyNotEligible is null
    - WHEN we search for note:with:colons (invalid file name)
      - [PASS] THEN isEligibleForNewNote is false
      - [PASS] THEN noteCreationEligibility.reasonWhyNotEligible indicates invalid file name
