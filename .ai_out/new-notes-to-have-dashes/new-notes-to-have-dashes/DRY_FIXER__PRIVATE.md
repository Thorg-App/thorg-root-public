# DRY Fixer Private Notes

## Files Analyzed

- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/shallowParse/impl/NoteNameUtilTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/noteLifeCycle/createNewNote/CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest.kt`

## Approach

1. Read all 5 changed files (2 production, 3 test).
2. Compared current state against master to understand exactly what was introduced.
3. Searched codebase for other usages of space-to-dash replacement or the separator constants to check for duplication.
4. Analyzed test setup patterns to determine if repeated setup code represents knowledge duplication or different scenarios.

## Key Observations

- `TITLE_WORD_SEPARATOR` and `NOTE_NAME_WORD_SEPARATOR` are only used in `NoteNameUtil` -- good single authority.
- `searchStringToNoteName` is the inverse of `extractDefaultTitle` -- they share constants but are distinct operations. Not duplication.
- The 3-line test setup pattern in `NewNoteInSearchEligibilityCheckerTest` was pre-existing before this change. The new code follows the same convention. Each block has a different `existingNoteNames` set, so extracting a shared helper would actually obscure the different GIVEN scenarios and reduce readability.

## Result

No DRY violations. No code changes made.
