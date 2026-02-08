package com.thorg.core.data.core.vault.impl

import com.thorg.core.data.config.workspaceJsonConfig.VaultConfig
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigData
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import com.thorg.core.data.core.vault.VaultConfigStore

/**
 * Implementation of [VaultConfigStore] that persists to workspace_config.json.
 *
 * @param workspaceConfigJson The WorkspaceConfigJson instance to read/write
 * @param configFileExists Function to check if the config file exists (for testability)
 */
class VaultConfigStoreImpl(
    private val workspaceConfigJson: WorkspaceConfigJson,
    private val configFileExists: suspend () -> Boolean,
) : VaultConfigStore {

    override suspend fun read(): VaultConfigSnapshot? {
        if (!configFileExists()) {
            return null
        }
        val data = workspaceConfigJson.read()
        return VaultConfigSnapshot(vaultRelativePaths = data.vaults.keys.toSet())
    }

    override suspend fun write(config: VaultConfigSnapshot) {
        // Read existing config to preserve per-vault settings
        val existingData = if (configFileExists()) workspaceConfigJson.read() else WorkspaceConfigData(vaults = emptyMap())

        // Merge: use existing VaultConfig if present, otherwise create new
        val updatedVaults = config.vaultRelativePaths.associateWith { path ->
            existingData.vaults[path] ?: VaultConfig()
        }
        workspaceConfigJson.write(WorkspaceConfigData(vaults = updatedVaults))
    }
}
