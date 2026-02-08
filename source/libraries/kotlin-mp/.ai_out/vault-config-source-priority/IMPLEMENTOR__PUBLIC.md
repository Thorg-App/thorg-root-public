# Implementation Summary: Vault Configuration Source Priority

## Overview

Implemented priority-based vault configuration loading in `InitialVaultsReader`:

1. **Priority 1**: `$THORG_WORKSPACE/.thorg/data/workspace_config.json` (if exists)
2. **Priority 2**: `dendron.yml` exists -> migrate to `workspace_config.json` -> use newly created file
3. **Priority 3**: Fall back to reading child directories (current fallback behavior)

## Files Modified

### 1. `InitialVaultsReader.kt`
**Path**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/InitialVaultsReader.kt`

Changes:
- Added `DendronMigrator` as a constructor dependency for migration capability
- Added `Out` property for structured logging
- Added `fromWorkspaceConfig()` method to create vaults from `WorkspaceConfigJson`
- Rewrote `getInitialVaults()` with the three-priority logic
- Removed unused `fromDendronYaml()` method (cleanup per plan)

### 2. `VaultProviderL1Impl.kt`
**Path**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultProviderL1Impl.kt`

Changes:
- Added `DendronMigrator` to constructor parameters
- Passes it to `InitialVaultsReader`

### 3. `ThorgKernelBuilder.kt`
**Path**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

Changes:
- Added import for `dendronMigrator` factory function
- Added `dendronMigrator(outFactory)` parameter to `VaultProviderL1Impl` constructor call (line ~156)

## New Files Created

### 1. `InitialVaultsReaderTest.kt`
**Path**: `/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/vault/impl/InitialVaultsReaderTest.kt`

Test coverage:
- GIVEN workspace_config.json exists THEN uses it directly
- GIVEN workspace_config.json exists THEN does NOT migrate even if dendron.yml also exists
- GIVEN only dendron.yml exists THEN migrates and uses workspace_config.json
- GIVEN only dendron.yml exists THEN returns vaults from newly created workspace_config.json
- GIVEN neither exists THEN falls back to child directories
- GIVEN neither exists THEN excludes hidden directories from fallback

## Design Decisions

1. **Used `resolveDirectory()` instead of `directory()`**: The `Directory.resolve()` method returns a `File`, not a `Directory`. Used `resolveDirectory()` to get the vault directories correctly.

2. **Removed `fromDendronYaml()` method**: The old method is no longer needed since migration now goes through `DendronMigrator`. Removed to follow KISS principle.

3. **Error handling strategy**: Let `WorkspaceConfigException` propagate if workspace_config.json exists but is malformed (fail-fast approach as recommended in plan review).

## Test Results

All tests pass:
- `InitialVaultsReaderTest` - 6 tests passed
- `DendronMigratorImplTest` - existing tests still pass
