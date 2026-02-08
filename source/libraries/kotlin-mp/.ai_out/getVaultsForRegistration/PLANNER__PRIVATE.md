# Private Planning Notes: `getVaultsForRegistration()`

## Research Findings

### Existing Patterns Observed

1. **VaultInitializer** uses `listDirectories()` for child enumeration:
   ```kotlin
   // From VaultInitializer.kt line 92-94
   val directories = workspaceDir
       .listDirectories()
       .filter { it.isHidden.not() }
   ```

2. **VaultRegistrationValidator** already has all validation logic:
   - Returns `RootMdValidationResult.ValidRootMd` for eligible directories
   - Returns `NoRootMd` or `MalformedRootMd` for ineligible ones

3. **getVaultsForDeregistration()** pattern in VaultInternalAPIImpl:
   - Uses `recentVaultsProvider.getRecentlyUsedVaultsImperfectly().reversed()`
   - Clean delegation pattern

4. **Server layer pattern** from ControllerVault:
   ```kotlin
   override suspend fun getListForDeregistration(): List<VaultApiReply> =
     withRequestContext(out) {
       thorgKernel.api.vault.getVaultsForDeregistration().toVaultApiRepply()
     }
   ```

### Key Dependencies Identified

1. **VaultInternalAPIImpl** currently has these dependencies:
   - `vaultManager: VaultManager`
   - `validator: VaultRegistrationValidator`
   - `noteIdGenerator: NoteIdGenerator`
   - `nowProvider: NowProvider`
   - `yamlMapper: YamlMapper`
   - `recentVaultsProvider: RecentVaultsProvider`
   - `outFactory: OutFactory`

2. **Missing dependency**: `directoryWorkspace: DirectoryWorkspace`
   - Available in `ThorgKernelBuilder` (line 119)
   - Easy to pass through during construction

### File Locations (Absolute Paths)

```
Interface:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt

Implementation:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt

Builder (wiring):
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt

Validator:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/registration/VaultRegistrationValidator.kt

Server Constants:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt

Server Interface:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/VaultOperations.kt

Controller:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerVault.kt

Existing Response DTO (for reference):
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vault/VaultApiReply.kt

Integration Test:
/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultRegistration_IntegTest.kt
```

### Import Required for `listDirectories`

```kotlin
import com.asgard.core.file.impl.listDirectories
```

This is an extension function (not a method on Directory class directly).

### Potential Gotchas

1. **Path comparison**: Use `absoluteNormalizedPathStr` for comparison (see VaultManagerImpl line 90)
2. **Hidden directories**: Filter them out (matches VaultInitializer behavior)
3. **Validation exceptions**: `validator.validate()` can throw - should be caught per-directory

### Alternative Considered: Expose via Workspace

Could expose `getVaultsForRegistration()` through `Workspace` interface instead, since workspace already has `directoryWorkspace` and `getVaults()`. However:
- The existing pattern puts vault operations in `VaultInternalAPI`
- `Workspace` is more for read operations on the current state
- `VaultInternalAPI` is specifically for registration/deregistration operations

Decision: Follow existing pattern - put in `VaultInternalAPI`.

### Test Data Setup Pattern

From VaultRegistration_IntegTest:
```kotlin
// Create a directory with valid root.md
val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-with-valid-root-md")
newVaultDir.mkdirs()
val rootMdFile = newVaultDir.resolve("root.md")
rootMdFile.writeText("""
  ---
  id: existing-valid-id-12345
  title: existing root
  ---
""".trimIndent())
```

This pattern can be reused for testing `getVaultsForRegistration()`.
