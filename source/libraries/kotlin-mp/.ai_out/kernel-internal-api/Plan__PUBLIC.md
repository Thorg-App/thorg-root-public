# Implementation Plan: KernelInternalAPI.createNote

## Executive Summary

This plan details the implementation of `KernelInternalAPI.createNote`, a high-level API method that accepts a `CreateNoteRequest` and delegates to `NoteMutator.createNewNote()`. The implementation involves resolving a vault path to a `Vault` object and handling the suspend/non-suspend mismatch between the interface and underlying implementation.

---

## Design Decisions

### 1. suspend vs non-suspend

**Recommendation: Make the interface method `suspend fun`**

**Rationale:**
- The underlying `NoteMutator.createNewNote()` is a `suspend fun`
- Using `runBlocking` would:
  - Block threads unnecessarily in a coroutine-based application
  - Create potential for deadlocks
  - Go against Kotlin MP best practices
- The project already uses coroutines extensively (all kernel methods are suspend)
- The server layer calling this API is already in a coroutine context

**Impact:**
- Change `KernelInternalAPI.createNote` signature from `fun` to `suspend fun`
- This is a breaking change but the interface is internal and new

### 2. Return Type

**Recommendation: Return `Note` instead of `Unit`**

**Rationale:**
- `NoteMutator.createNewNote()` returns `Note`
- Returning `Note` provides useful information to the caller without extra queries
- Callers can ignore the return value if not needed
- Follows the principle of providing useful output when available

**Impact:**
- Change return type from `Unit` to `Note`

### 3. Missing Parameters in CreateNoteRequest

**Recommendation: Add optional parameters with sensible defaults**

The current `CreateNoteRequest` lacks:
- `rawNoteContent: String` - defaults to empty string `""`
- `optionalFrontMatter: FrontMatter` - defaults to `FrontMatter.empty()`

**Options:**
- **Option A (Recommended):** Add parameters to `CreateNoteRequest` with defaults
- **Option B:** Use empty defaults directly in implementation

**Rationale for Option A:**
- Future flexibility (clients may want to specify content)
- Explicit API contract
- Follows existing pattern where `NoteMutator.createNewNote` has defaults

**Implementation:**
```kotlin
data class CreateNoteRequest(
  val noteName: String,
  val vaultPath: FilePath,
  val rawNoteContent: String = "",
  val optionalFrontMatter: FrontMatter = FrontMatter.empty(),
)
```

### 4. Error Handling Strategy

**Recommendation: Create specific exception types, let VaultFinder exception bubble up**

**Exception Mapping:**

| Scenario | Current Behavior | Recommendation |
|----------|------------------|----------------|
| Vault not found | `AsgardIllegalStateException("no_vault_found_for_file")` | Create `VaultNotFoundException` extending `AsgardUserCausedException` |
| Note already exists | `NoteCreationFailedException` from `NewNoteFactoryImpl` | Let existing exception bubble up |
| File write failure | `NoteCreationFailedException` | Let existing exception bubble up |

**Rationale for VaultNotFoundException:**
- User-caused error (invalid vault path)
- Should be distinguishable from programming errors
- Allows specific handling at server layer

---

## Implementation Steps

### Step 1: Update CreateNoteRequest

**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/data/internalApi/CreateNoteRequest.kt`

```kotlin
data class CreateNoteRequest(
  val noteName: String,
  val vaultPath: FilePath,
  val rawNoteContent: String = "",
  val optionalFrontMatter: FrontMatter = FrontMatter.empty(),
)
```

Add import:
```kotlin
import com.thorg.core.data.core.FrontMatter
```

### Step 2: Create VaultNotFoundException

**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/exception/VaultNotFoundException.kt` (new file)

```kotlin
package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.file.FilePath

/**
 * Thrown when a vault cannot be found for the given path.
 *
 * This is a user-caused exception as the user provided an invalid vault path.
 */
class VaultNotFoundException(
  vaultPath: FilePath,
) : AsgardUserCausedException(
  "no_vault_found_for_path",
  Val(vaultPath.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
)
```

### Step 3: Update KernelInternalAPI Interface

**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt`

Add imports:
```kotlin
import com.thorg.core.data.core.Note
```

```kotlin
interface KernelInternalAPI {
  /**
   * Creates a new note in the specified vault.
   *
   * @param createNoteRequest Request containing note name and vault path
   * @return The newly created Note
   * @throws VaultNotFoundException if the vault path does not correspond to a registered vault
   * @throws NoteCreationFailedException if the note cannot be created (e.g., file already exists)
   */
  suspend fun createNote(createNoteRequest: CreateNoteRequest): Note
}
```

### Step 4: Implement KernelInternalAPIImpl.createNote

**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/KernelInternalAPIImpl.kt`

```kotlin
override suspend fun createNote(createNoteRequest: CreateNoteRequest): Note {
  val vault = try {
    vaultFinder.find(createNoteRequest.vaultPath)
  } catch (e: AsgardIllegalStateException) {
    // VaultFinder throws AsgardIllegalStateException with this exact message when vault not found.
    // We translate this to a user-facing VaultNotFoundException at the API boundary.
    if (e.message == "no_vault_found_for_file") {
      throw VaultNotFoundException(createNoteRequest.vaultPath)
    }
    throw e
  }

  return noteMutator.createNewNote(
    noteName = createNoteRequest.noteName,
    rawNoteContent = createNoteRequest.rawNoteContent,
    optionalFrontMatter = createNoteRequest.optionalFrontMatter,
    vault = vault,
  )
}
```

---

## Testing Approach

### Unit Tests

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/KernelInternalAPIImplTest.kt`

Test cases:
1. GIVEN vault exists → THEN delegates to noteMutator with resolved vault
2. GIVEN vault exists → THEN passes through custom content and frontmatter
3. GIVEN vault does NOT exist → THEN throws VaultNotFoundException

### Integration Tests

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/createNewNote/CreateNewNote_ActualCreation_IntegTest.kt`

Complete the existing test structure with actual implementations.

---

## Summary of Changes

| File | Change |
|------|--------|
| `CreateNoteRequest.kt` | Add optional `rawNoteContent` and `optionalFrontMatter` parameters |
| `VaultNotFoundException.kt` | New file - user-friendly exception |
| `KernelInternalAPI.kt` | Change to `suspend fun`, return `Note` |
| `KernelInternalAPIImpl.kt` | Implement vault resolution and delegation |
| `KernelInternalAPIImplTest.kt` | New file - unit tests |
| `CreateNewNote_ActualCreation_IntegTest.kt` | Complete integration test implementation |

---

## Potential Challenges

1. **VaultFinder exception message matching:** Uses exact string match (`"no_vault_found_for_file"`).
   This is intentional: VaultFinder is a low-level utility that should not know about user-facing
   exception semantics. Exception translation at the API boundary (KernelInternalAPIImpl) is the
   correct architectural choice. The exact message match reduces fragility compared to substring matching.

2. **Event handling:** Tests need to call `kernel.awaitZeroOutstandingEventsNoMinDelay()` after note creation

---

## Review Iteration Notes

**Feedback from PLAN_REVIEWER addressed:**
- ✅ Changed from `contains("no_vault_found")` to exact match `== "no_vault_found_for_file"`
- ✅ Added `Note` import to interface updates
- ❌ **REJECTED** changing VaultFinder to throw VaultNotFoundException - rationale:
  - VaultFinder is a low-level utility; should not know about user-facing exception semantics
  - Whether "vault not found" is a user error depends on the caller's context
  - Exception translation at API boundary is architecturally correct
