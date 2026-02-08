package com.thorg.core.data.core.vault

import com.asgard.core.file.Directory
import com.thorg.core.data.core.Vault

/**
 * Main facade for vault operations with auto-persistence.
 *
 * Coordinates between:
 * - [VaultRegistry]: In-memory vault tracking
 * - [VaultConfigStore]: Persistence layer
 *
 * All modifications (add/remove) are automatically persisted.
 */
interface VaultManager : VaultGetter {
    /**
     * Adds a vault at the given directory.
     *
     * Creates the vault object, registers it in the registry, and persists
     * the configuration.
     *
     * @param directory The directory for the new vault
     * @return The created vault
     * @throws com.thorg.core.exception.VaultAlreadyExistsException if a vault already exists at this path
     */
    suspend fun addVault(directory: Directory): Vault

    /**
     * Removes a vault by its directory.
     *
     * Removes from the registry and persists the updated configuration.
     *
     * @param directory The directory of the vault to remove
     * @return The removed vault, or null if not found
     */
    suspend fun removeVault(directory: Directory): Vault?

    /**
     * Gets an existing vault at the directory, or creates and registers a new one.
     *
     * New vaults are auto-persisted.
     *
     * @param directory The directory of the vault
     * @return The existing or newly created vault
     */
    suspend fun getOrCreate(directory: Directory): Vault

    /**
     * Gets a vault by its directory path.
     *
     * @param directory The directory to look up
     * @return The vault at the given directory, or null if not found
     */
    suspend fun getByPath(directory: Directory): Vault?

    /**
     * Gets all registered vaults.
     */
    override suspend fun getVaults(): List<Vault>
}
