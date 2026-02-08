# Plan Reviewer - Private Notes

## Context Gathered

### Existing Patterns Reviewed
1. **KernelInternalAPI** (`thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt`):
   - Interface structure: `KernelInternalAPI` -> `NoteInternalAPI` -> `NoteCreationAPI`
   - Each has dedicated interface file in same location
   - Uses `@AnchorPoint` annotations
   - Well-documented with thorg note links

2. **KernelInternalAPIImpl** (`thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/KernelInternalAPIImpl.kt`):
   - Simple data class pattern
   - Takes internal API as constructor param

3. **ThorgKernelBuilder** (`thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`):
   - VaultManager already instantiated (line 173-179)
   - KernelInternalAPI created near line 437-447
   - Uses constructor injection throughout

4. **VaultManager** (`thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultManager.kt`):
   - Already has `addVault(directory: Directory): Vault`
   - Already has `removeVault(directory: Directory): Vault?`

5. **ThorgServerConstants** (`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`):
   - Uses nested class structure with `companion object { const val PATH = ... }`
   - Has `Suffix` inner classes for endpoint variations

6. **Controller Pattern** (ControllerNewNote, NewNoteOperations):
   - Operations interface with `@Post` annotations
   - Controller with `@Controller(PATH)` annotation
   - Uses `withRequestContext(out)` pattern
   - DTOs need `@Serializable` and `@Serdeable` annotations

7. **Exception Pattern** (VaultAlreadyExistsException):
   - Extends `NonRetryableException`
   - Uses `MessageWithValues` constructor

8. **FrontMatterProcessor** - Existing tool for parsing frontmatter

---

## Iteration 2 Review - Feedback Verification

### Feedback Item 1: Simplify request data classes
**Previous Concern:** Pass Directory directly, only keep VaultRegistrationResult
**Verification:**
- Plan line 27: "Methods take `Directory` directly (no wrapper request classes - KISS)"
- Plan line 108-109: Interface shows `suspend fun register(directory: Directory)`
- Server layer still has DTOs but that is CORRECT - HTTP layer needs serializable DTOs
**Status: ADDRESSED**

### Feedback Item 2: Clarify VaultInternalAPI location
**Previous Concern:** Define in KernelInternalAPI.kt
**Verification:**
- Plan line 26: "VaultInternalAPI defined in `KernelInternalAPI.kt`"
- Plan line 71 and Step 1.4: Explicitly add to `KernelInternalAPI.kt`
**Status: ADDRESSED**

### Feedback Item 3: Inline RootMdCreator
**Previous Concern:** Keep as private function, not separate class
**Verification:**
- Plan line 28: "Root.md creation is a private function in `VaultInternalAPIImpl` (YAGNI - no separate class)"
- Plan line 125: "Private function `createRootMd()`"
**Status: ADDRESSED**

---

## Final Assessment

### Strengths
- All previous feedback items properly addressed
- Clear design decisions documented with rationale
- Proper separation: Validator for validation, VaultInternalAPIImpl for orchestration
- Reuses FrontMatterProcessor for consistency
- BDD test structure follows project patterns
- Pareto consideration explicitly documented

### Remaining Minor Notes (Non-blocking)
- File count (12 new) is acceptable given server layer requirements
- Sealed class for validation result is clean pattern

### Decision
All blocking feedback has been addressed. Plan is ready for implementation.
