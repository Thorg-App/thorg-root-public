# Implementation Plan: Vault Configuration Source Priority

## Overview

Modify `InitialVaultsReader` to implement priority-based configuration source selection:
1. **Priority 1**: `$THORG_WORKSPACE/.thorg/data/workspace_config.json` (if exists)
2. **Priority 2**: `dendron.yml` exists -> migrate to `workspace_config.json` -> use newly created file
3. **Priority 3**: Fall back to reading child directories (current fallback behavior)

## Architecture Changes

### 1. New Dependencies for InitialVaultsReader

`InitialVaultsReader` needs additional dependencies to support the new priority logic:

```kotlin
class InitialVaultsReader(
  private val workspaceDir: DirectoryWorkspace,
  private val vaultProviderL0: VaultProviderL0,
  private val outFactory: OutFactory,
  private val yamlMapper: YamlMapper,
  // NEW DEPENDENCIES:
  private val dendronMigrator: DendronMigrator,  // For auto-migration
)
```

### 2. Corresponding Update to VaultProviderL1Impl

Since `VaultProviderL1Impl` creates `InitialVaultsReader` internally, it needs the new dependency:

```kotlin
class VaultProviderL1Impl(
  workspaceDir: DirectoryWorkspace,
  private val vaultProviderL0: VaultProviderL0,
  outFactory: OutFactory,
  yamlMapper: YamlMapper,
  // NEW:
  dendronMigrator: DendronMigrator,
)
```

### 3. New Helper Method: Creating Vaults from WorkspaceConfigData

Add a new private method in `InitialVaultsReader` to create vaults from `WorkspaceConfigData`:

```kotlin
private suspend fun fromWorkspaceConfig(workspaceConfigJson: WorkspaceConfigJson): List<Vault> {
  val config = workspaceConfigJson.read()
  return config.vaults.keys.map { relativePath ->
    val vaultDir = directory(workspaceDir.resolve(relativePath))
    vaultProviderL0.createAndRegisterVault(vaultDir)
  }
}
```

### 4. Updated getInitialVaults Logic

```kotlin
suspend fun getInitialVaults(): List<Vault> {
  val workspaceConfigFile = workspaceDir.thorg.dataDir.resolve("workspace_config.json")
  val workspaceConfigJson = WorkspaceConfigJson(workspaceConfigFile.path)

  // Priority 1: workspace_config.json exists
  if (workspaceConfigFile.exists()) {
    out.info("using_workspace_config_json")
    return fromWorkspaceConfig(workspaceConfigJson)
  }

  // Priority 2: dendron.yml exists -> migrate -> use new config
  val dendronYamlFile = workspaceDir.resolve("dendron.yml")
  if (dendronYamlFile.exists()) {
    out.info("migrating_dendron_yaml_to_workspace_config")

    val dendronVaultConfigReader = dendronVaultConfigReader(
      yamlMapper.fromYamlFile(dendronYamlFile)
    )

    dendronMigrator.migrate(
      MigrateParams(
        workspaceDirectory = workspaceDir,
        dendronVaultConfigReader = dendronVaultConfigReader,
        workspaceConfigJson = workspaceConfigJson,
      )
    )

    return fromWorkspaceConfig(workspaceConfigJson)
  }

  // Priority 3: Fall back to child directories
  out.info("using_child_directories_fallback")
  return fromSimplyReadingWorkspaceChildDirs()
}
```

## Step-by-Step Implementation

### Step 1: Update InitialVaultsReader Constructor
- Add `dendronMigrator: DendronMigrator` parameter
- Add `out` property for structured logging

### Step 2: Implement fromWorkspaceConfig Method
- Create private method that reads `WorkspaceConfigData` and creates vaults
- Use existing pattern from vault creation

### Step 3: Update getInitialVaults Logic
- Implement the three-priority logic as described above
- Add structured logging for each path

### Step 4: Update VaultProviderL1Impl
- Add `dendronMigrator` parameter to constructor
- Pass it to `InitialVaultsReader`

### Step 5: Update Wire-up Code
- Find where `VaultProviderL1Impl` is instantiated
- Ensure `DendronMigrator` is provided (likely via `dendronMigrator(outFactory)`)

## Testing Strategy

### Unit Tests for InitialVaultsReader

Create `InitialVaultsReaderTest.kt` in `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/vault/impl/`:

```kotlin
class InitialVaultsReaderTest : AsgardDescribeSpec({
  describe("InitialVaultsReader") {
    describe("GIVEN workspace_config.json exists") {
      it("THEN uses workspace_config.json directly") {
        // Create temp workspace with .thorg/data/workspace_config.json
        // Verify vaults are loaded from workspace_config.json
      }

      it("THEN does NOT read dendron.yml even if it exists") {
        // Create temp workspace with both files
        // Verify dendron.yml is not parsed
      }
    }

    describe("GIVEN only dendron.yml exists (no workspace_config.json)") {
      it("THEN migrates dendron.yml to workspace_config.json") {
        // Create temp workspace with dendron.yml only
        // Verify migration is triggered
        // Verify workspace_config.json is created
      }

      it("THEN returns vaults from newly created workspace_config.json") {
        // Verify vaults match what was in dendron.yml
      }
    }

    describe("GIVEN neither workspace_config.json nor dendron.yml exists") {
      it("THEN falls back to reading workspace child directories") {
        // Create temp workspace with vault directories
        // Verify vaults are created from directories
      }
    }
  }
})
```

### Test Helpers Needed
- `createTempWorkspaceWithConfig(vaults: Map<String, VaultConfig>)` - creates workspace with workspace_config.json
- `createTempWorkspaceWithDendronYaml(vaults: List<String>)` - creates workspace with dendron.yml
- Mock `VaultProviderL0` using mockk

## Dependencies and Sequencing

1. **No new external dependencies** - all required components already exist
2. **Order of implementation**:
   1. Add constructor parameter to `InitialVaultsReader`
   2. Add `fromWorkspaceConfig` method
   3. Update `getInitialVaults` logic
   4. Update `VaultProviderL1Impl`
   5. Update any wire-up code
   6. Add unit tests
   7. Verify integration

## Design Decisions

### Why inject DendronMigrator instead of creating internally?
- **Testability**: Allows mocking in unit tests
- **SRP**: `InitialVaultsReader` orchestrates, `DendronMigrator` migrates
- **Follows existing patterns**: Constructor injection used throughout codebase

### Why not cache WorkspaceConfigData?
- Simplicity - reading once per kernel initialization is sufficient
- Follows KISS principle
- Caching can be added later if needed (YAGNI)

### Why use structured logging?
- Follows project standards (see CLAUDE.md guidelines)
- Enables monitoring of which path is taken

### Error Handling for Malformed workspace_config.json
- **Strategy**: Fail-fast with clear error messaging
- **Rationale**: If workspace_config.json exists but is malformed, let `WorkspaceConfigException` propagate
- This is simpler and follows existing patterns - users should fix the config file
- No silent fallback to dendron.yml (would mask the real issue)

## Code Cleanup

### Remove `fromDendronYaml()` Method
After implementation, the `fromDendronYaml()` method in `InitialVaultsReader` becomes unused.
It should be **removed entirely** since:
- Migration now goes through `DendronMigrator`
- The old `dendronYaml()` approach is replaced by the new priority logic
- Keeping dead code violates KISS principle
