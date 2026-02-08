# Plan: New Notes to Have Dashes (Spaces-to-Dashes in Search Note Creation)

## 1. Problem Understanding

**Goal:** When a user searches for "hi world there", the `noteNameForCreation` in the search response should be `"hi-world-there"` (dashes) instead of `"hi world there"` (spaces). This aligns with the existing Thorg note naming convention where dashes are word separators (see `NoteNameUtil.NOTE_NAME_WORD_SEPARATOR = "-"`).

**Key Constraint:** The transformation must happen server-side so the client does not need changes. The eligibility check must also receive the dash-delimited name since that is what would actually be created as a file.

**Assumptions:**
- Only spaces are converted to dashes (not other whitespace like tabs -- tabs are already caught by the control character validation)
- Multiple consecutive spaces should produce multiple dashes (simple `replace(' ', '-')`) -- OR collapse to single dash. The simpler approach (direct replace) is recommended initially; collapsing can be a follow-up if desired.
- Leading/trailing spaces should also be converted to dashes (they would have previously been caught by `EndsWithForbiddenSuffix` validation, and now become trailing dashes which are valid file names)

## 2. High-Level Architecture

This is a **single-point change** with test updates. No new classes or interfaces needed.

```
SearchString "hi world there"
       |
       v
NewNoteInSearchEligibilityChecker.checkEligibility()
       |
       |  <-- CHANGE HERE: replace(' ', '-') --> "hi-world-there"
       v
IsNoteEligibleForCreationLogic.checkEligibility("hi-world-there")
       |
       v
NoteCreationEligibilityApiReply(noteNameForCreation = "hi-world-there")
       |
       v
Client receives dash-delimited name (no client changes needed)
```

### SRP Analysis

`NewNoteInSearchEligibilityChecker` is the right place for this transformation. Its responsibility is to bridge the search domain (where the user types free-form text with spaces) to the note creation domain (where names use dashes). This is a **search-to-note-name mapping** concern, not a general eligibility concern. `IsNoteEligibleForCreationLogic` should remain unaware of search strings -- it only cares about note names.

However, the transformation itself (spaces-to-dashes) should live in `NoteNameUtil` as a static utility method, since `NoteNameUtil` already owns the note name formatting conventions (it already defines `NOTE_NAME_WORD_SEPARATOR = "-"` and `TITLE_WORD_SEPARATOR = " "`). This keeps the convention in one place (DRY).

## 3. Implementation Phases

### Phase 1: Add Utility Method to NoteNameUtil

**Goal:** Add a `fromSearchString(searchString: String): String` method to `NoteNameUtil` that converts spaces to dashes.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt`

**Key Steps:**
1. Add a method `fromSearchString(searchString: String): String` to `NoteNameUtil.Companion` that replaces spaces with the existing `NOTE_NAME_WORD_SEPARATOR` constant.
2. This method should use the existing `NOTE_NAME_WORD_SEPARATOR` constant (not a hardcoded `"-"`) to stay DRY with the convention.

**Verification:** Unit test for `NoteNameUtil.fromSearchString()`.

### Phase 2: Apply Transformation in NewNoteInSearchEligibilityChecker

**Goal:** Use `NoteNameUtil.fromSearchString()` on line 27 to convert the search string before passing it to eligibility logic and the API reply.

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

**Key Steps:**
1. Change line 27 from:
   ```
   val noteName = simpleSearchRequest.originalSearchRequest.searchString
   ```
   to:
   ```
   val noteName = NoteNameUtil.fromSearchString(simpleSearchRequest.originalSearchRequest.searchString)
   ```
2. Add import for `NoteNameUtil`.

**Dependencies:** Phase 1 must be complete.

**Verification:** Existing tests updated (Phase 3) pass.

### Phase 3: Update Tests

**Goal:** Update all three test files to reflect the new behavior.

#### 3a. NoteNameUtil Test

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/shallowParse/impl/NoteNameUtilTest.kt`

**Add test cases for `fromSearchString`:**
- `"hi world there"` -> `"hi-world-there"`
- `"already-dashed"` -> `"already-dashed"` (no-op)
- `"single"` -> `"single"` (no spaces)
- `""` -> `""` (empty string, no crash)
- `"  leading trailing  "` -> `"--leading-trailing--"` (preserves structure, validation catches this later)

