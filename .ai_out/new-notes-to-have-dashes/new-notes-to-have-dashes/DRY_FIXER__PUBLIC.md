# DRY Analysis: New Notes to Have Dashes

## Verdict: No DRY Violations Found

The implementation is clean from a knowledge-duplication perspective. No changes were made.

## Analysis

### Production Code

1. **`NoteNameUtil.searchStringToNoteName()`** correctly centralizes the "search string to note name" conversion knowledge. It reuses the existing `TITLE_WORD_SEPARATOR` and `NOTE_NAME_WORD_SEPARATOR` constants, which are the single authoritative representation of separator conventions in the codebase. This is the inverse of `extractDefaultTitle()` (note-name to title), and both share the same constants -- good DRY.

2. **`NewNoteInSearchEligibilityChecker`** calls `NoteNameUtil.searchStringToNoteName()` as the single call site. The conversion knowledge is not duplicated elsewhere.

### Test Code

3. **`NoteNameUtilTest`** -- Each test covers a distinct edge case of `searchStringToNoteName()`. No duplication.

4. **`NewNoteInSearchEligibilityCheckerTest`** -- The new `describe("GIVEN existing note matched by search with spaces")` block repeats the 3-line setup pattern (`FakeNoteNameIndex` + `IsNoteEligibleForCreationLogic` + `NewNoteInSearchEligibilityChecker`). This looks like code duplication but is NOT knowledge duplication: each describe block represents a different GIVEN scenario with a different index state. They would change independently if requirements changed. The new code follows the pre-existing test convention.

5. **`CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest`** -- Integration tests verify end-to-end behavior at a different abstraction level than the unit tests. Different knowledge (unit correctness vs. integration correctness), not duplication.
