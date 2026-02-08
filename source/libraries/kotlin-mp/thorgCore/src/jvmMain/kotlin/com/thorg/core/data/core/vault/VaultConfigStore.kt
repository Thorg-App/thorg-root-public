package com.thorg.core.data.core.vault

/**
 * Persistence layer for vault configuration.
 *
 * Responsible for reading from and writing to the workspace configuration file.
 * This abstraction allows VaultManager to persist vault changes without
 * directly depending on WorkspaceConfigJson.
 */
interface VaultConfigStore {
    /**
     * Reads the current vault configuration from persistence.
     *
     * @return The current configuration snapshot, or null if no config file exists
     */
    suspend fun read(): VaultConfigSnapshot?

    /**
     * Writes the vault configuration to persistence.
     *
     * @param config The configuration to write
     */
    suspend fun write(config: VaultConfigSnapshot)
}

/**
 * A snapshot of vault configuration for persistence.
 *
 * Contains relative paths from the workspace root to each vault directory.
 *
 * @property vaultRelativePaths Set of relative paths (in Unix format) from workspace root
 */
data class VaultConfigSnapshot(
    val vaultRelativePaths: Set<String>
)
