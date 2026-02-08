# Plan Review

## Executive Summary

The plan is well-structured, technically accurate, and follows existing patterns in the codebase. It correctly identifies the files to modify, the types to extend, and the implementation order. Minor concerns around the `NotePreviewApiReply` conversion complexity and one missing acceptance criterion (handling `NoteAlreadyExistsInVault` result variant). Overall, **ready for implementation with minor adjustments**.

## Overall Assessment

**APPROVED WITH MINOR REVISIONS**

## Strengths

1. **Thorough Discovery**: The plan correctly identified all 4 variants of `NoteCreationEligibilityResult` sealed class and the existing conversion logic in `NoteCreationEligibilityApiReply.from()`.

2. **Correct File Paths**: All file paths are accurate and match the actual codebase structure.

3. **Pattern Reuse**: The vault picker implementation correctly references `CreateNewNoteHandler.showVaultPicker()` pattern using `AsgardQuickPick<T>` - this is the established pattern.

4. **Good Enum Design**: Collapsing `NoteAlreadyExists` and `NoteAlreadyExistsInVault` into single enum value `NOTE_ALREADY_EXISTS` is the right call. The distinction is internal to the server logic; clients only care that the note exists.

5. **Backward Compatibility**: Keeping `reasonWhyNotEligible` for human-readable display is correct - avoids breaking changes.

6. **Test Plan**: Test cases are well-structured with GIVEN/WHEN/THEN pattern matching codebase standards.

7. **Implementation Order**: The dependency ordering (server changes before client changes) is correct.

## Issues Found

### MAJOR Issues (Require Clarification)

**Issue 1: `NotePreviewApiReply.from()` Requires `PreviewConversionRequest`**

The plan acknowledges this challenge in Section 5.2 but the "Option B" recommendation is vague. Looking at the actual `NotePreviewApiReply.from()` implementation:

```kotlin
suspend fun from(
  note: Note,
  previewConversionRequest: PreviewConversionRequest,
): NotePreviewApiReply
```

This is a **suspend function** requiring:
- `PreviewConversionRequest` (which contains `lengthForNoteNameTruncation`)
- Access to note's markdown content (`note.markdownContentRaw()`)

**Impact**: The plan states "use a simple factory method that doesn't require truncation config" but doesn't specify how to create this. The existing `from()` method does markdown truncation which requires suspension.

**Recommendation**: One of the following approaches:

A. **Pass `PreviewConversionRequest` through the call chain** - `NewNoteInSearchEligibilityChecker.checkEligibility()` already receives `SimpleSearchRequest` which could carry truncation length.

B. **Create a minimal `fromMinimal(note: Note): NotePreviewApiReply` companion function** that uses a reasonable default (e.g., full note name, minimal truncated markdown). This is simpler but adds a new code path.

C. **Re-evaluate: Does the client actually need full `NotePreview`?** The client only needs note ID, name, and vault path for navigation. Consider creating a lighter `ExistingNoteReference` data class instead of reusing `NotePreviewApiReply`. This follows KISS better.

The plan should specify which approach to use.

---

### MINOR Issues (Inline Fixable)

**Issue 2: Missing `NoteAlreadyExistsInVault` Handling**

The `NoteCreationEligibilityResult` has 4 variants:
1. `Eligible`
2. `NoteAlreadyExists` - used by `checkEligibility()` (any vault)
3. `NoteAlreadyExistsInVault` - used by `checkEligibilityForVault()` (specific vault)
4. `InvalidFileName`

The plan correctly identifies that `NoteAlreadyExists` should populate `existingNotes`, but doesn't explicitly state what happens for `NoteAlreadyExistsInVault`. Looking at the code, `checkEligibilityForVault()` is used for vault-specific creation (not search), so it likely won't return existing notes in the search flow.

**Recommendation**: Clarify in Section 5.2 that `NoteAlreadyExistsInVault` should also map to `reason = NOTE_ALREADY_EXISTS` with an empty `existingNotes` list (since the caller already knows which vault), OR populate with the single note in that vault if available. This maintains the enum simplification strategy.

