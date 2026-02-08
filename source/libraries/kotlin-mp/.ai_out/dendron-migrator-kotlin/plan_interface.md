# Interface Design

## 1. DendronVaultConfigReader

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronVaultConfigReader.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

/**
 * Reads vault configuration entries from dendron.yml.
 *
 * This is a lightweight reader specifically for migration purposes.
 * Unlike [DendronYaml], it does not create full [Vault] instances.
 */
interface DendronVaultConfigReader {
  /**
   * Reads all vault entries from dendron.yml.
   *
   * @return List of vault entries with relative paths
   * @throws IllegalArgumentException if parsing fails
   */
  suspend fun readVaultEntries(): List<DendronVaultEntry>
}
```

## 2. DendronMigrator

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronMigrator.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

/**
 * Migrates vault configuration from dendron.yml to workspace_config.json.
 *
 * This migrator reads vault entries from dendron.yml and writes them
 * to workspace_config.json format. It only migrates the vault file paths,
 * not other vault properties.
 *
 * The migration does NOT modify dendron.yml - it only reads from it and
 * writes to workspace_config.json.
 */
interface DendronMigrator {
  /**
   * Migrates vaults from dendron.yml to workspace_config.json.
   *
   * Reads all vaults from dendron.yml and writes them to workspace_config.json.
   * Vault paths (fsPath from DendronVaultEntry) become keys in the vaults map,
   * with empty VaultConfig as values.
   *
   * @param params Migration parameters
   */
  suspend fun migrate(params: MigrateParams)
}
```
