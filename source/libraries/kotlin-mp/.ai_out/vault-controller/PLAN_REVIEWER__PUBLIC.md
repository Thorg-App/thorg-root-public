# Plan Review - Iteration 2

## Executive Summary

All three feedback items from the previous review have been properly addressed. The plan now correctly simplifies the internal API by passing `Directory` directly, defines `VaultInternalAPI` in the existing `KernelInternalAPI.kt` file, and keeps root.md creation as a private function rather than a separate class. The plan is ready for implementation.

---

## Feedback Verification

### 1. Simplify request data classes - ADDRESSED

**Previous concern:** Pass Directory directly, only keep VaultRegistrationResult

**Verification:**
- Plan states: "Methods take `Directory` directly (no wrapper request classes - KISS)"
- Interface signature: `suspend fun register(directory: Directory): VaultRegistrationResult`
- Server DTOs remain (correctly) as HTTP serialization requires them

### 2. Clarify VaultInternalAPI location - ADDRESSED

**Previous concern:** Define in KernelInternalAPI.kt

**Verification:**
- Plan explicitly states: "VaultInternalAPI defined in `KernelInternalAPI.kt` (same file as `NoteInternalAPI`)"
- Step 1.4 clearly describes adding interface to existing file

### 3. Inline RootMdCreator - ADDRESSED

**Previous concern:** Keep as private function, not separate class

**Verification:**
- Plan states: "Root.md creation is a private function in `VaultInternalAPIImpl` (YAGNI - no separate class)"
- Step 1.5 describes: "Private function `createRootMd()`"

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

None remaining.

---

## Minor Suggestions (Non-blocking)

None. The plan addresses all concerns appropriately.

---

## Strengths

1. **Clear design rationale** - Each decision documented with "why"
2. **Follows existing patterns** - VaultInternalAPI mirrors NoteInternalAPI structure
3. **Proper separation of concerns** - Validator for validation, API impl for orchestration
4. **Reuses existing code** - FrontMatterProcessor for parsing consistency
5. **Good test coverage plan** - BDD structure with GIVEN/WHEN/THEN
6. **Pareto documented** - Deferred scope clearly identified

---

## Verdict

- [x] **APPROVED**
- [ ] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

---

## Final Status: APPROVE

The plan is ready for implementation. All previous feedback has been incorporated correctly.

### Key Files Summary

**thorgCore (commonMain):**
- `kernel/KernelInternalAPI.kt` - MODIFY (add VaultInternalAPI interface)
- `kernel/impl/KernelInternalAPIImpl.kt` - MODIFY (add vault property)
- `kernel/impl/internalApi/VaultInternalAPIImpl.kt` - CREATE
- `kernel/data/internalApi/vault/VaultRegistrationResult.kt` - CREATE
- `data/core/vault/registration/VaultRegistrationValidator.kt` - CREATE
- `exception/VaultRootMdMalformedException.kt` - CREATE

**thorgServer:**
- `serverInterface/ThorgServerConstants.kt` - MODIFY
- Server DTOs and Controller - CREATE (6 files)

**Tests:**
- `kernel/vault/VaultRegistration_IntegTest.kt` - CREATE
- `data/core/vault/registration/VaultRegistrationValidatorTest.kt` - CREATE