**Issue 3: Plan Section 5.3 Outdated**

Section 5.3 mentions "Inject `NoteNameIndex`" into `NewNoteInSearchEligibilityChecker` but then the "Better Approach" at the end of Section 5 supersedes this by modifying `NoteCreationEligibilityResult.NoteAlreadyExists` to include `existingNotes: List<Note>`. The plan should remove or strike through the outdated approach in 5.3.

**Issue 4: TypeScript `NotePreview` Interface Check**

The TypeScript `NotePreview` interface (in `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/Note.ts`) differs slightly from Kotlin:
- TS has `title: string` (non-nullable)
- Kotlin has `title: String? = null` (nullable)

If we return notes from the server with null titles, this could cause runtime issues. The plan should note this and ensure test coverage for the serialization edge case.

**Issue 5: Missing Import in TypeScript**

Section 6.1 adds `NoteCreationEligibilityReason` type and uses `NotePreview[]` in `NoteCreationEligibility` interface. The file `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/SearchResponse.ts` currently imports `MatchedNotePreview` but not `NotePreview`. The plan should note that `NotePreview` import needs to be added.

**Issue 6: `EditorActions.openNote()` Method Exists?**

Section 6.4 references `this.editorActions.openNote(existingNotes[0])` but `CreateNewNoteHandler` uses `this.editorActions.openNote(createResponse.note)` which takes a `Note` (not `NotePreview`). The plan also mentions `this.editorActions.openNoteInEditor()` which takes `MatchedNotePreview`. Need to verify which method exists and what type it accepts, or if a new method needs to be added.

Looking at `QuickSearchProvider`, it uses `this.editorActions.openNoteInEditor(selected.matched)` which takes `MatchedNotePreview`. The `NotePreview` and `Note` types are different.

**Recommendation**: The plan should specify either:
- Add a new `EditorActions.openNotePreview(note: NotePreview)` method, OR
- Use existing method by converting `NotePreview` to the expected type

---

## Inline Adjustments Made

1. **Section 5.3 Clarification**: The "Better Approach" in Section 5 makes section 5.3 partially redundant. During implementation, follow the "Better Approach" (modify `NoteCreationEligibilityResult.NoteAlreadyExists` to include `existingNotes`).

2. **Section 6.1 Import**: When modifying `SearchResponse.ts`, add import for `NotePreview` type.

---

## Simplification Opportunities (PARETO)

1. **Consider lighter type for existingNotes**: Instead of full `NotePreviewApiReply[]` (which requires markdown truncation), consider a minimal `ExistingNoteForNavigation` with just `{ id, name, vaultPath }`. This is all the client needs for navigation. However, this adds a new type - weigh this against the complexity of passing `PreviewConversionRequest` through the call chain.

2. **Defer multi-vault vault picker**: If most users have single vault, the multi-vault picker could be Phase 2. However, the code already exists in `CreateNewNoteHandler` so reuse is low-cost. **Keep as-is**.

---

## Test Coverage Gaps

1. **Server test for multiple existing notes**: The plan mentions "2 notes" case but should also test single note case explicitly.

2. **Client test for `INVALID_FILE_NAME` doing nothing**: Currently listed but worth emphasizing - this is regression prevention.

3. **Edge case: Zero existing notes with `NOTE_ALREADY_EXISTS`**: Should this be possible? If not, add assertion in server code.

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS ITERATION
- [ ] REJECTED

**Required Actions Before Implementation**:

1. **Clarify `NotePreviewApiReply` conversion strategy** (Major Issue 1) - Decide between:
   - Option A: Pass `PreviewConversionRequest` through
   - Option B: Create `fromMinimal()` factory
   - Option C: Use lighter type for navigation

2. **Verify `EditorActions` method** (Minor Issue 6) - Check what method exists for opening a note from `NotePreview`.

The plan is solid and implementation can proceed once these clarifications are made. The codebase patterns are correctly identified and the implementation order is appropriate.
