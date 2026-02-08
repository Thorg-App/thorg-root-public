---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.LookupNoteNameOnlyIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- lookupNoteNameOnly
  - GIVEN a note with specific name
    - WHEN lookupNoteNameOnly with case-insensitive match
      - [PASS] THEN finds the note (case-insensitive)
    - WHEN lookupNoteNameOnly with exact partial match
      - [PASS] THEN finds the note
  - GIVEN an empty lookup string
    - WHEN lookupNoteNameOnly with empty string
      - [PASS] THEN returns results (empty query behavior)
  - GIVEN no matching notes
    - WHEN lookupNoteNameOnly with non-existent term
      - [PASS] THEN returns empty result
  - GIVEN notes and maxResultCount limit
    - WHEN lookupNoteNameOnly with maxResultCount=3
      - [PASS] THEN returns at most 3 results
  - GIVEN notes with matching name but not matching content, and vice versa
    - WHEN lookupNoteNameOnly('kotlin')
      - [PASS] THEN does NOT find the note with 'kotlin' only in content
      - [PASS] THEN finds the note with 'kotlin' in its name
  - GIVEN notes with partial name matches
    - WHEN lookupNoteNameOnly('coroutine')
      - [PASS] THEN does NOT find unrelated notes
      - [PASS] THEN finds all notes containing 'coroutine' in their names
