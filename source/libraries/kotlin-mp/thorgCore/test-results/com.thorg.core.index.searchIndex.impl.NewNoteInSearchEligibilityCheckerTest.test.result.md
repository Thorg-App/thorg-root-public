---
spec: "com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityCheckerTest"
status: PASSED
total: 26
passed: 26
failed: 0
skipped: 0
---

- checkEligibility
  - GIVEN existing note matched by search with spaces
    - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is false
    - [PASS] WHEN checkEligibility called THEN noteNameForCreation uses dashes
  - GIVEN existing note with different casing
    - [PASS] WHEN checkEligibility called with same name different case THEN isEligibleForNewNote is false
  - GIVEN note name already exists in index
    - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is false
    - [PASS] WHEN checkEligibility called THEN noteNameForCreation is the search string
    - [PASS] WHEN checkEligibility called THEN reasonWhyNotEligible contains note name
  - GIVEN note name does not exist
    - AND name contains control character
      - [PASS] WHEN checkEligibility called with newline THEN isEligibleForNewNote is false
      - [PASS] WHEN checkEligibility called with tab THEN isEligibleForNewNote is false
    - AND name contains forbidden character
      - [PASS] WHEN checkEligibility called with [/] THEN isEligibleForNewNote is false
      - [PASS] WHEN checkEligibility called with [/] THEN reasonWhyNotEligible is not null
      - [PASS] WHEN checkEligibility called with [:] THEN isEligibleForNewNote is false
      - [PASS] WHEN checkEligibility called with [:] THEN reasonWhyNotEligible is not null
      - [PASS] WHEN checkEligibility called with [<] THEN isEligibleForNewNote is false
      - [PASS] WHEN checkEligibility called with [<] THEN reasonWhyNotEligible is not null
      - [PASS] WHEN checkEligibility called with [|] THEN isEligibleForNewNote is false
      - [PASS] WHEN checkEligibility called with [|] THEN reasonWhyNotEligible is not null
    - AND name ends with period
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is false
    - AND name ends with space
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is true (trailing space is trimmed)
      - [PASS] WHEN checkEligibility called THEN noteNameForCreation has trailing space trimmed
    - AND name is empty
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is false
    - AND name is file-friendly
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is true
      - [PASS] WHEN checkEligibility called THEN noteNameForCreation is the search string
      - [PASS] WHEN checkEligibility called THEN reasonWhyNotEligible is null
    - AND name is whitespace only
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is false
    - AND search string contains spaces
      - [PASS] WHEN checkEligibility called THEN isEligibleForNewNote is true
      - [PASS] WHEN checkEligibility called THEN noteNameForCreation uses dashes
