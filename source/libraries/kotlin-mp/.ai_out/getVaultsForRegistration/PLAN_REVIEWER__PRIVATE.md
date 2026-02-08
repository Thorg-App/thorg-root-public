# Plan Review - Private Notes

## Validation Summary

### Files Verified
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/itnernalApi/VaultInternalAPI.kt` - Interface exists, has `register`, `deregister`, `getVaultsForDeregistration`
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` - Implementation exists with 7 constructor params
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` - Has `directoryWorkspace` at line 119
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/registration/VaultRegistrationValidator.kt` - Has `validate()` returning `RootMdValidationResult` sealed class
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/file/impl/DirectoryExtensions.kt` - Has `listDirectories()` extension function
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerVault.kt` - Controller pattern verified
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/VaultOperations.kt` - Interface pattern verified
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vault/VaultApiReply.kt` - Structure matches proposed DirectoryApiReply

### Technical Details Verified

1. **directoryWorkspace access**: Available in ThorgKernelBuilder constructor (line 119), needs to be passed to VaultInternalAPIImpl

2. **listDirectories**: Extension function at `com.asgard.core.file.impl.listDirectories`, returns `List<Directory>`

3. **isHidden**: Available on `Directory` interface (line 11-12 of Directory.kt)

4. **VaultRegistrationValidator.validate()**: Takes `Directory`, returns `RootMdValidationResult` sealed class with:
   - `NoRootMd` (data object)
   - `ValidRootMd` (data object)
   - `MalformedRootMd` (data class with missingField, details)

5. **Path comparison**: `absoluteNormalizedPathStr` is the correct property to use for comparing paths

6. **VaultInitializer pattern** (lines 92-94): Shows exact pattern for listing and filtering:
   ```kotlin
   val directories = workspaceDir
       .listDirectories()
       .filter { it.isHidden.not() }
   ```

### Key Decision Points

1. **DRY violation identified**: `DirectoryApiReply` vs `VaultApiReply` - both have identical `name: String, path: String` fields. Recommended reusing VaultApiReply.

2. **Directory naming**: The `itnernalApi` typo exists in the actual codebase - not a plan error, just an observation.

3. **ThorgKernelBuilder wiring**: VaultInternalAPIImpl is created at lines 441-449, directoryWorkspace is available in scope from constructor.

### Complexity Assessment

- Plan adds 1 new method to interface (low complexity)
- Plan adds 1 dependency to implementation (acceptable)
- Plan adds 1 new endpoint (follows existing pattern)
- Proposed new data class should be avoided (reuse existing)

Overall complexity: Low-Medium, appropriate for the feature
