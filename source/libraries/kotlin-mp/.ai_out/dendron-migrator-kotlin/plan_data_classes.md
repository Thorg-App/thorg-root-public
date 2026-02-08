# Data Classes

## 1. DendronVaultEntry

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronVaultEntry.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

/**
 * Simplified vault entry from dendron.yml for migration purposes.
 * Contains only the essential fields needed for workspace_config.json migration.
 */
data class DendronVaultEntry(
  /**
   * Vault name. Derived from fsPath basename if not specified in YAML.
   */
  val name: String,

  /**
   * Filesystem path to vault, relative to workspace root.
   * For self-contained vaults, includes the '/notes' subdirectory.
   */
  val fsPath: String
)
```

## 2. MigrateParams

Location: Inside `DendronMigrator.kt`

```kotlin
/**
 * Parameters for vault migration.
 */
data class MigrateParams(
  val dendronVaultConfigReader: DendronVaultConfigReader,
  val workspaceConfigJson: WorkspaceConfigJson
)
```
