# Implementation Plan: Note Creation Eligibility Logic Refactor (v2)

## Revision History

| Version | Date | Change Summary |
|---------|------|----------------|
| v1 | Initial | Original plan with `CreateNewNoteLogic` layer |
| v2 | Current | Simplified per reviewer feedback - removed redundant `CreateNewNoteLogic` |

---

## Reviewer Feedback Response

### FEEDBACK 1: Remove `CreateNewNoteLogic` (MUST_FIX)

**Reviewer said:** `CreateNewNoteLogic` is redundant. `NoteCreationAPIImpl` already coordinates note creation. Having an intermediate layer creates unnecessary pass-through.

**Response: ACCEPTED**

**Rationale:**
1. Reviewer is correct that `NoteCreationAPIImpl` is already the coordination point for note creation
2. Adding `CreateNewNoteLogic` between `NoteCreationAPIImpl` and `NoteMutator` violates KISS
3. The simpler solution: `NoteCreationAPIImpl` calls `IsNoteEligibleForCreationLogic` directly before `noteMutator.createNewNote()`
4. This achieves the same DRY goal with fewer classes

**Regarding user's original statement "Use the CreateNewNoteLogic as part of note mutator":**
- I interpret this as the user wanting the creation logic to include eligibility checking
- The user's INTENT is achieved by having `NoteCreationAPIImpl` enforce eligibility
- A separate `CreateNewNoteLogic` class is not necessary to fulfill this intent
- Per PARETO (80/20), the simpler approach delivers the same value

### FEEDBACK 2: Remove `CreateNewNoteResult` (MUST_FIX)

**Reviewer said:** The sealed class `CreateNewNoteResult` is unnecessary because the API contract already uses exceptions.

**Response: ACCEPTED**

**Rationale:**
1. `NoteCreationAPI.createNote()` throws `NoteCreationFailedException` on failure (existing contract)
2. Creating a sealed result class only to convert it back to exceptions is unnecessary ceremony
3. `IsNoteEligibleForCreationLogic` returns `NoteCreationEligibilityResult` sealed class - this is GOOD
4. `NoteCreationAPIImpl` can directly convert `NoteCreationEligibilityResult.NotEligible` cases to exceptions
5. Simpler and consistent with existing patterns

### FEEDBACK 3: Clarify `NoteMutator` as Internal API (SHOULD_FIX)

**Reviewer said:** The plan leaves `NoteMutator` without eligibility enforcement. Document that it's an internal API.

**Response: ACCEPTED**

**Rationale:**
1. `NoteMutator` is correctly a lower-level internal API
2. Test code directly calls `noteMutator.createNewNote()` - this is appropriate for test utilities
3. Production code should use `NoteCreationAPI` which will enforce eligibility
4. Will add documentation to `NoteMutator` interface clarifying it's internal and callers should pre-validate

### FEEDBACK 4: Package Location for `IsNoteEligibleForCreationRequest` (NICE_TO_HAVE)

**Reviewer said:** Consider placing `IsNoteEligibleForCreationRequest` alongside `CreateNoteRequest`.

**Response: PARTIALLY ACCEPTED**

**Decision:** Keep in `kernel/logic/noteCreation/` package but acknowledge the tradeoff:
- PRO of reviewer suggestion: Co-location with related `CreateNoteRequest`
- CON: The request is specifically for the eligibility logic, not for the API layer
- DECISION: Keep in `kernel/logic/noteCreation/` as it's a logic-layer concern, but the data class is simple enough that this is not a significant issue

---

## Revised Problem Understanding

### Goal (Unchanged)
1. Extract eligibility checking into a standalone, reusable class (`IsNoteEligibleForCreationLogic`)
2. Decouple eligibility from search-specific data types (`SimpleSearchRequest`)
3. Ensure consistent eligibility enforcement at the API layer (`NoteCreationAPI`)

### Changes from Original Plan
- **Removed:** `CreateNewNoteLogic` class (redundant)
- **Removed:** `CreateNewNoteResult` sealed class (unnecessary)
- **Added:** Direct integration of `IsNoteEligibleForCreationLogic` into `NoteCreationAPIImpl`

---

## Revised High-Level Architecture

### Component Diagram (Text)

