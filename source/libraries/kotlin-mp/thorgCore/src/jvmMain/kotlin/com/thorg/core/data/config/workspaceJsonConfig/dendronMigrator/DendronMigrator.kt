package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.config.workspaceJsonConfig.VaultConfig
import com.thorg.core.data.config.workspaceJsonConfig.Vaults
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigData
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.environment.directories.DirectoryWorkspace

/**
 * Parameters for vault migration.
 */
data class MigrateParams(
  val workspaceDirectory: DirectoryWorkspace,
  val dendronVaultConfigReader: DendronVaultConfigReader,
  val workspaceConfigJson: WorkspaceConfigJson,
)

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

/**
 * Implementation of [DendronMigrator].
 */
class DendronMigratorImpl(
  private val outFactory: OutFactory,
) : DendronMigrator {
  private val out: Out = outFactory.getOutForClass(DendronMigratorImpl::class)

  override suspend fun migrate(params: MigrateParams) {
    out.info("starting_dendron_migration")

    // Ensure .thorg/data directory exists
    params.workspaceDirectory.thorg.dataDir.mkdirs()

    val dendronVaults = params.dendronVaultConfigReader.readVaultEntries()

    out.info("found_dendron_vaults", Val(dendronVaults.size, ValType.COUNT))

    // Convert to WorkspaceConfigJson format
    // Key is the vault fsPath, value is empty VaultConfig
    val vaults: Vaults = dendronVaults.associate { vault ->
      vault.fsPath to VaultConfig()
    }

    params.workspaceConfigJson.write(WorkspaceConfigData(vaults = vaults))

    out.info("dendron_migration_completed")
  }
}

/** Factory function for creating [DendronMigrator]. */
fun dendronMigrator(outFactory: OutFactory): DendronMigrator = DendronMigratorImpl(outFactory)
