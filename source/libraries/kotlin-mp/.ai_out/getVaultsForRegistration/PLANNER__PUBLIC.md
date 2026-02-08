# Implementation Plan: `getVaultsForRegistration()`

## 1. Problem Understanding

### Goal
Add a new API method `VaultInternalAPI.getVaultsForRegistration()` that returns directories eligible for vault registration - folders that:
1. Have a valid `root.md` with an `id` field (vault-eligible)
2. Are NOT already registered in VaultManager

Then expose this via `ControllerVault` for the server API.

### Constraints
- Must use existing `VaultRegistrationValidator` for validation (already does root.md parsing)
- Must filter out already-registered vaults (via `VaultManager.getVaults()`)
- Return `List<Directory>` (not `Vault` since they're not registered yet)
- Follow existing patterns in the codebase

### Assumptions
- Only scan immediate child directories of workspace (not recursive) - mirrors `VaultInitializer` pattern
- Hidden directories should be excluded (matches existing behavior)

---

## 2. High-Level Architecture

### Data Flow
```
ControllerVault.getListForRegistration()
  -> ThorgKernel.api.vault.getVaultsForRegistration()
     -> VaultInternalAPIImpl.getVaultsForRegistration()
        -> DirectoryWorkspace.listDirectories()
        -> VaultManager.getVaults() // for exclusion
        -> VaultRegistrationValidator.validate() // for eligibility
        -> Filter: ValidRootMd AND not registered
        -> Return List<Directory>
```

### Components Affected
1. `VaultInternalAPI` (interface) - add new method signature
2. `VaultInternalAPIImpl` (implementation) - add implementation
3. `VaultOperations` (server interface) - add new endpoint
4. `ControllerVault` (server controller) - implement endpoint
5. `ThorgServerConstants` - add URL constant

---

## 3. Implementation Phases

### Phase 1: Add `directoryWorkspace` Dependency to `VaultInternalAPIImpl`

**Goal**: Enable access to workspace directory for listing child directories.

**Components Affected**:
- `VaultInternalAPIImpl`
- `ThorgKernelBuilder`

**Key Steps**:
1. Add `directoryWorkspace: DirectoryWorkspace` constructor parameter to `VaultInternalAPIImpl`
2. Update `ThorgKernelBuilder` to pass `directoryWorkspace` when constructing `VaultInternalAPIImpl`

**Dependencies**: None

**Verification**: Code compiles without errors

---

### Phase 2: Add Interface Method to `VaultInternalAPI`

**Goal**: Define the contract for the new API.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt`

**Key Steps**:
1. Add method signature with KDoc:
```kotlin
/**
 * Returns directories eligible for vault registration.
 *
 * Scans workspace child directories for folders that:
 * - Have a valid root.md with an id field
 * - Are NOT already registered as vaults
 *
 * @return List of directories that can be registered as vaults
 */
suspend fun getVaultsForRegistration(): List<Directory>
```

**Dependencies**: None

**Verification**: Code compiles (with implementation returning `TODO()`)

---

### Phase 3: Implement `getVaultsForRegistration()` in `VaultInternalAPIImpl`

**Goal**: Implement the business logic.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`

**Key Steps**:
1. Add import: `import com.asgard.core.file.impl.listDirectories`
2. Implement method:
   - Get all child directories via `directoryWorkspace.listDirectories()`
   - Filter out hidden directories
   - Get registered vault paths via `vaultManager.getVaults()`
   - For each non-registered directory, validate via `validator.validate(directory)`
   - Return directories where `RootMdValidationResult.ValidRootMd`
3. Add appropriate structured logging

**Algorithm (Pseudocode)**:
```
1. childDirs = directoryWorkspace.listDirectories().filter { !isHidden }
2. registeredPaths = vaultManager.getVaults().map { it.directory.path }
3. unregisteredDirs = childDirs.filter { it.path !in registeredPaths }
4. eligibleDirs = unregisteredDirs.filter {
     validator.validate(it) is ValidRootMd
   }
5. return eligibleDirs
```

**Dependencies**: Phase 1, Phase 2

**Verification**: Unit tests pass

---

### Phase 4: Add Server Constants

**Goal**: Define URL path constant for the new endpoint.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

**Key Steps**:
1. Add constant to `ThorgServerConstants.UrlPath.Vault.Suffix`:
```kotlin
/** Path suffix for getting list of vaults available for registration. */
const val GET_LIST_FOR_REGISTRATION = "/get-list-for-registration"
```

**Dependencies**: None

**Verification**: Code compiles

---

### Phase 5: Add Server Interface Method

**Goal**: Define the REST endpoint contract.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/VaultOperations.kt`

**Key Steps**:
1. Add method signature following existing `getListForDeregistration()` pattern:
```kotlin
/**
 * Returns directories eligible for vault registration.
 *
 * Scans workspace for folders with valid root.md that are not yet registered.
 */
@Get(
  uri = ThorgServerConstants.UrlPath.Vault.Suffix.GET_LIST_FOR_REGISTRATION,
  produces = [MediaType.APPLICATION_JSON],
)
suspend fun getListForRegistration(): List<DirectoryApiReply>
```

**Note**: Need to create `DirectoryApiReply` data class (see Phase 5b).

**Dependencies**: Phase 4

**Verification**: Code compiles

---

### Phase 5b: Create `DirectoryApiReply` Data Class

**Goal**: Create response type for returning directory information.

**Components Affected**:
- New file: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vault/DirectoryApiReply.kt`

**Key Steps**:
1. Create data class:
```kotlin
@Serializable
@Serdeable
data class DirectoryApiReply(
  val name: String,
  val path: String,
) : AsgardSerializable { ... }
```
2. Add extension function for conversion from `List<Directory>`

**Dependencies**: None

**Verification**: Code compiles

---

### Phase 6: Implement Controller Method

**Goal**: Wire up the endpoint to the kernel API.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerVault.kt`

**Key Steps**:
1. Implement `getListForRegistration()` following existing pattern:
```kotlin
override suspend fun getListForRegistration(): List<DirectoryApiReply> =
  withRequestContext(out) {
    thorgKernel.api.vault.getVaultsForRegistration().toDirectoryApiReply()
  }
```

**Dependencies**: Phase 3, Phase 5, Phase 5b

**Verification**: Code compiles, integration test passes

---

## 4. Technical Considerations

### Path Comparison
When checking if a directory is already registered, compare normalized absolute paths:
```kotlin
val registeredPaths = vaultManager.getVaults()
  .map { it.directory.path.absoluteNormalizedPathStr }
  .toSet()

val isRegistered = directory.path.absoluteNormalizedPathStr in registeredPaths
```

### Thread Safety
- `vaultManager.getVaults()` is already thread-safe
- `validator.validate()` is stateless and safe
- `directoryWorkspace.listDirectories()` is a filesystem read, safe for concurrent access

### Performance
- This is a UI-triggered operation (not continuous)
- Linear scan of child directories is acceptable
- No caching needed for this use case

### Error Handling
- If `listDirectories()` fails (e.g., permission issue), propagate exception
- Validation errors for individual directories should NOT fail the entire operation - just exclude those directories

---

## 5. Testing Strategy

### Unit Tests for `VaultInternalAPIImpl.getVaultsForRegistration()`

**Test File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImplTest.kt` (new or existing)

**Test Cases**:
1. GIVEN workspace with no child directories WHEN getVaultsForRegistration THEN returns empty list
2. GIVEN workspace with only hidden directories WHEN getVaultsForRegistration THEN returns empty list
3. GIVEN workspace with one eligible directory (valid root.md, not registered) WHEN getVaultsForRegistration THEN returns that directory
4. GIVEN workspace with one already-registered vault WHEN getVaultsForRegistration THEN returns empty list
5. GIVEN workspace with directory having no root.md WHEN getVaultsForRegistration THEN returns empty list
6. GIVEN workspace with directory having malformed root.md WHEN getVaultsForRegistration THEN returns empty list
7. GIVEN workspace with mix of eligible and ineligible directories WHEN getVaultsForRegistration THEN returns only eligible ones

### Integration Tests

**Test File**: Add to `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt`

**Test Cases**:
1. GIVEN kernel with one registered vault AND one unregistered eligible directory WHEN getVaultsForRegistration THEN returns only the unregistered directory
2. GIVEN freshly created vault via register() WHEN getVaultsForRegistration THEN that vault is NOT in the returned list

---

## 6. Open Questions / Decisions Needed

### Q1: Return Type - Directory vs. Custom DTO
**Recommendation**: Use `Directory` in the core API and convert to `DirectoryApiReply` at the server layer. This follows the existing pattern where `Vault` is converted to `VaultApiReply`.

### Q2: Should we scan recursively or only immediate children?
**Recommendation**: Only immediate children (matches `VaultInitializer` behavior). Recursive scanning would be a scope creep and could have performance implications.

### Q3: Should malformed root.md directories be reported separately?
**Recommendation**: No - keep it simple. Just return eligible directories. If the user tries to register a malformed directory, they'll get the appropriate error at that point.

---

## File Summary

| File | Action |
|------|--------|
| `thorgCore/.../VaultInternalAPI.kt` | Add `getVaultsForRegistration()` method |
| `thorgCore/.../VaultInternalAPIImpl.kt` | Implement method, add `directoryWorkspace` dependency |
| `thorgCore/.../ThorgKernelBuilder.kt` | Pass `directoryWorkspace` to `VaultInternalAPIImpl` |
| `thorgServer/.../ThorgServerConstants.kt` | Add `GET_LIST_FOR_REGISTRATION` constant |
| `thorgServer/.../VaultOperations.kt` | Add `getListForRegistration()` method |
| `thorgServer/.../ControllerVault.kt` | Implement `getListForRegistration()` |
| `thorgServerInterface/.../DirectoryApiReply.kt` | New file - response DTO |
| `thorgCore/jvmTest/.../VaultRegistration_IntegTest.kt` | Add integration tests |
