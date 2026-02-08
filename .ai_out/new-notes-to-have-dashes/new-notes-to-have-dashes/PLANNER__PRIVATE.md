# PLANNER PRIVATE: New Notes to Have Dashes

## Key Implementation Details

### Exact File Changes

**1. NoteNameUtil.kt** (`/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt`)

Add to `companion object`:
```kotlin
/**
 * Converts a search string to a note name by replacing spaces with dashes.
 *
 * Thorg note names use dashes as word separators (see [NOTE_NAME_WORD_SEPARATOR]),
 * while users naturally type spaces in search. This bridges that gap.
 */
fun fromSearchString(searchString: String): String =
    searchString.replace(TITLE_WORD_SEPARATOR, NOTE_NAME_WORD_SEPARATOR)
```

Note: `NOTE_NAME_WORD_SEPARATOR` and `TITLE_WORD_SEPARATOR` are currently `private`. They need to remain private -- the method uses them internally. This is clean.

**2. NewNoteInSearchEligibilityChecker.kt** (`/usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`)

Change line 27:
```kotlin
// FROM:
val noteName = simpleSearchRequest.originalSearchRequest.searchString
// TO:
val noteName = NoteNameUtil.fromSearchString(simpleSearchRequest.originalSearchRequest.searchString)
```

Add import:
```kotlin
import com.thorg.core.noteName.NoteNameUtil
```

### Test Impact Analysis

**NewNoteInSearchEligibilityCheckerTest:**
- "AND name ends with space" (line 146): `"note-ending-with-space "` -> after transform -> `"note-ending-with-space-"`. This is a valid filename. Test should change from `shouldBe false` to `shouldBe true`.
- "AND name is whitespace only" (line 166): `"   "` -> after transform -> `"---"`. This is a valid filename (not blank, no forbidden chars). Test should change from `shouldBe false` to `shouldBe true`.
- Needs new tests for space-to-dash conversion and existing note matching via converted name.

**CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest:**
- Existing tests use note names without spaces (e.g., "note1", "note2"), so they won't break.
- Need to add new test cases with spaces in search strings.

**NoteCreationEligibilityApiReplyTest:**
- No changes needed. This tests the `from()` static method which receives an already-processed noteName string.

### Edge Case: The "whitespace only" test

After transformation, `"   "` becomes `"---"`. The `FakeNoteNameIndex` won't have `"---"` so it's not an existing note. `FileNameValidation.validateFileName("---")` will return `Valid` because:
- Not blank
- No forbidden chars (dash is not forbidden)
- No control chars
- Doesn't end with period
- Doesn't end with space

So `isEligibleForNewNote` will be `true`. This is correct behavior -- if a user types three spaces, they get a note named `"---"`. That's a valid file name, even if unusual. The user can always not create it.

### Build/Run Commands
```bash
# Compile
cd /usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp && ./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"

# Run unit tests
cd /usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.shallowParse.impl.NoteNameUtilTest"
cd /usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityCheckerTest"

# Run integration test
cd /usr/local/workplace/mirror/thorg-root-mirror-6/source/libraries/kotlin-mp && export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.noteLifeCycle.createNewNote.CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest"
```

### Risk Assessment
- **Low risk.** Single-point change in well-tested code path.
- The only behavioral surprise is the trailing-space and whitespace-only tests now passing eligibility. This is actually correct: after transformation, these produce valid filenames.
- No client changes needed -- the `noteNameForCreation` field already exists and the client already uses it as-is.
