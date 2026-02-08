# VaultController Implementation Plan

## Summary

Add vault registration and de-registration functionality to Thorg. This feature allows users to:
- **Register** a vault: adds a directory to `WorkspaceConfigJson`, creating `root.md` with valid id if it does not exist
- **De-register** a vault: removes from `WorkspaceConfigJson` without deleting files on disk

The implementation follows existing patterns: `VaultController` (server API) calls `VaultInternalAPI` (thorgCore), which orchestrates validation and delegates to `VaultManager`.

---

## Approach

**Chosen approach:** Layer the new functionality through `VaultInternalAPI` which orchestrates:
1. Directory existence validation
2. Root.md validation (existence and id field check)
3. Root.md creation if missing
4. Delegation to existing `VaultManager.addVault()`/`removeVault()`

**Alternatives considered:**
1. ~~Put logic directly in VaultManager~~ - Violates SRP; validation is separate concern
2. ~~Create separate VaultRegistrar~~ - Over-engineering; VaultInternalAPI fits existing pattern

**Key design decisions:**
- `VaultInternalAPI` defined in `KernelInternalAPI.kt` (same file as `NoteInternalAPI`)
- Methods take `Directory` directly (no wrapper request classes - KISS)
- Create `VaultRegistrationValidator` for validation logic (testable, SRP)
- Root.md creation is a private function in `VaultInternalAPIImpl` (YAGNI - no separate class)
- Return `VaultRegistrationResult` from register (vault + rootMdCreated flag)
- Return `Vault?` from deregister (removed vault or null)
- Use `NonRetryableException` for malformed root.md (user-caused error)

---

## Files to Create

### thorgCore (commonMain)

| File | Purpose |
|------|---------|
| `kernel/impl/internalApi/VaultInternalAPIImpl.kt` | Implementation orchestrating validation + VaultManager |
| `kernel/data/internalApi/vault/VaultRegistrationResult.kt` | Result with vault info + `rootMdCreated` flag |
| `data/core/vault/registration/VaultRegistrationValidator.kt` | Validates directory for registration (root.md checks) |
| `exception/VaultRootMdMalformedException.kt` | Thrown when root.md exists but has no id field |

### thorgServer (kotlin-jvm)

| File | Purpose |
|------|---------|
| `serverInterface/data/request/vault/RegisterVaultApiRequest.kt` | API request DTO |
| `serverInterface/data/request/vault/DeregisterVaultApiRequest.kt` | API request DTO |
| `serverInterface/data/response/vault/RegisterVaultApiReply.kt` | API response DTO |
| `serverInterface/data/response/vault/DeregisterVaultApiReply.kt` | API response DTO |
| `controller/thorg/api/VaultOperations.kt` | Interface with HTTP annotations |
| `controller/thorg/impl/ControllerVault.kt` | Controller implementation |

### Tests (jvmTest)

| File | Purpose |
|------|---------|
| `kernel/vault/VaultRegistration_IntegTest.kt` | Integration tests via ThorgKernelDescribeSpec |
| `data/core/vault/registration/VaultRegistrationValidatorTest.kt` | Unit tests for validator |

---

## Files to Modify

| File | Changes |
|------|---------|
| `kernel/KernelInternalAPI.kt` | Add `VaultInternalAPI` interface + add `val vault: VaultInternalAPI` property to `KernelInternalAPI` |
| `kernel/impl/KernelInternalAPIImpl.kt` | Accept `VaultInternalAPI` in constructor |
| `kernel/lifecycle/init/ThorgKernelBuilder.kt` | Wire up `VaultInternalAPIImpl` with dependencies |
| `serverInterface/ThorgServerConstants.kt` | Add `Vault` URL path class |

---

## Implementation Steps

### Phase 1: Core Domain (thorgCore)

**Step 1.1: Create exception class**
```
thorgCore/src/commonMain/kotlin/com/thorg/core/exception/VaultRootMdMalformedException.kt
```
- Extend `NonRetryableException`
- Set `shouldOmitStackTraceFromLogging = true` (user-caused, expected scenario)

**Step 1.2: Create result data class**
```
thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/data/internalApi/vault/VaultRegistrationResult.kt
```
- `data class VaultRegistrationResult(val vault: Vault, val rootMdCreated: Boolean)`

**Step 1.3: Create VaultRegistrationValidator**
```
thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/registration/VaultRegistrationValidator.kt
```
- Method: `validate(directory: Directory): ValidationResult`
- Returns sealed class: `NoRootMd`, `ValidRootMd`, `MalformedRootMd(missingField)`
- Reuses `FrontMatterProcessor` for parsing

**Step 1.4: Add VaultInternalAPI interface to KernelInternalAPI.kt**
```
thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt
```
- Add `VaultInternalAPI` interface:
  - `suspend fun register(directory: Directory): VaultRegistrationResult`
  - `suspend fun deregister(directory: Directory): Vault?`
- Add `val vault: VaultInternalAPI` property to `KernelInternalAPI`

**Step 1.5: Create VaultInternalAPIImpl**
```
thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt
```
- Inject: `VaultManager`, `VaultRegistrationValidator`, `NoteIdGenerator`, `TimeProvider`, `OutFactory`
- `register()`:
  1. Validate directory exists (throw if not)
  2. Validate root.md via validator
  3. If `NoRootMd`: create root.md (private function)
  4. If `MalformedRootMd`: throw `VaultRootMdMalformedException`
  5. Call `VaultManager.addVault()`
  6. Return result with `rootMdCreated` flag
- `deregister()`: call `VaultManager.removeVault()`
- Private function `createRootMd()`: creates minimal frontmatter with id/created/updated

