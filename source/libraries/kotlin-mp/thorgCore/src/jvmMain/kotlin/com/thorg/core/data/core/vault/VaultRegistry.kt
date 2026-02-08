package com.thorg.core.data.core.vault

import com.asgard.core.file.Directory
import com.thorg.core.data.core.Vault

/**
 * Thread-safe in-memory registry of active vaults.
 *
 * Responsible only for tracking vaults in memory. Does NOT handle persistence.
 * For persistence, see [VaultConfigStore].
 */
interface VaultRegistry {
    /**
     * Adds a vault to the registry.
     *
     * @throws com.thorg.core.exception.VaultAlreadyExistsException if a vault already exists at the same path
     */
    suspend fun add(vault: Vault)

    /**
     * Removes a vault from the registry by its directory path.
     *
     * @param directory The directory of the vault to remove
     * @return The removed vault, or null if no vault existed at that path
     */
    suspend fun remove(directory: Directory): Vault?

    /**
     * Gets a vault by its directory path.
     *
     * @param directory The directory to look up
     * @return The vault at the given directory, or null if not found
     */
    suspend fun getByPath(directory: Directory): Vault?

    /**
     * Gets all registered vaults.
     *
     * @return List of all vaults currently in the registry
     */
    suspend fun getAll(): List<Vault>
}
