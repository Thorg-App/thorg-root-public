# Implementation: New Notes to Have Dashes

## Summary

Implemented server-side conversion of spaces to dashes in `noteNameForCreation` returned by the search API. When a user searches for "hi world there", the `noteNameForCreation` is now `"hi-world-there"` instead of `"hi world there"`.

## Changes Made

### 1. NoteNameUtil - New utility method
**File:** `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt`

Added `searchStringToNoteName(searchString: String): String` that trims the input and replaces spaces (TITLE_WORD_SEPARATOR) with dashes (NOTE_NAME_WORD_SEPARATOR). Uses existing constants for DRY compliance.

### 2. NewNoteInSearchEligibilityChecker - Applied transformation
**File:** `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

Changed line 27 to use `NoteNameUtil.searchStringToNoteName()` to convert search string before passing to eligibility logic.

### 3. Tests Updated

- **NoteNameUtilTest**: 6 new test cases for `searchStringToNoteName`
- **NewNoteInSearchEligibilityCheckerTest**: Updated "ends with space" test (now eligible after trim), added space-to-dash tests, added existing-note-match-via-spaces test
- **CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest**: Added integration tests for space-to-dash conversion with existing and non-existing notes

## Reviewer Revisions Incorporated

1. **Trim before replace**: Adopted reviewer's recommendation to `trim()` before replacing spaces. This keeps "whitespace only" as ineligible (blank after trim) and produces cleaner note names.
2. **Method name**: Used `searchStringToNoteName` as recommended (clearer than `fromSearchString`).
3. **Both constants**: Used both `TITLE_WORD_SEPARATOR` and `NOTE_NAME_WORD_SEPARATOR` constants.

## Deviations from Plan

None. All reviewer revisions were incorporated as specified.

## Test Results

All tests pass: `thorgCore:jvmTest` BUILD SUCCESSFUL.
