package com.thorg.core.data.core.vault.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import com.thorg.core.data.core.vault.VaultConfigStore
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.exception.VaultAlreadyExistsException

/**
 * Implementation of [VaultManager] that coordinates between VaultRegistry and VaultConfigStore.
 *
 * All modifications (add/remove) are automatically persisted to the VaultConfigStore.
 *
 * @param vaultRegistry In-memory vault tracking
 * @param vaultConfigStore Persistence layer
 * @param vaultFactory Factory for creating Vault instances (internal implementation detail)
 * @param workspaceDir The workspace root directory (for relative path calculation)
 * @param outFactory Factory for creating Out instances
 */
class VaultManagerImpl internal constructor(
    private val vaultRegistry: VaultRegistry,
    private val vaultConfigStore: VaultConfigStore,
    private val vaultFactory: VaultFactory,
    private val workspaceDir: DirectoryWorkspace,
    private val outFactory: OutFactory,
) : VaultManager {
    private val out: Out = outFactory.getOutForClass(VaultManagerImpl::class)

    override suspend fun addVault(directory: Directory): Vault {
        out.info("adding_vault", Val(directory.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING))

        val vault = vaultFactory.create(directory)
        vaultRegistry.add(vault)
        persistCurrentState()

        out.info("vault_added", Val(directory.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING))
        return vault
    }

    override suspend fun removeVault(directory: Directory): Vault? {
        out.info("removing_vault", Val(directory.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING))

        val removed = vaultRegistry.remove(directory)
        if (removed != null) {
            persistCurrentState()
            out.info("vault_removed", Val(directory.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING))
        } else {
            out.debugWithoutValues("vault_not_found_for_removal")
        }
        return removed
    }

    override suspend fun getOrCreate(directory: Directory): Vault {
        val existing = vaultRegistry.getByPath(directory)
        if (existing != null) {
            return existing
        }

        // Create new vault and persist.
        // Handle race condition: another coroutine may have added the vault between our check and add.
        return try {
            addVault(directory)
        } catch (e: VaultAlreadyExistsException) {
            // Another coroutine added it concurrently - retry lookup
            vaultRegistry.getByPath(directory)
                ?: throw IllegalStateException(
                    "Vault disappeared after VaultAlreadyExistsException for path=[${directory.absoluteNormalizedPathStr}]"
                )
        }
    }

    override suspend fun getByPath(directory: Directory): Vault? {
        return vaultRegistry.getByPath(directory)
    }

    override suspend fun getVaults(): List<Vault> {
        return vaultRegistry.getAll()
    }

    private suspend fun persistCurrentState() {
        val vaults = vaultRegistry.getAll()
        val relativePaths = vaults.map { vault: Vault ->
            vault.directory.path.relativeTo(workspaceDir.path).relativeNormalizedPathStr
        }.toSet()
        vaultConfigStore.write(VaultConfigSnapshot(relativePaths))
    }
}
