# Plan Reviewer - Private Notes

## Files Reviewed

- `/usr/local/workplace/mirror/thorg-root-mirror-6/.ai_out/new-notes-to-have-dashes/new-notes-to-have-dashes/PLANNER__PUBLIC.md` (the plan)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt` (the change site)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt` (where utility goes)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogic.kt` (downstream eligibility logic)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt` (API reply conversion)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt` (file name validation rules)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt` (unit tests)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/shallowParse/impl/NoteNameUtilTest.kt` (utility tests)
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/noteLifeCycle/createNewNote/CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest.kt` (integration test)

## Analysis Notes

### Verification of plan accuracy
- Line 27 reference in plan matches actual code: `val noteName = simpleSearchRequest.originalSearchRequest.searchString` -- confirmed correct.
- `NOTE_NAME_WORD_SEPARATOR` is **private** in `NoteNameUtil.Companion`, so the utility method MUST be inside the companion object. Plan correctly states this.
- `TITLE_WORD_SEPARATOR` is also private and equals `" "`. The plan doesn't explicitly mention using it for the source side of the replacement, but it should -- I raised this in the review.
- `FileNameValidation.validateFileName` checks `isBlank()` first, then forbidden chars, then control chars, then forbidden suffix (period or space at end). The order matters: blank check happens before the suffix check, so `"   "` trimmed to `""` would hit `NameIsBlank` (which I confirmed supports my trim recommendation).

### Key insight: trimming
The `FileNameValidation.validateFileName` has a `name.isBlank()` check at the top. If we trim `"   "` before replacement, we get `""` which is blank -> `NameIsBlank` -> ineligible. This means the existing test at line 166-174 ("AND name is whitespace only" -> false) STAYS CORRECT with no assertion changes needed. That is a significant advantage of trimming vs the plan's raw replace approach, which would need to change this test's assertion to `true`.

Similarly, the "ends with space" test (line 146-154): with trim, `"note-ending-with-space "` -> `"note-ending-with-space"` (valid, no trailing space/dash). The test assertion changes from `false` to `true`, which makes sense: the user typed a valid name with a trailing space, and we trim it to a valid name. This is more intuitive than the plan's approach where trailing space becomes trailing dash.

### Naming concern
`fromSearchString` is a factory-method naming pattern in Kotlin (like `from()` in `NoteCreationEligibilityApiReply`). Since this returns a `String` not a `NoteNameUtil`, it should be named as a transformation: `searchStringToNoteName`.

### What the plan got right
- SRP analysis is spot-on
- Correctly identified all test files that need changes
- Correctly identified that `NoteCreationEligibilityApiReplyTest` needs no changes
- Edge case analysis is thorough
- No over-engineering

### What could be improved in plan iteration
- Trim recommendation (raised)
- Method naming (raised)
- Using both constants for DRY (raised)
- These are all minor enough that plan iteration can be skipped
