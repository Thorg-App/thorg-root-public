# Private Planning Notes: Note Creation Eligibility Logic Refactor (v2)

## Revision Summary

**v2 Changes:** Simplified per reviewer feedback. Removed `CreateNewNoteLogic` and `CreateNewNoteResult`.

---

## Codebase Investigation Summary

### Key Files Analyzed

| File | Path | Key Insights |
|------|------|--------------|
| `NewNoteInSearchEligibilityChecker` | `thorgCore/.../index/searchIndex/impl/` | Uses `SimpleSearchRequest.originalSearchRequest.searchString` for note name. Has anchor point. |
| `NoteMutatorImpl` | `thorgCore/.../mutate/impl/` | Calls `newNoteFactory.createNewNote()` directly. No eligibility check. |
| `NoteCreationAPIImpl` | `thorgCore/.../kernel/impl/internalApi/` | Calls `noteMutator.createNewNote()`. Has `noteNameIndex` dependency already. **This is the coordination point.** |
| `NewNoteFactory` | `thorgCore/.../mutate/newNote/` | Interface with `createNewNote()` and `createNewNoteWithoutSavingToFile()` |
| `NewNoteFactoryImpl` | `thorgCore/.../mutate/newNote/impl/` | Has `verifyFileDoesNotExistOrThrow()` - partial protection but after note object created |
| `FileNameValidation` | `asgardCore/.../file/` | Cross-platform. Object with `isFileFriendlyName()` |
| `NoteNameIndex` | `thorgCore/.../index/nameIndex/` | Interface with `notesForName(noteNameLowercase)` |
| `CreateNoteRequest` | `thorgCore/.../kernel/data/internalApi/note/creation/` | Simple data class with `noteName` and `vaultPath` |

### Callers of `noteMutator.createNewNote()`

| Caller | Location | Purpose |
|--------|----------|---------|
| `NoteCreationAPIImpl` | Production | Public API - **WILL enforce eligibility** |
| `ThorgKernelTestExtensions` | Test tools | Test utility - internal, no eligibility needed |
| `TestNoteFactoryImpl` | Test tools | Test utility - internal, no eligibility needed |
| Load tests | Test code | Tests - internal, no eligibility needed |

**Conclusion:** Only `NoteCreationAPIImpl` needs eligibility enforcement. Test code intentionally bypasses for flexibility.

### Anchor Points to Preserve

- `NewNoteInSearchEligibilityChecker`: `@AnchorPoint("anchor_point.gZBjlBz9TLUtZ0rKYsAvmzQf.E")`
- `NoteCreationAPI`: `@AnchorPoint("anchor_point.UjGwYi0ZIpEk6Xla1Qez6X14.E")`
- `NoteCreationAPI.createNote`: `@AnchorPoint("anchor_point.oguTJ9dZvETCHEjzmwYceyWb.E")`

---

## Design Decisions (Revised)

### 1. Removed CreateNewNoteLogic (Changed from v1)

**v1 Decision:** Create `CreateNewNoteLogic` to coordinate eligibility + creation
**v2 Decision:** Remove - integrate directly into `NoteCreationAPIImpl`

**Rationale:**
- Reviewer correctly identified this as redundant
- `NoteCreationAPIImpl` already IS the coordination point
- Adding another layer violates KISS
- Direct integration achieves same DRY goal

### 2. Removed CreateNewNoteResult (Changed from v1)

**v1 Decision:** Create sealed class for detailed results
**v2 Decision:** Remove - use exceptions per existing API contract

**Rationale:**
- `NoteCreationAPI.createNote()` already throws `NoteCreationFailedException`
- Converting sealed result to exception is unnecessary ceremony
- Keep `NoteCreationEligibilityResult` for the eligibility logic (good design)
- Let `NoteCreationAPIImpl` translate to exceptions

### 3. Location Choice: `kernel/logic/noteCreation/`

**Unchanged from v1.**

**Rationale:**
- Groups note creation eligibility concerns together
- Separate from `mutate/` which is lower-level
- Separate from `kernel/data/` which is for API data types
- Eligibility is a logic concern, not a data concern

### 4. Keep NoteMutator Unchanged (Reinforced)

**Unchanged from v1, now explicitly documented.**

**Rationale:**
- It's a lower-level internal interface
- Test code needs to bypass eligibility for flexibility
- Adding eligibility would change its contract
- Document that production code should use `NoteCreationAPI`

