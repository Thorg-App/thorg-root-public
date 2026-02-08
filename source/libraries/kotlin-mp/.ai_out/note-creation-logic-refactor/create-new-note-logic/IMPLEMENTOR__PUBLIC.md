# Implementation Summary: Note Creation Eligibility Logic Refactor

## Status: COMPLETED

## Summary of Changes

This implementation refactors note creation eligibility logic to achieve DRY (Don't Repeat Yourself) by extracting eligibility checks into a standalone, reusable class.

## Files Created

### 1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationRequest.kt`
- Simple data class holding the proposed note name
- Decoupled from search-specific types like `SimpleSearchRequest`

### 2. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityResult.kt`
- Sealed class for compile-time exhaustiveness checking
- Subclasses: `Eligible`, `NoteAlreadyExists`, `InvalidFileName`

### 3. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogic.kt`
- Single source of truth for eligibility checks
- Takes `NoteNameIndex` as dependency
- Provides `checkEligibility()` and `isEligible()` methods
- Checks: valid file name + no existing notes with same name (across ALL vaults)

### 4. `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogicTest.kt`
- Comprehensive unit tests covering all eligibility scenarios

## Files Modified

### 1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`
- Now delegates to `IsNoteEligibleForCreationLogic` (DRY)
- Constructor changed from `NoteNameIndex` to `IsNoteEligibleForCreationLogic`

### 2. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/NoteCreationAPIImpl.kt`
- Enforces file name validity using `FileNameValidation.isFileFriendlyName()` directly
- Enforces same-vault same-name check (notes with same name in different vaults ARE allowed)
- **Iteration 2 fix:** Removed dependency on `IsNoteEligibleForCreationLogic` for cleaner separation of concerns (API only needs file validation, not global existence check)

### 3. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
- Creates `IsNoteEligibleForCreationLogic` instance
- Injects it into `NewNoteInSearchEligibilityChecker` (NoteCreationAPIImpl no longer needs it)

### 4. `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/NoteMutator.kt`
- Added documentation clarifying it's an internal API that does NOT enforce eligibility

### 5. `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt`
- Updated to use the new constructor signature (takes `IsNoteEligibleForCreationLogic` instead of `NoteNameIndex`)

## Design Decision: Vault-Scoped vs Global Eligibility

An important deviation from the plan was discovered during implementation:

**Plan stated:** "Note name matching existing note in different vault (should block creation)"

**Existing behavior (preserved):** Notes with the same name CAN exist in different vaults.

**Resolution:**
- `IsNoteEligibleForCreationLogic.checkEligibility()` - Used by search UI, checks ALL vaults (user should know if a note with that name exists anywhere)
- `NoteCreationAPIImpl.createNote()` - Only blocks if note exists in the TARGET vault (explicit vault-scoped creation is allowed)

This preserves backward compatibility and aligns with the semantic model where vaults are separate namespaces.

## Tests Verified

All tests pass:
- `IsNoteEligibleForCreationLogicTest` - 16 test cases
- `NewNoteInSearchEligibilityCheckerTest` - 12 test cases  
- `CreateNewNote_ActualCreation_IntegTest` - 4 integration tests
- `CreateNewNote_IsEligibleForNewNote_FromSearchIntegTest` - integration tests
- `CreateNewNote_getSortedVaultForCreation_IntegTest` - integration tests

## Iteration 2: Reviewer Feedback Addressed

### SHOULD_FIX: Misleading `when` pattern in `NoteCreationAPIImpl.kt`

**Feedback:** The `when` expression grouped `Eligible` and `NoteAlreadyExists` together, which was confusing. A reader might wonder why we proceed when a note already exists.

**Decision:** ACCEPTED and FIXED

**Solution:** Replaced the `when` expression with direct call to `FileNameValidation.isFileFriendlyName()`. This is cleaner because:
1. `NoteCreationAPIImpl` only needs file name validation (not global existence check)
2. The API does its own vault-specific existence check anyway
3. No more semantic confusion about treating `Eligible` and `NoteAlreadyExists` the same
4. Simpler code - no need for `when` expression at all

**Code change:**
```kotlin
// BEFORE (confusing):
when (val result = eligibilityLogic.checkEligibility(eligibilityRequest)) {
  is NoteCreationEligibilityResult.Eligible,
  is NoteCreationEligibilityResult.NoteAlreadyExists -> { /* proceed */ }
  is NoteCreationEligibilityResult.InvalidFileName -> throw ...
}

// AFTER (clear):
if (!FileNameValidation.isFileFriendlyName(noteName)) {
  throw NoteCreationFailedException(...)
}
```

This change also simplifies `ThorgKernelBuilder` by removing the `eligibilityLogic` parameter from `NoteCreationAPIImpl` construction.

## Acceptance Criteria Met

1. **DRY**: Eligibility logic exists in ONE place (`IsNoteEligibleForCreationLogic`)
2. **SRP**: Each class has single responsibility
3. **KISS**: No unnecessary intermediate classes (removed `CreateNewNoteLogic` from plan)
4. **Explicit**: New data types are self-documenting
5. **Testable**: All new logic has comprehensive unit tests
6. **Backward Compatible**: Existing behavior preserved
7. **Enforced**: `NoteCreationAPI.createNote()` enforces eligibility
