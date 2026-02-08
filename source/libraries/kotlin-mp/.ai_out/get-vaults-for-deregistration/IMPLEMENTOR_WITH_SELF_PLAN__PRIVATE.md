# Implementation State: get-vaults-for-deregistration

## Status: COMPLETE

## Plan

**Goal**: Add endpoint `/vault/get-list-for-deregistration` that returns vaults ordered by likelihood for deregistration (least visited first).

**Steps**:
1. [x] Add `GET_LIST_FOR_DEREGISTRATION = "/get-list-for-deregistration"` constant to `ThorgServerConstants.kt`
2. [x] Add `getVaultsForDeregistration(): List<Vault>` method to `VaultInternalAPI` interface
3. [x] Implement method in `VaultInternalAPIImpl` - reverses `recentVaultsProvider.getRecentlyUsedVaultsImperfectly()`
4. [x] Add `recentVaultsProvider` dependency to `VaultInternalAPIImpl` constructor
5. [x] Update `ThorgKernelBuilder.kt` to pass `recentVaultsProvider` when constructing `VaultInternalAPIImpl`
6. [x] Add GET endpoint to `VaultOperations.kt` interface
7. [x] Implement endpoint in `ControllerVault.kt`
8. [x] Add integration test `GetVaultsForDeregistration_IntegTest.kt`
9. [x] Verify build compiles successfully
10. [x] Verify test passes

## Implementation Notes

The implementation simply reverses the list from `RecentVaultsProvider.getRecentlyUsedVaultsImperfectly()`:
- Most recently used vaults appear **last** (least likely to deregister)
- Least recently used vaults appear **first** (most likely to deregister)
- Vaults not in recent history also appear first (alphabetically sorted)

This approach is simple and leverages existing infrastructure.
