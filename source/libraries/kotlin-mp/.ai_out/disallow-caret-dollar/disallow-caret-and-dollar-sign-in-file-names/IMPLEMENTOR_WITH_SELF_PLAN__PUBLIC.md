# Completed: Add `^` and `$` to Forbidden File Name Characters

## What was done

Added caret (`^`) and dollar sign (`$`) to the list of forbidden characters in file name validation.

**Reason (WHY):** These characters are regex metacharacters. Specifically:
- `^` is used for start-of-line matching in regex
- `$` is used for end-of-line matching in regex
- Lucene search will soon use `^` for start-of-line matching

## Files modified

### Implementation
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`
  - Added `^` and `$` to `FORBIDDEN_CHARS` set
  - Updated KDoc comments on `FORBIDDEN_CHARS` with WHY explanation
  - Updated KDoc comments on `validateFileName()` to reflect new forbidden chars
  - Updated KDoc comments on `isFileFriendlyName()` to reflect new forbidden chars

### Tests
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonTest/kotlin/com/asgard/core/file/FileNameValidationTest.kt`
  - Added test cases for `^` in both `validateFileName` and `isFileFriendlyName` sections
  - Added test cases for `$` in both `validateFileName` and `isFileFriendlyName` sections
  - Added WHY comments explaining the reason for these test cases

## Tests

All tests pass:
```
./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.FileNameValidationTest"
BUILD SUCCESSFUL
```

## Notes

- No deviations from the plan
- The implementation follows the existing pattern of data-driven tests
- Comments explain WHY these characters are forbidden (Lucene/regex support)
