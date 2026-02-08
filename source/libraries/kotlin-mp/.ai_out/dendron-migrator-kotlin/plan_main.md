# Plan Main: Dendron Migrator in Kotlin (Revised)

## Executive Summary

Create a **separate, focused interface** `DendronVaultConfigReader` specifically for reading vault configuration entries from `dendron.yml` without creating full `Vault` instances.

This approach follows the **Single Responsibility Principle** - the existing `DendronYaml` is for initializing the vault system, while `DendronVaultConfigReader` is for reading configuration entries for migration purposes.

## Key Design Decisions

1. **DRY**: Extract shared vault parsing logic to `DendronVaultParsingUtil`
2. **Directory Creation**: Include `DirectoryWorkspace` in params for creating `.thorg/data`
3. **Simplified Data**: `DendronVaultEntry` only contains `fsPath` (no unused `name` field)
4. **Custom Exception**: Use `DendronYamlParseException` for parsing errors

## File Structure

```
thorgCore/src/commonMain/kotlin/com/thorg/core/data/
  dendron/impl/
    DendronYamlConstants.kt      # Existing - add DendronVaultParsingUtil here
    DendronYamlImpl.kt           # Existing - refactor to use shared utility
  config/workspaceJsonConfig/dendronMigrator/
    DendronVaultEntry.kt         # Data class (fsPath only)
    DendronVaultConfigReader.kt  # Interface + Impl
    DendronMigrator.kt           # Interface + Impl + MigrateParams
    DendronYamlParseException.kt # Custom exception
```

## Dependencies & Sequence

1. Add `DendronVaultParsingUtil` to `DendronYamlConstants.kt`
2. Refactor `DendronYamlImpl` to use shared utility
3. Create `DendronYamlParseException`
4. Create `DendronVaultEntry` data class
5. Create `DendronVaultConfigReader` interface + impl
6. Create `DendronMigrator` interface + impl + `MigrateParams`
7. Write tests (unit + integration)

## Critical Files

- `DendronYamlImpl.kt` - Refactor to use shared utility
- `DendronYamlConstants.kt` - Add `DendronVaultParsingUtil`
- `WorkspaceConfigJson.kt` - Target for migration write
- `DirectoryThorgDirInWorkspace.kt` - Provides `dataDir.mkdirs()`
