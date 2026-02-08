# Plan Review: New Notes to Have Dashes (Spaces-to-Dashes in Search Note Creation)

## Executive Summary

This is a well-structured, minimal-scope plan for a straightforward change. The SRP analysis is sound, the utility placement in `NoteNameUtil` is correct, and test coverage is thorough. Two behavioral edge cases in existing tests need careful handling -- the plan identifies them but the proposed behavior changes deserve scrutiny. One open question (multiple consecutive spaces) should be resolved before implementation.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

### 1. Behavior change: "whitespace only" and "ends with space" tests

- **Concern:** The plan proposes that `"   "` (whitespace only) should become `"---"` and be **eligible**, and `"note-ending-with-space "` should become `"note-ending-with-space-"` and be **eligible**. These feel like degenerate inputs that a user would not intentionally create as note names.
- **Why:** A note named `"---"` has no informational value. A trailing dash (`"note-ending-with-space-"`) looks like an incomplete hierarchy separator. While technically valid file names, they produce poor UX.
- **Recommendation:** Consider **trimming** the search string before replacing spaces with dashes. This would be `searchString.trim().replace(' ', '-')`. This is still KISS -- one additional call -- and produces much more sensible results:
  - `"   "` -> `""` (blank) -> still ineligible (caught by `NameIsBlank` validation). Test stays as-is.
  - `"note-ending-with-space "` -> `"note-ending-with-space"` -> eligible. Test assertion changes to `true`.
  - `" hello "` -> `"hello"` -> eligible. Clean name.
  - `"hi world there"` -> `"hi-world-there"` -> correct, unchanged.

  This avoids changing the "whitespace only" test behavior entirely (it remains ineligible, which is the correct user expectation) and produces cleaner note names. The plan's `fromSearchString` method would become: `searchString.trim().replace(TITLE_WORD_SEPARATOR, NOTE_NAME_WORD_SEPARATOR)` -- still a one-liner, still DRY with the constants.

  **Impact:** If the plan owner disagrees with trimming, the current approach is technically correct (validation catches bad names downstream). But I strongly recommend trimming as the more user-friendly default.

### 2. Method naming: `fromSearchString` implies type conversion, not formatting

- **Concern:** `fromSearchString` reads like a factory method that creates a `NoteNameUtil` from a search string. But it returns a `String`.
- **Why:** Principle of Least Surprise. `from*` typically implies constructing the owning type.
- **Recommendation:** Name it `searchStringToNoteName(searchString: String): String`. This clearly communicates the transformation direction. Alternative: `convertSearchStringToNoteName`.

## Simplification Opportunities (PARETO)

### Use `TITLE_WORD_SEPARATOR` constant instead of hardcoded space char

The plan says "replaces spaces with the existing `NOTE_NAME_WORD_SEPARATOR` constant." Good. But to be fully DRY, the space character should also use the existing `TITLE_WORD_SEPARATOR = " "` constant, not a literal `' '`. The method body should be:

```kotlin
fun searchStringToNoteName(searchString: String): String =
    searchString.trim().replace(TITLE_WORD_SEPARATOR, NOTE_NAME_WORD_SEPARATOR)
```

This makes both sides of the mapping use the named constants from `NoteNameUtil`. If the separator conventions ever change, this method changes automatically.

## Minor Suggestions

1. **Test for `fromSearchString` / `searchStringToNoteName`:** The plan lists `"  leading trailing  "` as a test case. If trimming is adopted, this test case should be `"  leading trailing  "` -> `"leading-trailing"`. Update accordingly.

2. **Multiple consecutive spaces (Open Question 1):** I agree with the plan's recommendation of simple replace for now (KISS). If trimming is adopted, the only remaining "multiple spaces" case is internal (e.g., `"a  b"` -> `"a--b"`). This is acceptable -- the user explicitly typed two spaces. Collapsing could be a follow-up. Resolving this as: **simple replace, no collapsing**.

3. **Open Question 2 (leading/trailing spaces):** Resolved by trimming recommendation above. Trim before replacing.

4. **Integration test addition:** The two proposed integration test cases (search `"my note"` matching existing `"my-note"`, and search `"new note"` producing `noteNameForCreation = "new-note"`) are valuable and well-scoped.

5. **NoteNameUtilTest location:** The test file is at `.../shallowParse/impl/NoteNameUtilTest.kt` but `NoteNameUtil` is in `.../noteName/NoteNameUtil.kt`. The test package does not match the source package. This is a pre-existing issue; do not fix it in this PR (out of scope), but worth noting.

## Strengths

- **Correct SRP analysis:** The plan correctly identifies that the search-to-note-name transformation belongs in `NewNoteInSearchEligibilityChecker` (the bridge between search and note creation domains), while the convention knowledge (what separator to use) belongs in `NoteNameUtil`.
- **DRY with existing constants:** Using `NOTE_NAME_WORD_SEPARATOR` rather than hardcoding `"-"` is the right call.
- **No client changes needed:** The transformation is server-side only, keeping the TypeScript layer thin.
- **Thorough test plan:** Covering unit tests for the utility, updated behavior tests for the checker, and integration tests for the full flow.
- **Clear scope:** No over-engineering. Single-point change with test updates. This is a good example of 80/20 thinking.
- **Correct identification that `NoteCreationEligibilityApiReplyTest` needs no changes:** The plan correctly traces that the transformation happens upstream.

## Verdict

- [x] **APPROVED WITH MINOR REVISIONS**
- The plan is sound and well-reasoned. The revisions are:
  1. **Trim the search string** before replacing spaces (Major Concern #1). This resolves Open Question #2, keeps the "whitespace only" test behavior unchanged, and produces cleaner note names.
  2. **Rename `fromSearchString`** to `searchStringToNoteName` (Major Concern #2) for clarity.
  3. **Use `TITLE_WORD_SEPARATOR`** for the space character in the replacement (Simplification Opportunity).
- These are inline adjustments; **PLAN_ITERATION can be skipped** -- the implementor can incorporate these directly.
