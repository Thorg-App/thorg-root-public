# Vault Management Refactor - Implementation Summary

## Overview
Refactored vault management from the old `VaultProviderL0`/`VaultProviderL1` pattern to a cleaner architecture with three public interfaces and internal implementations.

## New Public Interfaces

### 1. VaultRegistry
**Location:** `/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultRegistry.kt`

In-memory registry for tracking vaults. Thread-safe with Mutex-based operations.

```kotlin
interface VaultRegistry {
  suspend fun add(vault: Vault)
  suspend fun remove(directory: Directory): Vault?
  suspend fun getByPath(directory: Directory): Vault?
  suspend fun getAll(): List<Vault>
}
```

### 2. VaultConfigStore
**Location:** `/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultConfigStore.kt`

Persistence layer for vault configuration.

```kotlin
interface VaultConfigStore {
  suspend fun read(): VaultConfigSnapshot?
  suspend fun write(config: VaultConfigSnapshot)
}

data class VaultConfigSnapshot(val vaultRelativePaths: Set<String>)
```

### 3. VaultManager
**Location:** `/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultManager.kt`

Main facade orchestrating vault operations with auto-persistence.

```kotlin
interface VaultManager : VaultGetter {
  suspend fun initialize()
  suspend fun addVault(directory: Directory): Vault
  suspend fun removeVault(directory: Directory): Vault?
  suspend fun getOrCreate(directory: Directory): Vault
  suspend fun getByPath(directory: Directory): Vault?
  override suspend fun getVaults(): List<Vault>
}
```

## API Change: Workspace.getVaults()

Changed `Workspace.vaults` from a property to a suspend function:
- **Before:** `val vaults: List<Vault>`
- **After:** `suspend fun getVaults(): List<Vault>`

This allows lazy initialization and proper async loading.

## Internal Components (Not Public)

- **VaultFactory** - Creates `VaultImpl` instances
- **VaultInitializer** - One-time vault loading with priority:
  1. `workspace_config.json` (if exists)
  2. `dendron.yml` migration (migrate, then use workspace_config.json)
  3. Child directories fallback (persists discovered vaults immediately)

## Deleted Files
- `VaultProviderL0.kt` / `VaultProviderL0Impl.kt`
- `VaultProviderL1.kt` / `VaultProviderL1Impl.kt`
- `VaultLocationMap.kt` / `VaultLocationMapImpl.kt`
- `InitialVaultsReader.kt` / `InitialVaultsReaderTest.kt`
- `VaultLocationMapImplTest.kt`

## Test Files Created/Updated
- `VaultRegistryImplTest.kt` - Tests for VaultRegistry
- `VaultConfigStoreImplTest.kt` - Tests for VaultConfigStore
- `VaultInitializerTest.kt` - Tests for VaultInitializer
- `DendronMigratorImplTest.kt` - Tests for dendron.yml migration
- `WorkspaceConfigJsonTest.kt` - Tests for workspace config JSON operations

## Decisions Made During Implementation

1. **VaultFactory stays internal** - No need to expose; `VaultManager` handles vault creation
2. **Auto-persistence on add/remove** - `VaultManagerImpl` persists to `workspace_config.json` automatically
3. **Fallback vault discovery persists immediately** - When discovering vaults from directories, saves them right away
4. **Test utility simplification** - Replaced `TF.vaultFactory()` with `TF.createVaultForTest()` that creates `VaultImpl` directly

---

## Iteration 2: Review Fixes

### CRITICAL Fix: VaultFinderImpl Uses Dynamic Vault List

**Problem:** `VaultFinderImpl` was initialized with a static `initialVaults` list, meaning dynamically added vaults wouldn't be visible.

**Solution:** Changed `VaultFinderImpl` to accept `VaultGetter` instead of `List<Vault>`:
- Made `VaultFinder.find()` methods suspend
- `VaultFinderImpl` now calls `vaultGetter.getVaults()` on each lookup
- Updated `NoteShallowParserL3VaultAwareImpl` to pre-compute vault mappings before `groupBy`
- Updated `ThorgKernelBuilder` wiring to pass `vaultManager` instead of `initialVaults`

### IMPORTANT Fixes

**1. Race Condition in VaultManagerImpl.getOrCreate**
- Added try-catch for `VaultAlreadyExistsException`
- On catch, retries lookup to get vault added by concurrent coroutine

**2. VaultConfigStore.write Preserves Existing Config**
- Reads existing config before write
- Merges: uses existing `VaultConfig` if present, otherwise creates new

**3. Created VaultManagerImplTest**
- Tests for addVault, removeVault, getOrCreate, getByPath, getVaults

### SUGGESTIONS Implemented

**1. Removed unused `createMockVault` function from VaultInitializerTest**

**2. WorkspaceImpl now uses `VaultGetter` instead of `VaultManager` (ISP)**

### Build Status
```
BUILD SUCCESSFUL
2331+ tests completed, 0 failed, 24 skipped
```
