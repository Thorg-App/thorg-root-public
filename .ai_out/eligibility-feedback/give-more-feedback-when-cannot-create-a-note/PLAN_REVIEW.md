# Plan Review: Give More Feedback When Cannot Create a Note

## Executive Summary

This is a **well-designed, straightforward plan** that follows project principles. The approach correctly leverages the existing `NoteCreationEligibilityResult` sealed class and proposes clean data flow changes. The phased approach is sensible. I have one blocking concern regarding the `noteNameForCreation` field's unclear purpose, and several minor suggestions for improvement.

## Critical Issues (BLOCKERS)

### 1. `noteNameForCreation` purpose unclear - needs clarification before implementation

- **Issue:** The plan states `noteNameForCreation` is "for future use (prefix search like `^some-string` -> `some-string`)" and "for now will equal the search query." This adds a field that has no current use case.
- **Impact:** Violates KISS and YAGNI principles. Adding unused structure now creates maintenance burden and confusion about what the field represents today vs. future intentions.
- **Recommendation:** Either:
  - (A) **Remove `noteNameForCreation` entirely** from this PR. Add it when the prefix search feature is implemented. The search query is already available client-side.
  - (B) **If kept**: Document WHY it exists now (even if just "placeholder for future prefix search feature") in the API field's KDoc/TSDoc. But option (A) is preferred.

## Major Concerns

### 1. Location of conversion function needs explicit decision

- **Concern:** Plan says "Add conversion function from `NoteCreationEligibilityResult` to `NoteCreationEligibilityApiReply` - Create as extension function or companion object method" but does not specify where.
- **Why:** This is a decision that affects maintainability. The conversion involves human-readable message generation, which should be in one place.
- **Suggestion:** Create the conversion function as:
  ```kotlin
  // In NoteCreationEligibilityApiReply.kt companion
  fun from(result: NoteCreationEligibilityResult, noteName: String): NoteCreationEligibilityApiReply
  ```
  This keeps the mapping logic with the API type and avoids spreading message generation logic.

### 2. `NewNoteInSearchEligibilityChecker` - avoid method proliferation

- **Concern:** Plan suggests keeping `isEligible()` "for backward compatibility during transition." But code review shows `isEligible()` delegates to `IsNoteEligibleForCreationLogic.isEligible()` which already exists.
- **Why:** Having both `isEligible()` returning boolean and `checkEligibility()` returning full result creates confusion.
- **Suggestion:** Simply replace `isEligible()` with `checkEligibility()` in one step. Callers that need boolean can use `result is Eligible`. This is cleaner than maintaining two methods.

## Simplification Opportunities (PARETO)

### 1. Remove `noteNameForCreation` from this PR (as noted above)
- **Current:** 3 fields in API reply (`isEligibleForNewNote`, `noteNameForCreation`, `reasonWhyNotEligible`)
- **Simpler:** 2 fields (`isEligibleForNewNote`, `reasonWhyNotEligible`)
- **Value:** Cleaner API, no unused fields, follows YAGNI. When prefix search is implemented, add the field then.

### 2. Consider combining `isEligibleForNewNote` boolean with reason
- **Current:** Separate boolean + nullable reason
- **Alternative:** Just use `reasonWhyNotEligible: String?` where `null` means eligible
- **Trade-off:** The plan's approach is more explicit and easier for clients to handle. I lean toward **keeping the current plan's approach** as it's more self-documenting. The boolean makes intent clear.

## Minor Suggestions

### 1. TypeScript interface placement
- The plan suggests creating `NoteCreationEligibility` interface either in a new file or in `SearchResponse.ts`. Given it's small and only used by `SearchResponse`, putting it in `SearchResponse.ts` is fine (simpler).

### 2. VSCode QuickPick disabled item handling
- The plan mentions "Mark as not pickable - this is informational only" for the cannot-create item. Verify VSCode QuickPick supports truly disabled items (not just styling). If not, the `onDidAccept` handler must explicitly ignore selection of `cannot-create` items (which the plan does mention).

### 3. Test naming convention
- For new Kotlin test file `NoteCreationEligibilityApiReplyTest.kt`, follow the existing pattern: extend `AsgardDescribeSpec` and use GIVEN/WHEN/THEN structure.

### 4. Human-readable messages - consider i18n future
- The plan hardcodes English messages. This is fine for now (80/20), but consider putting message strings in a companion object constants for future localization if needed.

## Strengths

1. **DRY compliance**: Correctly reuses existing `NoteCreationEligibilityResult` sealed class rather than duplicating logic.
2. **Compile-time safety**: Uses sealed class for exhaustive `when` handling on server side.
3. **Clear phased approach**: Server first, then client interface, then UI - enables incremental verification.
4. **Proper separation**: Server generates human-readable messages (single source of truth), client just displays.
5. **Testing strategy**: Covers unit tests for conversion, integration tests for API, and client-side tests for formatter.
6. **Identified affected files accurately**: The file list matches what I see in the codebase.

## Technical Verification

I verified the following against the actual codebase:

| Plan Assertion | Verified |
|---------------|----------|
| `NoteCreationEligibilityResult` exists with `Eligible`, `NoteAlreadyExists`, `NoteAlreadyExistsInVault`, `InvalidFileName` | YES - at `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityResult.kt` |
| `IsNoteEligibleForCreationLogic.checkEligibility()` exists | YES - returns `NoteCreationEligibilityResult` |
| `NewNoteInSearchEligibilityChecker.isEligible()` returns boolean | YES - delegates to `eligibilityLogic.isEligible()` |
| `SearchReply.isEligibleForNewNote` is boolean | YES |
| `NotesPreviewApiReply.isEligibleForNewNote` is boolean | YES |
| Client `SearchResponse.isEligibleForNewNote` is boolean | YES |
| `ThorgQuickPick` has discriminated union types | YES - `ThorgQuickPickNoteItem` and `ThorgQuickPickCreateNewItem` with `itemType` discriminator |
| `QuickPickFormatter.formatResultsForQuickSearchWithCreateOption` takes boolean | YES |

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required before implementation:**
1. **Clarify or remove `noteNameForCreation`** - either remove it from this PR scope (preferred) or provide clear documentation for why it's included now.

**Recommended but not blocking:**
2. Replace `isEligible()` with `checkEligibility()` directly rather than keeping both methods.
3. Explicitly specify conversion function location (recommend companion object in `NoteCreationEligibilityApiReply`).
