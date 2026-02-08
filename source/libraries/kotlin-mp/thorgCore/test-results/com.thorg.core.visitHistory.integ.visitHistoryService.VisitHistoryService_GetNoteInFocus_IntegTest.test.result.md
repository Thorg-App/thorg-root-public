---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.VisitHistoryService_GetNoteInFocus_IntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- VisitHistoryService_GetNoteInFocus_IntegTest
  - Event processing with timeout
    - GIVEN a note is focused with pending unresolved events
      - WHEN getNoteInFocus is called immediately with sufficient timeout
        - [PASS] THEN should return the focused note (waited for processing)
  - Multiple notes focused (switching)
    - GIVEN three notes are focused in sequence
      - WHEN getNoteInFocus is called at various points
        - [PASS] THEN should return note1 after first focus
        - [PASS] THEN should return note2 after second focus
        - [PASS] THEN should return note3 after third focus
  - No note focused
    - GIVEN no visit events have been sent
      - WHEN getNoteInFocus is called
        - [PASS] THEN should return null
  - Note focused then unfocused
    - GIVEN a note is focused then unfocused
      - WHEN getNoteInFocus is called
        - [PASS] THEN should return null (no open focus)
  - Same note refocused
    - GIVEN a note is focused, unfocused, then refocused
      - WHEN checking focus at different stages
        - [PASS] THEN should be focused after first focus
        - [PASS] THEN should be focused after refocus
        - [PASS] THEN should not be focused after unfocus
  - Single note focused
    - GIVEN a note is focused
      - WHEN getNoteInFocus is called
        - [PASS] THEN should return the focused note id