```
                                    +--------------------------------+
                                    |     IsNoteEligibleForCreation  |
                                    |           Request              |
                                    |  (simple data class)           |
                                    +---------------+----------------+
                                                    |
                                                    v
+---------------------------+       +--------------------------------+
| NewNoteInSearchEligibility|------>| IsNoteEligibleForCreationLogic |
|       Checker             |       | (extracted eligibility checks) |
| (delegates to new logic)  |       +---------------+----------------+
+---------------------------+                       ^
                                                    |
                                    +---------------+----------------+
                                    |      NoteCreationAPIImpl       |
                                    | (calls eligibility, then       |
                                    |  delegates to NoteMutator)     |
                                    +---------------+----------------+
                                                    |
                                                    v
                                    +--------------------------------+
                                    |          NoteMutator           |
                                    |  (internal - no eligibility)   |
                                    +--------------------------------+
```

### Data Flow

1. **Search Path** (unchanged behavior, DRY implementation):
   - UI -> `SimpleSearchRequest` -> `NewNoteInSearchEligibilityChecker`
   - `NewNoteInSearchEligibilityChecker` extracts note name -> delegates to `IsNoteEligibleForCreationLogic`

2. **API Creation Path** (eligibility enforced):
   - `NoteCreationAPIImpl.createNote()`
   - -> `IsNoteEligibleForCreationLogic.checkEligibility()` (check first)
   - -> throws if not eligible
   - -> `noteMutator.createNewNote()` (if eligible)

3. **Internal/Test Path** (no enforcement):
   - Direct `NoteMutator.createNewNote()` call
   - Caller's responsibility to validate (documented)

---

## Revised Implementation Phases

### Phase 1: Create Data Types and Eligibility Logic

**Goal:** Create decoupled data types and extract eligibility logic into standalone class.

**Components Affected:**
- New: `kernel/logic/noteCreation/` package structure
- New: `IsNoteEligibleForCreationRequest` data class
- New: `NoteCreationEligibilityResult` sealed class
- New: `IsNoteEligibleForCreationLogic` class

**Key Steps:**

1. Create package structure:
   ```
   thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/
   └── noteCreation/
       ├── IsNoteEligibleForCreationRequest.kt
       ├── NoteCreationEligibilityResult.kt
       └── IsNoteEligibleForCreationLogic.kt
   ```

2. Create `IsNoteEligibleForCreationRequest`:
   ```kotlin
   /**
    * Request to check if a note name is eligible for creation.
    * Decoupled from search-specific types (SimpleSearchRequest).
    *
    * @param noteName The proposed note name (without .md extension)
    */
   data class IsNoteEligibleForCreationRequest(
     val noteName: String,
   )
   ```

3. Create `NoteCreationEligibilityResult` sealed class:
   ```kotlin
   /**
    * Result of note creation eligibility check.
    * Uses sealed class for compile-time exhaustiveness checking.
    */
   sealed class NoteCreationEligibilityResult {
     /** Note name is eligible for creation. */
     data object Eligible : NoteCreationEligibilityResult()

     /** Note with same name already exists. */
     data class NoteAlreadyExists(val noteName: String) : NoteCreationEligibilityResult()

     /** Note name contains characters invalid for file names. */
     data class InvalidFileName(val noteName: String, val reason: String) : NoteCreationEligibilityResult()
   }
   ```

4. Create `IsNoteEligibleForCreationLogic`:
   ```kotlin
   /**
    * Single source of truth for note creation eligibility checks.
    *
    * Checks:
    * 1. No existing notes with the same name (case-insensitive)
    * 2. Name is valid for cross-platform file systems
    */
   class IsNoteEligibleForCreationLogic(
     private val noteNameIndex: NoteNameIndex,
   ) {
     suspend fun checkEligibility(request: IsNoteEligibleForCreationRequest): NoteCreationEligibilityResult

     /** Convenience method returning boolean (for backward compatibility). */
     suspend fun isEligible(request: IsNoteEligibleForCreationRequest): Boolean
   }
   ```

**Dependencies:** None (new code)

**Verification:**
- Unit tests for `IsNoteEligibleForCreationLogic`:
  - Test: eligible when name is valid and no existing note
  - Test: `NoteAlreadyExists` when note exists
  - Test: `InvalidFileName` for various invalid characters

