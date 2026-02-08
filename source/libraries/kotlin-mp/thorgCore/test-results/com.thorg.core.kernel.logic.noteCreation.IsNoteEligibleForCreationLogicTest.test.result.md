---
spec: "com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationLogicTest"
status: PASSED
total: 32
passed: 32
failed: 0
skipped: 0
---

- checkEligibility
  - GIVEN existing note with different casing
    - [PASS] WHEN checkEligibility called with same name different case THEN returns NoteAlreadyExists
  - GIVEN note name already exists in index
    - [PASS] WHEN checkEligibility called THEN returns NoteAlreadyExists
  - GIVEN note name does not exist
    - AND name contains control character
      - [PASS] WHEN checkEligibility called with newline THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with tab THEN returns InvalidFileName
    - AND name contains forbidden character
      - [PASS] WHEN checkEligibility called with ["] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [*] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [/] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [:] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [<] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [?] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [\] THEN returns InvalidFileName
      - [PASS] WHEN checkEligibility called with [|] THEN returns InvalidFileName
    - AND name ends with period
      - [PASS] WHEN checkEligibility called THEN returns InvalidFileName
    - AND name ends with space
      - [PASS] WHEN checkEligibility called THEN returns InvalidFileName
    - AND name is empty
      - [PASS] WHEN checkEligibility called THEN returns InvalidFileName
    - AND name is whitespace only
      - [PASS] WHEN checkEligibility called THEN returns InvalidFileName
  - GIVEN valid name AND no existing note
    - [PASS] WHEN checkEligibility called THEN returns Eligible
- checkEligibilityForVault
  - GIVEN invalid file name
    - [PASS] WHEN checkEligibilityForVault called THEN returns InvalidFileName
  - GIVEN note exists in different vault
    - [PASS] WHEN checkEligibilityForVault called for different vault THEN returns Eligible
  - GIVEN note exists in target vault
    - [PASS] WHEN checkEligibilityForVault called THEN returns NoteAlreadyExistsInVault
  - GIVEN valid name AND no existing note in target vault
    - [PASS] WHEN checkEligibilityForVault called THEN returns Eligible
- checkFileNameValidity - detailed reason messages
  - GIVEN name contains control characters
    - [PASS] WHEN checkFileNameValidity called THEN reason indicates control characters
  - GIVEN name contains forbidden characters
    - [PASS] WHEN checkFileNameValidity called THEN reason contains specific forbidden chars
    - [PASS] WHEN checkFileNameValidity called with single forbidden char THEN reason contains that char
  - GIVEN name ends with period
    - [PASS] WHEN checkFileNameValidity called THEN reason indicates period ending
  - GIVEN name ends with space
    - [PASS] WHEN checkFileNameValidity called THEN reason indicates space ending
  - GIVEN name is blank
    - [PASS] WHEN checkFileNameValidity called with empty string THEN reason indicates blank
    - [PASS] WHEN checkFileNameValidity called with whitespace only THEN reason indicates blank
  - GIVEN valid name
    - [PASS] WHEN checkFileNameValidity called THEN returns null
- isEligible
  - GIVEN invalid file name
    - [PASS] WHEN isEligible called THEN returns false
  - GIVEN note already exists
    - [PASS] WHEN isEligible called THEN returns false
  - GIVEN valid name AND no existing note
    - [PASS] WHEN isEligible called THEN returns true