**Step 1.6: Wire into KernelInternalAPI**
- Modify `KernelInternalAPIImpl.kt`: accept `VaultInternalAPI` in constructor
- Modify `ThorgKernelBuilder.kt`: instantiate and inject `VaultInternalAPIImpl`

### Phase 2: Server Layer (thorgServer)

**Step 2.1: Add URL constants**
- Modify `ThorgServerConstants.kt`
- Add `Vault` class with `PATH = "/vault"` and `Suffix` constants for `register`, `deregister`

**Step 2.2: Create API DTOs**
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vault/
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vault/
```
- `@Serializable` and `@Serdeable` annotations
- Request: `path: String` field
- Response: `vaultPath: String`, `rootMdCreated: Boolean` (for register)
- `toInternal()` conversion methods on requests

**Step 2.3: Create VaultOperations interface**
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/VaultOperations.kt
```
- `@Post` annotations with URI suffixes

**Step 2.4: Create ControllerVault**
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerVault.kt
```
- `@Controller(ThorgServerConstants.UrlPath.Vault.PATH)`
- Inject `ThorgKernel`, `OutFactory`
- Delegate to `kernel.api.vault.register()` / `kernel.api.vault.deregister()`

### Phase 3: Testing

**Step 3.1: Unit tests for validator**
- Test validation scenarios (no root.md, valid, malformed)
- Use mock file system or temp directories

**Step 3.2: Integration tests**
- Extend `ThorgKernelDescribeSpec`
- Test registration with new directory (creates root.md)
- Test registration with existing valid root.md (no creation)
- Test registration with malformed root.md (throws exception)
- Test registration with non-existent directory (throws exception)
- Test deregistration (removes from config, files remain)
- Test duplicate registration (throws VaultAlreadyExistsException)

---

## Dependencies and Sequencing

```
Phase 1 (must be sequential):
  1.1 Exception
  1.2 Result data class
  1.3 Validator (depends on exception)
  1.4 VaultInternalAPI interface (in KernelInternalAPI.kt)
  1.5 VaultInternalAPIImpl (depends on 1.2, 1.3, 1.4)
  1.6 Wiring (depends on 1.5)

Phase 2 (after Phase 1):
  2.1 URL constants (independent)
  2.2 DTOs (independent)
  2.3 Operations (depends on 2.1, 2.2)
  2.4 Controller (depends on 2.3)

Phase 3 (after Phase 1):
  3.1 Unit tests (can start after 1.3)
  3.2 Integration tests (after 1.6)
```

---

## Testing Strategy

### Unit Tests

**VaultRegistrationValidatorTest:**
- GIVEN directory without root.md THEN returns `NoRootMd`
- GIVEN directory with root.md containing valid id THEN returns `ValidRootMd`
- GIVEN directory with root.md missing id field THEN returns `MalformedRootMd`
- GIVEN directory with root.md having blank id THEN returns `MalformedRootMd`

### Integration Tests (BDD Style)

```kotlin
describe("GIVEN a new directory not registered as vault") {
  describe("WHEN directory does NOT exist") {
    it("THEN throws DirectoryNotFoundException") { ... }
  }

  describe("WHEN directory has NO root.md") {
    it("THEN vault is registered AND root.md is created") { ... }
    it("AND result.rootMdCreated is true") { ... }
  }

  describe("WHEN directory has VALID root.md") {
    it("THEN vault is registered AND root.md is NOT modified") { ... }
    it("AND result.rootMdCreated is false") { ... }
  }

  describe("WHEN directory has root.md WITHOUT id field") {
    it("THEN throws VaultRootMdMalformedException AND vault is NOT registered") { ... }
  }
}

describe("GIVEN a directory already registered as vault") {
  describe("WHEN attempting to register again") {
    it("THEN throws VaultAlreadyExistsException") { ... }
  }
}

describe("GIVEN a registered vault") {
  describe("WHEN deregistering") {
    it("THEN vault is removed from config") { ... }
    it("AND files on disk remain unchanged") { ... }
    it("AND returns the removed vault") { ... }
  }
}

describe("GIVEN a directory NOT registered as vault") {
  describe("WHEN deregistering") {
    it("THEN returns null") { ... }
  }
}
```

---

## Documentation Updates

1. Update thorg notes referenced in code (if creating new anchor points)
2. Add KDoc to all new public interfaces
3. No CLAUDE.md updates needed (follows existing patterns)

---

## Open Questions

1. **Should registration fail if directory does not exist?**
   - **Decision: Yes**, throw clear exception. User should create directory first.

2. **Should created/updated timestamps in root.md use current time or derive from directory?**
   - Recommendation: Use current time via `TimeProvider` (consistent with note creation)

3. **Should we re-index the vault immediately after registration?**
   - Recommendation: No, let existing file watcher handle it. Keep registration focused.

---

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| FrontMatter parsing may differ from NoteShallowParserL1 | Reuse same parsing logic via `FrontMatterProcessor` |
| Race condition: file created between validation and addVault | Not critical; VaultManager.addVault throws if exists |
| Breaking existing workspace configurations | No risk; additive changes only |
| Performance: validation reads file twice | Acceptable for one-time operation; optimize later if needed |

---

## Pareto Consideration

This plan delivers ~80% value by:
- Supporting the core register/deregister workflow
- Creating root.md automatically (common case)
- Failing clearly on malformed data (uncommon case)

**Deferred for later:**
- Bulk registration of multiple directories
- Migration utilities from other PKM tools
- UI integration (separate VSCode extension work)

---

## File Count Summary

| Category | Count |
|----------|-------|
| thorgCore new files | 4 |
| thorgCore modified files | 3 |
| thorgServer new files | 6 |
| thorgServer modified files | 1 |
| Test files | 2 |
| **Total new files** | **12** |
| **Total modified files** | **4** |