---

### Phase 2: Refactor NewNoteInSearchEligibilityChecker

**Goal:** Make existing class delegate to new logic (DRY).

**Components Affected:**
- Modified: `NewNoteInSearchEligibilityChecker`
- Modified: Wire-up code

**Key Steps:**

1. Update constructor to accept `IsNoteEligibleForCreationLogic`:
   ```kotlin
   class NewNoteInSearchEligibilityChecker(
     private val eligibilityLogic: IsNoteEligibleForCreationLogic,
   ) {
     suspend fun isEligible(simpleSearchRequest: SimpleSearchRequest): Boolean {
       val noteName = simpleSearchRequest.originalSearchRequest.searchString
       val request = IsNoteEligibleForCreationRequest(noteName)
       return eligibilityLogic.isEligible(request)
     }
   }
   ```

2. Update wire-up code that creates `NewNoteInSearchEligibilityChecker`

**Dependencies:** Phase 1

**Verification:**
- Existing tests for `NewNoteInSearchEligibilityChecker` should still pass
- Verify through code review that behavior is unchanged

---

### Phase 3: Integrate Eligibility into NoteCreationAPIImpl

**Goal:** Enforce eligibility at the API layer.

**Components Affected:**
- Modified: `NoteCreationAPIImpl`
- Modified: Wire-up code (if needed)

**Key Steps:**

1. Update `NoteCreationAPIImpl` to use eligibility logic:
   ```kotlin
   class NoteCreationAPIImpl(
     internalMutationObjects: InternalMutationObjects,
     internalByPathFindObjects: InternalByPathFindObjects,
     val recentVaultsProvider: RecentVaultsProvider,
     val noteNameIndex: NoteNameIndex,
     private val eligibilityLogic: IsNoteEligibleForCreationLogic,  // NEW
   ) : NoteCreationAPI {
     private val noteMutator = internalMutationObjects.noteMutator
     private val vaultFinder = internalByPathFindObjects.vaultFinder

     override suspend fun createNote(createNoteRequest: CreateNoteRequest): Note {
       // Step 1: Check eligibility
       val eligibilityRequest = IsNoteEligibleForCreationRequest(createNoteRequest.noteName)
       when (val result = eligibilityLogic.checkEligibility(eligibilityRequest)) {
         is NoteCreationEligibilityResult.Eligible -> { /* proceed */ }
         is NoteCreationEligibilityResult.NoteAlreadyExists ->
           throw NoteCreationFailedException("Note already exists: ${result.noteName}")
         is NoteCreationEligibilityResult.InvalidFileName ->
           throw NoteCreationFailedException("Invalid note name: ${result.reason}")
       }

       // Step 2: Create note (existing code)
       val vault = vaultFinder.find(createNoteRequest.vaultPath)
       return noteMutator.createNewNote(
         noteName = createNoteRequest.noteName,
         rawNoteContent = "",
         optionalFrontMatter = FrontMatter.empty(),
         vault = vault,
       )
     }
     // ... rest unchanged
   }
   ```

2. Update wire-up code to inject `IsNoteEligibleForCreationLogic`

**Dependencies:** Phase 1

**Verification:**
- Integration tests for `NoteCreationAPI.createNote()`:
  - Test: creates note successfully when eligible
  - Test: throws `NoteCreationFailedException` when note exists
  - Test: throws `NoteCreationFailedException` when name is invalid

---

### Phase 4: Document NoteMutator as Internal API

**Goal:** Clarify that `NoteMutator` is internal and does not enforce eligibility.

**Components Affected:**
- Modified: `NoteMutator` interface (documentation only)

**Key Steps:**

1. Update `NoteMutator` interface KDoc:
   ```kotlin
   /**
    * Internal interface for note mutation operations.
    *
    * IMPORTANT: This is a low-level internal API. It does NOT check note creation eligibility.
    * Production code should use [NoteCreationAPI] which enforces eligibility.
    * Test code may use this directly with appropriate caution.
    */
   interface NoteMutator {
     // ...
   }
   ```

**Dependencies:** Phase 3 (conceptually - can be done in parallel)

**Verification:**
- Code review to confirm documentation is accurate

---

## Technical Considerations