---

## Implementation Notes

### IsNoteEligibleForCreationLogic Implementation

```kotlin
class IsNoteEligibleForCreationLogic(
  private val noteNameIndex: NoteNameIndex,
) {
  suspend fun checkEligibility(request: IsNoteEligibleForCreationRequest): NoteCreationEligibilityResult {
    val noteName = request.noteName

    // Check file name validity first (fast, no I/O)
    if (!FileNameValidation.isFileFriendlyName(noteName)) {
      return NoteCreationEligibilityResult.InvalidFileName(
        noteName = noteName,
        reason = "Name contains characters invalid for file systems"
      )
    }

    // Check if note exists (requires index lookup)
    val existingNotes = noteNameIndex.notesForName(noteName.lowercase())
    if (existingNotes.isNotEmpty()) {
      return NoteCreationEligibilityResult.NoteAlreadyExists(noteName)
    }

    return NoteCreationEligibilityResult.Eligible
  }

  suspend fun isEligible(request: IsNoteEligibleForCreationRequest): Boolean {
    return checkEligibility(request) is NoteCreationEligibilityResult.Eligible
  }
}
```

### NoteCreationAPIImpl Changes

```kotlin
override suspend fun createNote(createNoteRequest: CreateNoteRequest): Note {
  // NEW: Check eligibility first
  val eligibilityRequest = IsNoteEligibleForCreationRequest(createNoteRequest.noteName)
  when (val result = eligibilityLogic.checkEligibility(eligibilityRequest)) {
    is NoteCreationEligibilityResult.Eligible -> { /* proceed */ }
    is NoteCreationEligibilityResult.NoteAlreadyExists ->
      throw NoteCreationFailedException("Note already exists: ${result.noteName}")
    is NoteCreationEligibilityResult.InvalidFileName ->
      throw NoteCreationFailedException("Invalid note name: ${result.reason}")
  }

  // EXISTING: Create note
  val vault = vaultFinder.find(createNoteRequest.vaultPath)
  return noteMutator.createNewNote(
    noteName = createNoteRequest.noteName,
    rawNoteContent = "",
    optionalFrontMatter = FrontMatter.empty(),
    vault = vault,
  )
}
```

### Wire-up Changes Needed

1. Create `IsNoteEligibleForCreationLogic` in kernel builder
2. Pass to both `NewNoteInSearchEligibilityChecker` and `NoteCreationAPIImpl`
3. `NoteCreationAPIImpl` already has `noteNameIndex` so wire-up should be straightforward

---

## Test File Locations

Following existing patterns:
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogicTest.kt`

---

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Breaking existing search eligibility behavior | Keep `NewNoteInSearchEligibilityChecker` interface unchanged, only change implementation |
| Race condition between eligibility check and creation | `NewNoteFactoryImpl` already has `verifyFileDoesNotExistOrThrow()` as backup |
| Wire-up complexity | `IsNoteEligibleForCreationLogic` has single dependency (`NoteNameIndex`), already available in relevant places |

---

## Reviewer Feedback Tracking

| Feedback | Status | Notes |
|----------|--------|-------|
| Remove `CreateNewNoteLogic` | ACCEPTED | Redundant with `NoteCreationAPIImpl` |
| Remove `CreateNewNoteResult` | ACCEPTED | Use exceptions per existing contract |
| Document `NoteMutator` as internal | ACCEPTED | Add KDoc clarification |
| Package location for request | PARTIALLY ACCEPTED | Keep in `kernel/logic/noteCreation/` |

---

## Next Steps for Implementor

1. Start with Phase 1 - create data types and `IsNoteEligibleForCreationLogic`
2. Write tests FIRST (TDD)
3. Phase 2 - refactor `NewNoteInSearchEligibilityChecker` to delegate
4. Phase 3 - integrate eligibility into `NoteCreationAPIImpl`
5. Phase 4 - update `NoteMutator` documentation
6. Run full test suite after each phase

---

## Questions Resolved

1. **Why not CreateNewNoteLogic?** - Reviewer correctly identified it as redundant. `NoteCreationAPIImpl` is already the coordination point.

2. **What other consumers of `NoteMutator.createNewNote()` exist?** - Test utilities only. They intentionally bypass eligibility for test flexibility. This is correct behavior.

3. **Is `NoteCreationAPI` the only public API for note creation?** - Yes. Enforcing eligibility there is sufficient.
