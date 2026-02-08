# Plan Review: new-note-file-friendliness

## Executive Summary

This is a well-structured plan for adding file name validation to note creation eligibility. The abstraction placement in `asgardCore` is correct, and the phased approach is sensible. However, there are a few concerns around the test placement for `FileNameValidation` (should be `commonTest` for reusability) and one missing edge case worth considering.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

### 1. Test Location for `FileNameValidation`

- **Concern:** Plan places `FileNameValidationTest.kt` in `asgardCore/src/jvmTest/`. Since `FileNameValidation` is in `commonMain`, the tests should be in `commonTest` for consistency and to enable future JS target support.
- **Why:** The CLAUDE.md states tests for code in `commonMain` should go in `commonTest` for modules with JS target support. While `asgardCore` may be JVM-only today, placing pure logic tests in `commonTest` is more consistent with project patterns and future-proofs the code.
- **Suggestion:** Move `FileNameValidationTest.kt` to `asgardCore/src/commonTest/kotlin/com/asgard/core/file/FileNameValidationTest.kt`.

### 2. Missing Edge Case: Control Characters

- **Concern:** The plan does not mention ASCII control characters (0x00-0x1F), which are forbidden in file names on all platforms.
- **Why:** A user typing or pasting text with embedded control characters (e.g., tab, newline) would produce a valid-seeming search string that fails as a filename.
- **Suggestion:** Add control characters (ASCII 0-31) to the forbidden set. This is a simple addition: `char.code < 32`.

## Simplification Opportunities (PARETO)

### 1. Consider `isFileFriendlyName` as an Extension Function

The plan proposes an `object FileNameValidation` with a single function. This could be simpler as a top-level extension function:

```kotlin
// Instead of:
FileNameValidation.isFileFriendlyName(name)

// Consider:
name.isFileFriendlyFileName()
```

**Value:** Slightly more idiomatic Kotlin, no need to import an object. However, the object approach is also fine and provides a clear namespace - this is a **minor** suggestion.

### 2. The `isFileFriendlyName(SimpleSearchRequest)` Wrapper is Unnecessary

```kotlin
// Plan proposes:
private fun isFileFriendlyName(simpleSearchRequest: SimpleSearchRequest): Boolean {
    val searchString = simpleSearchRequest.originalSearchRequest.searchString
    return FileNameValidation.isFileFriendlyName(searchString)
}
```

This could be inlined:

```kotlin
suspend fun isEligible(simpleSearchRequest: SimpleSearchRequest): Boolean {
    val searchString = simpleSearchRequest.originalSearchRequest.searchString
    return areThereNoNotesWithSameName(simpleSearchRequest)
        && FileNameValidation.isFileFriendlyName(searchString)
}
```

**Value:** Removes unnecessary indirection. The private method adds no clarity since the call is self-documenting. However, keeping it for consistency with `areThereNoNotesWithSameName` is also acceptable.

## Minor Suggestions

### 1. Test Case Naming

The test cases in Phase 2 look good but consider using parameterized/data-driven tests more explicitly for the forbidden characters to ensure DRY compliance. The plan mentions this but doesn't show the exact structure.

### 2. Consider Adding a Constant for Forbidden Characters

The plan mentions `private val FORBIDDEN_CHARS` but doesn't specify if this should be `internal` or `private`. Consider making it `internal` so tests can reference it directly for documentation purposes, or keep it `private` with a companion `internal fun getForbiddenCharsForTesting()` if you want to verify the set in tests.

### 3. Error Message Clarity

For future UX enhancement, consider whether the validation should return a reason (enum or sealed class) rather than just a boolean. This would allow the UI to show "Cannot create note: name contains invalid character `:'" rather than a generic "invalid name" message. **However**, this is out of scope for the current feature and would add complexity - so NOT recommended for this iteration (80/20 applies).

## Strengths

1. **Correct abstraction placement:** `asgardCore` is the right location for general-purpose file utilities.
2. **Clear phased approach:** The separation of concerns (abstraction -> tests -> integration -> integration tests) is clean and allows for incremental verification.
3. **Cross-platform correctness:** The union of forbidden characters across Windows/macOS/Linux is correct and the plan correctly identifies that Windows is the most restrictive.
4. **Explicit scope limitation:** The decision to NOT handle Windows reserved names (CON, PRN, etc.) is a good PARETO call - edge case with low ROI.
5. **Proper test isolation:** The plan correctly identifies the need to mock/fake `NoteNameIndex` for unit tests.
6. **DRY test design:** Plan calls out data-driven tests for forbidden characters.

## Questions/Clarifications (Non-Blocking)

1. Should empty string check happen before or after the forbidden character check? (Doesn't affect correctness, just ordering preference.)
2. Should whitespace-only strings be normalized first (trim) or rejected as-is? The plan says "whitespace only -> invalid" which is correct, but the wording could be clearer.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. **Move test to `commonTest`** - Change `asgardCore/src/jvmTest/...` to `asgardCore/src/commonTest/...` for `FileNameValidationTest.kt`.
2. **Add control character validation** - Add `char.code < 32` to the forbidden character check.

### Optional Improvements

- Consider inlining the private wrapper method.
- Consider making `FORBIDDEN_CHARS` testable if desired.

---

*Reviewed by: PLAN_REVIEWER*
*Date: 2026-01-22*
