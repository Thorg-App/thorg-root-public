# Plan Review: KernelInternalAPI.createNote Implementation

## Overall Assessment: **APPROVE WITH MINOR SUGGESTIONS**

The plan is solid, well-reasoned, and follows project principles. The design decisions are sound and the implementation approach is straightforward. I have a few suggestions for improvement but nothing that blocks approval.

---

## Strengths

### 1. Excellent Design Decisions

**suspend vs non-suspend**: The decision to make the API method `suspend fun` is absolutely correct. Using `runBlocking` would be a hack and violate project principles. The plan correctly identifies this and chooses the proper approach.

**Return Type**: Changing from `Unit` to `Note` is pragmatic - provides useful information without extra cost, and callers can ignore it if not needed. Good PARETO thinking.

**Missing Parameters**: Adding `rawNoteContent` and `optionalFrontMatter` with sensible defaults is the right choice. Provides flexibility without complexity.

### 2. Proper Exception Handling Philosophy

Creating `VaultNotFoundException` as a user-caused exception is correct. The plan properly distinguishes between:
- User-caused errors (invalid vault path) → `AsgardUserCausedException`
- Programming errors → `AsgardIllegalStateException`

Letting `NoteCreationFailedException` bubble up is appropriate - no need to wrap it.

### 3. Clear Implementation Steps

The plan breaks down the work into logical, manageable steps. Each step is specific and actionable.

### 4. Good Testing Strategy

The plan identifies the right test cases and properly separates unit tests from integration tests.

---

## Concerns & Suggestions

### 1. Exception Catching Strategy - Minor Concern

**Issue**: The plan catches `AsgardIllegalStateException` and checks the message with string matching:

```kotlin
catch (e: AsgardIllegalStateException) {
  if (e.message?.contains("no_vault_found") == true) {
    throw VaultNotFoundException(createNoteRequest.vaultPath)
  }
  throw e
}
```

**Why this is fragile**:
- String matching on exception messages is brittle
- If VaultFinder message changes from "no_vault_found_for_file" to something else, this breaks silently
- The message check is loose (`contains` instead of exact match)

**Recommendations** (in order of preference):

**Option A (Best)**: Change `VaultFinder` to throw `VaultNotFoundException` directly
- VaultFinder already has all the context to throw the right exception
- Eliminates the need for exception translation
- More robust and cleaner

**Option B (Acceptable)**: If VaultFinder must remain generic, make the catch more specific:
```kotlin
catch (e: AsgardIllegalStateException) {
  // Be very specific about what we're catching
  if (e.message == "no_vault_found_for_file") {
    throw VaultNotFoundException(createNoteRequest.vaultPath)
  }
  // Don't catch other AsgardIllegalStateExceptions
  throw e
}
```

**Option C (Current Plan)**: Document this as technical debt
- Add a comment explaining why string matching is necessary
- Consider creating a follow-up task to refactor VaultFinder

**My Recommendation**: Go with Option A if feasible. VaultFinder throwing `VaultNotFoundException` makes semantic sense - the vault finder failed to find a vault, so it should throw that exception. This would be a cleaner design.

### 2. Missing Import Documentation

The plan doesn't mention adding the import for `Note` in `KernelInternalAPI.kt`. This is trivial but should be included for completeness:

```kotlin
import com.thorg.core.data.core.Note
```

### 3. Integration Test Detail

The plan says "Complete the existing test structure with actual implementations" but doesn't provide specific guidance on how to implement those tests. Consider adding:

**Suggested test helper pattern**:
```kotlin
describe("GIVEN the note does not exist") {
  describe("WHEN we create a new note with existing VAULT") {
    it("THEN note is created") {
      // GIVEN
      val vault = kernel.vaults.first()
      val noteName = "test-note-${UUID.randomUUID()}.md"

      // WHEN
      val createdNote = kernel.internalAPI.createNote(
        CreateNoteRequest(noteName, vault.directory.path)
      )
      kernel.awaitZeroOutstandingEventsNoMinDelay()

      // THEN
      createdNote.name shouldBe noteName
      vault.directory.path.resolve(noteName).toFile().exists() shouldBe true
    }
  }
}
```

This gives implementers a clearer starting point.

---

## Additional Observations

### Positive: Adherence to Project Principles

- **DRY**: Delegates to existing `NoteMutator` instead of duplicating logic
- **SRP**: `KernelInternalAPI` does light parameter massaging, delegates business logic
- **KISS**: Straightforward implementation without over-engineering
- **NO-HACKS**: Uses proper coroutines, no blocking calls, no string hacks (except the exception catch)
- **Explicit**: Clear parameter names, explicit delegation

### Positive: Kotlin MP Best Practices

- Uses `suspend fun` (KMP-friendly)
- Keeps everything in `commonMain` (maximizes shared code)
- No platform-specific constructs

### Positive: Documentation

The KDoc on the interface is clear and documents the exceptions properly.

---

## Final Recommendations

1. **Consider changing VaultFinder to throw VaultNotFoundException directly** (Option A above) - this would eliminate the string matching fragility
2. **Add the `Note` import to the Step 3 checklist**
3. **Add concrete integration test examples** to help implementers

If Option A (VaultFinder throwing VaultNotFoundException) is not feasible, the current plan is still acceptable with a comment explaining the string matching.

---

## Conclusion

This is a well-thought-out plan that follows project principles and makes sound engineering decisions. The implementation is straightforward and testable. The only real concern is the exception catching strategy, but even that is acceptable if documented.

**Recommendation**: Proceed with implementation, preferably with the VaultFinder exception change.
