# Plan Reviewer - Private Notes

## Codebase Verification Summary

### What I Verified

1. **NewNoteInSearchEligibilityChecker** - Located at `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`
   - Confirmed: Uses `SimpleSearchRequest` (search-specific type)
   - Confirmed: Has two checks: `areThereNoNotesWithSameName()` and `isFileFriendlyName()`
   - Confirmed: Depends on `NoteNameIndex`

2. **NoteMutatorImpl.createNewNote()** - Located at `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/NoteMutatorImpl.kt`
   - Confirmed: Delegates directly to `newNoteFactory.createNewNote()` - NO eligibility check

3. **NoteCreationAPIImpl.createNote()** - Located at `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/NoteCreationAPIImpl.kt`
   - Confirmed: Delegates to `noteMutator.createNewNote()` - NO eligibility check
   - Current dependencies: `noteMutator`, `vaultFinder`, `recentVaultsProvider`, `noteNameIndex`

4. **CreateNoteRequest** - Located at `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/note/creation/CreateNoteRequest.kt`
   - Confirmed: `data class CreateNoteRequest(val noteName: String, val vaultPath: FilePath)`
   - Sufficient for the use case

5. **FileNameValidation** - Located at `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`
   - Confirmed: Cross-platform in commonMain
   - Confirmed: Checks for blank, forbidden chars, control chars, forbidden suffixes

6. **Wire-up** - Found in `ThorgKernelBuilder.kt` lines 326-330
   - `NewNoteInSearchEligibilityChecker` is constructed with `noteNameIndex`

7. **kernel/logic/** directory - Confirmed EMPTY (new code will go here)

### Usage of NewNoteInSearchEligibilityChecker

Found usage in:
- `SearchIndexImpl` constructor (line 34)
- `SearchQueryExecutorImpl` constructor (line 32)
- `InternalSearchObjects` data class (line 65)
- `ThorgKernelBuilder` construction (lines 327-330)
- Test file: `NewNoteInSearchEligibilityCheckerTest`

This confirms the checker is only used in the search flow currently.

## Analysis Notes

### Why CreateNewNoteLogic is Over-Engineering

The plan proposes:
```
NoteCreationAPIImpl -> CreateNewNoteLogic -> NewNoteFactory
                                         -> IsNoteEligibleForCreationLogic
```

But the simpler structure is:
```
NoteCreationAPIImpl -> IsNoteEligibleForCreationLogic
                    -> NoteMutator -> NewNoteFactory
```

`CreateNewNoteLogic` serves no unique purpose that `NoteCreationAPIImpl` doesn't already serve. Both "coordinate" the creation process. Adding an intermediate layer violates KISS without benefit.

### The Real Problem

The actual value is:
1. Extract eligibility checks from `NewNoteInSearchEligibilityChecker` into `IsNoteEligibleForCreationLogic`
2. Make `NewNoteInSearchEligibilityChecker` delegate to the new logic (DRY)
3. Have `NoteCreationAPIImpl` also use the eligibility logic (single enforcement point for API)

This is achievable with just:
- `IsNoteEligibleForCreationRequest` (data class)
- `NoteCreationEligibilityResult` (sealed class)
- `IsNoteEligibleForCreationLogic` (logic class)
- Modifications to `NewNoteInSearchEligibilityChecker`
- Modifications to `NoteCreationAPIImpl`

No need for `CreateNewNoteLogic` or `CreateNewNoteResult`.

### Decision on NoteMutator

`NoteMutator` is a lower-level interface. Looking at the code, it:
- Creates notes
- Writes to files
- Deletes notes
- Handles events

It's designed as an internal mutation layer. Adding eligibility here would be redundant if the API layer already checks. The plan's recommendation to keep it as-is is correct, but it needs explicit documentation.

## Key Review Points

1. **Blocking:** `CreateNewNoteLogic` is unnecessary complexity
2. **Blocking:** `CreateNewNoteResult` adds ceremony without value (API uses exceptions)
3. **Non-blocking:** Open questions should be resolved before implementation
4. **Non-blocking:** Package location is a minor concern