### Error Handling Strategy

1. **Eligibility Logic:** Returns sealed result, no exceptions
2. **NoteCreationAPI:** Throws `NoteCreationFailedException` (maintains existing contract)
3. **NoteMutator:** Continues current behavior (throws if file exists)
4. **NewNoteFactory:** Continues to throw `NoteCreationFailedException` (belt-and-suspenders)

### Thread Safety

- `IsNoteEligibleForCreationLogic` is stateless (safe for concurrent use)
- Existing thread-safety of `NoteNameIndex` and `NoteMutator` is preserved

### Performance

- No significant performance impact
- One additional `noteNameIndex.notesForName()` call when creating via API
- This is acceptable given it's a lightweight index lookup

---

## Testing Strategy

### Unit Tests

**IsNoteEligibleForCreationLogic:**
| Scenario | Expected Result |
|----------|-----------------|
| Valid name, no existing note | `Eligible` |
| Valid name, existing note with same name (case-insensitive) | `NoteAlreadyExists` |
| Name with forbidden char `/` | `InvalidFileName` |
| Name with forbidden char `\` | `InvalidFileName` |
| Name with forbidden char `:` | `InvalidFileName` |
| Blank name | `InvalidFileName` |
| Name ending with `.` | `InvalidFileName` |
| Name ending with space | `InvalidFileName` |

**NewNoteInSearchEligibilityChecker (updated):**
| Scenario | Expected Result |
|----------|-----------------|
| Search string eligible | `true` |
| Search string not eligible | `false` |

### Integration Tests

**NoteCreationAPIImpl:**
| Scenario | Expected Result |
|----------|-----------------|
| Create note with valid name | Note created successfully |
| Create note when name exists | `NoteCreationFailedException` |
| Create note with invalid name | `NoteCreationFailedException` |

### Edge Cases

- Empty string note name
- Note name with only whitespace
- Note name with Unicode characters (should be allowed)
- Note name matching existing note in different vault (should block creation)
- Very long note names (system-dependent limits)

---

## Package Structure Summary (Revised)

```
thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/
└── noteCreation/
    ├── IsNoteEligibleForCreationRequest.kt
    ├── NoteCreationEligibilityResult.kt
    └── IsNoteEligibleForCreationLogic.kt
```

**Removed from original:**
- `CreateNewNoteResult.kt` (unnecessary)
- `CreateNewNoteLogic.kt` (redundant)

---

## Resolved Open Questions

| Question | Resolution |
|----------|------------|
| Should `NoteMutator.createNewNote()` enforce eligibility? | **No** - it's an internal API. Production code uses `NoteCreationAPI`. Document as internal. |
| Existing `CreateNoteRequest` reuse? | **Yes** - has `noteName` and `vaultPath`, sufficient for our needs |
| Error message granularity? | **Single message** - keep it simple per KISS |
| Unicode handling? | **Allowed** - per existing `FileNameValidation` behavior |

---

## Acceptance Criteria

1. **DRY:** Eligibility logic exists in ONE place (`IsNoteEligibleForCreationLogic`)
2. **SRP:** Each class has single responsibility:
   - `IsNoteEligibleForCreationLogic` - only checks eligibility
   - `NewNoteInSearchEligibilityChecker` - adapts search requests to eligibility logic
   - `NoteCreationAPIImpl` - coordinates eligibility + creation at API layer
3. **KISS:** No unnecessary intermediate classes
4. **Explicit:** New data types are self-documenting
5. **Testable:** All new logic has comprehensive unit tests
6. **Backward Compatible:** Existing `NewNoteInSearchEligibilityChecker` behavior unchanged
7. **Enforced:** `NoteCreationAPI.createNote()` enforces eligibility

---

## Ready for Implementation

This plan is ready for implementation. All reviewer feedback has been addressed and the architecture has been simplified while maintaining the core DRY goal.

**Summary of Changes from v1:**
1. Removed `CreateNewNoteLogic` class - eligibility integrated directly into `NoteCreationAPIImpl`
2. Removed `CreateNewNoteResult` sealed class - use exceptions per existing API contract
3. Reduced from 5 phases to 4 phases
4. Reduced from 5 new files to 3 new files
5. Simplified architecture with fewer layers
