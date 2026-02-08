---
spec: "com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReplyTest"
status: PASSED
total: 21
passed: 21
failed: 0
skipped: 0
---

- from() conversion function
  - GIVEN Eligible result
    - [PASS] WHEN from() called THEN existingNotes is empty
    - [PASS] WHEN from() called THEN isEligibleForNewNote is true
    - [PASS] WHEN from() called THEN noteNameForCreation is the provided name
    - [PASS] WHEN from() called THEN reason is null
    - [PASS] WHEN from() called THEN reasonWhyNotEligible is null
  - GIVEN InvalidFileName result
    - [PASS] WHEN from() called THEN existingNotes is empty
    - [PASS] WHEN from() called THEN isEligibleForNewNote is false
    - [PASS] WHEN from() called THEN noteNameForCreation is the provided name
    - [PASS] WHEN from() called THEN reason is INVALID_FILE_NAME
    - [PASS] WHEN from() called THEN reasonWhyNotEligible contains note name and reason
  - GIVEN NoteAlreadyExists result with 2 existing notes
    - [PASS] WHEN from() called THEN existingNotes contains correct note names
    - [PASS] WHEN from() called THEN existingNotes has 2 entries
    - [PASS] WHEN from() called THEN isEligibleForNewNote is false
    - [PASS] WHEN from() called THEN noteNameForCreation is the provided name
    - [PASS] WHEN from() called THEN reason is NOTE_ALREADY_EXISTS
    - [PASS] WHEN from() called THEN reasonWhyNotEligible contains the note name
  - GIVEN NoteAlreadyExistsInVault result
    - [PASS] WHEN from() called THEN existingNotes is empty (vault-specific flow)
    - [PASS] WHEN from() called THEN isEligibleForNewNote is false
    - [PASS] WHEN from() called THEN noteNameForCreation is the provided name
    - [PASS] WHEN from() called THEN reason is NOTE_ALREADY_EXISTS
    - [PASS] WHEN from() called THEN reasonWhyNotEligible contains note name and vault name
