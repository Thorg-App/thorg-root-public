# Plan: Add `^` and `$` to Forbidden File Name Characters

## Goal
Add caret (`^`) and dollar sign (`$`) to the forbidden characters list in `FileNameValidation` to prevent regex-related characters in file names.

## Steps
1. [x] Find FileNameValidation class
2. [x] Read current implementation
3. [x] Update FORBIDDEN_CHARS set to include `^` and `$`
4. [x] Update KDoc comment to include the new chars and WHY
5. [x] Update validateFileName method's KDoc list of forbidden chars
6. [x] Update isFileFriendlyName method's KDoc list of forbidden chars
7. [x] Add tests for `^` character
8. [x] Add tests for `$` character
9. [x] Run tests to verify everything works
10. [x] Write PUBLIC.md documentation

## Files modified
- `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`
- `asgardCore/src/commonTest/kotlin/com/asgard/core/file/FileNameValidationTest.kt`

## Current state
- COMPLETED