#### 3b. NewNoteInSearchEligibilityCheckerTest

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt`

**Changes needed:**
- The "AND name ends with space" test (line 146-154): After the transformation, `"note-ending-with-space "` becomes `"note-ending-with-space-"` which is a valid filename. This test's expected behavior changes -- it should now be **eligible** (isEligibleForNewNote = true). Update the assertion accordingly.
- The "AND name is whitespace only" test (line 166-174): `"   "` becomes `"---"` which is a valid filename. This test's expected behavior also changes -- now **eligible**. Update accordingly.
- **Add new test:** `"GIVEN search string with spaces THEN noteNameForCreation uses dashes"` -- search for `"hi world there"`, verify `noteNameForCreation == "hi-world-there"`.
- **Add new test:** `"GIVEN existing note 'my-note' AND search string 'my note' THEN isEligibleForNewNote is false"` -- verifies the eligibility check uses the dash-delimited name to match against existing notes.

#### 3c. Integration Test

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/noteLifeCycle/createNewNote/CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest.kt`

**Add test case:**
- Create note `"my-note"`, search for `"my note"` (with spaces), verify `isEligibleForNewNote == false` and `noteNameForCreation == "my-note"`.
- Search for `"new note"` (non-existent), verify `isEligibleForNewNote == true` and `noteNameForCreation == "new-note"`.

#### 3d. NoteCreationEligibilityApiReplyTest

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReplyTest.kt`

**No changes needed.** This test tests the `from()` conversion function which takes an already-processed `noteName` parameter. The transformation happens before `from()` is called. These tests remain valid as-is.

## 4. Technical Considerations

### Edge Cases to Think About
- **Trailing/leading spaces:** `"  hello  "` -> `"--hello--"`. The dash-converted name passes file validation (dashes are valid). This is acceptable -- the user typed it, and the eligibility check will correctly evaluate it.
- **Multiple consecutive spaces:** `"a  b"` -> `"a--b"`. Acceptable. A follow-up enhancement could collapse multiple dashes, but KISS says we don't need it yet.
- **Tabs and newlines:** Already caught by `ContainsControlCharacters` validation, so these are still ineligible. No issue.
- **Already-dashed input:** `"my-note"` -> `"my-note"`. No-op. Correct.

### What This Does NOT Change
- The search itself still uses the original search string for matching (the `valuesToMatch` in `SimpleSearchRequest` is separate from `originalSearchRequest.searchString`)
- The `IsNoteEligibleForCreationLogic` remains unchanged -- it does not know about search strings
- The `NoteCreationEligibilityApiReply.from()` remains unchanged -- it receives the already-transformed name
- The client (TypeScript) requires no changes
- The actual note creation flow (`NoteCreationAPIImpl`) receives the name from the client, which already has dashes

## 5. Testing Strategy

| Test Level | What to Verify | File |
|-----------|---------------|------|
| Unit | `NoteNameUtil.fromSearchString()` converts spaces to dashes | NoteNameUtilTest |
| Unit | `NewNoteInSearchEligibilityChecker` passes dash-delimited name to eligibility logic | NewNoteInSearchEligibilityCheckerTest |
| Unit | Existing note matched by dash-converted search string | NewNoteInSearchEligibilityCheckerTest |
| Unit | `NoteCreationEligibilityApiReply.from()` unchanged | NoteCreationEligibilityApiReplyTest (no changes) |
| Integration | Full flow: search with spaces, get dash-delimited `noteNameForCreation` | CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest |

## 6. Open Questions / Decisions Needed

1. **Multiple consecutive spaces:** Should `"a  b"` become `"a--b"` (simple replace) or `"a-b"` (collapse)? Recommendation: simple replace for now (KISS). Collapsing can be added if needed.
2. **Leading/trailing spaces:** Should `" hello "` become `"-hello-"` or `"hello"`? Recommendation: simple replace produces `"-hello-"`. The file validation would then pass (dashes are valid at start/end). If trimming is desired, that is a separate concern. KISS says simple replace.

These are low-risk decisions since the existing validation layer (`FileNameValidation`) will catch truly problematic names regardless.
