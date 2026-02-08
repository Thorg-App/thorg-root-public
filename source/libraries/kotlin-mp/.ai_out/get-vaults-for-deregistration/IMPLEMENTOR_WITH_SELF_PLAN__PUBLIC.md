# Completed: Get Vaults For Deregistration Endpoint

## What was done

Added a new HTTP GET endpoint `/vault/get-list-for-deregistration` that returns registered vaults ordered by likelihood for deregistration:
- Least recently used vaults appear first (most likely candidates for deregistration)
- Most recently used vaults appear last (least likely candidates for deregistration)
- Vaults not in recent visit history appear first (alphabetically sorted)

The implementation reverses the order from `RecentVaultsProvider.getRecentlyUsedVaultsImperfectly()`, which provides a simple and efficient solution using existing infrastructure.

## Files modified

| File | Description |
|------|-------------|
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt` | Added `GET_LIST_FOR_DEREGISTRATION = "/get-list-for-deregistration"` constant |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/KernelInternalAPI.kt` | Added `getVaultsForDeregistration(): List<Vault>` method to `VaultInternalAPI` interface |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` | Added `recentVaultsProvider` dependency and implemented `getVaultsForDeregistration()` |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` | Updated to pass `recentVaultsProvider` to `VaultInternalAPIImpl` constructor |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/VaultOperations.kt` | Added GET endpoint interface method `getListForDeregistration()` |
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerVault.kt` | Implemented `getListForDeregistration()` endpoint |

## Files created

| File | Description |
|------|-------------|
| `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/GetVaultsForDeregistration_IntegTest.kt` | Integration test verifying ordering behavior |

## Tests

- **`GetVaultsForDeregistration_IntegTest`**: Integration test that verifies:
  - With 2 vaults, when vault-1 was last visited, vault-2 appears first in deregistration list
  - With 2 vaults, when vault-2 was last visited, vault-1 appears first in deregistration list

Test results: **PASSED** (verified via `./gradlew singleJvmTestAuto`)

## Notes

- Follows existing patterns from `register`/`deregister` operations
- Uses existing `toVaultApiRepply()` extension function for response conversion
- The endpoint uses HTTP GET since it's a read-only operation with no request body
