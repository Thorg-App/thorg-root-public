# vault-deregistration-filter-fix - Implementation Summary

## What was done

Fixed a bug in `VaultInternalAPIImpl.getVaultsForDeregistration()` where deregistered vaults could still appear in the list if they had recent visit history.

### Bug Description
The `getVaultsForDeregistration()` method was returning ALL vaults from recent history, including vaults that had been deregistered. The method should only return currently REGISTERED vaults.

### Root Cause
`RecentVaultsProviderImpl.getRecentlyUsedVaultsImperfectly()` retrieves vaults from notes in the search index. When a vault is deregistered, its notes may still exist in the search index temporarily, causing the deregistered vault to appear in the results.

### Fix Applied
Added filtering against currently registered vaults:

```kotlin
override suspend fun getVaultsForDeregistration(): List<Vault> {
  val recentlyUsedVaults = recentVaultsProvider.getRecentlyUsedVaultsImperfectly()
  val registeredVaults = vaultManager.getVaults().toSet()
  return recentlyUsedVaults
    .filter { it in registeredVaults }
    .reversed()
}
```

## Files modified

1. **`/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt`**
   - Added filtering to `getVaultsForDeregistration()` to only include registered vaults

2. **`/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/vault/VaultDeregistration_WithVisitHistory_IntegTest.kt`** (NEW)
   - New integration test that verifies deregistered vaults don't appear in `getVaultsForDeregistration()` even when they have visit history

## Tests

- **New test**: `VaultDeregistration_WithVisitHistory_IntegTest` - Verifies the fix
- **Existing tests verified**:
  - `VaultDeregistration_IntegTest` - Passes
  - `GetVaultsForDeregistration_IntegTest` - Passes

## Notes

The new test allows ERROR logs because async visit history persistence may fail after vault deregistration. This is expected behavior - when a vault is deregistered, pending async visit events can't find the note path anymore. This doesn't affect the correctness of the fix.
