package com.thorg.core.data.core.vault.impl

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.exception.VaultAlreadyExistsException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Thread-safe implementation of [VaultRegistry].
 *
 * Uses a Mutex to ensure thread safety for all operations.
 */
@ThreadSafe("Uses mutex on every call.")
class VaultRegistryImpl : VaultRegistry {
    private val core = VaultRegistryImplCore()
    private val mutex = Mutex()

    override suspend fun add(vault: Vault) {
        mutex.withLock {
            core.add(vault)
        }
    }

    override suspend fun remove(directory: Directory): Vault? =
        mutex.withLock {
            core.remove(directory)
        }

    override suspend fun getByPath(directory: Directory): Vault? =
        mutex.withLock {
            core.getByPath(directory)
        }

    override suspend fun getAll(): List<Vault> =
        mutex.withLock {
            core.getAll()
        }
}

@NotThreadSafe
private class VaultRegistryImplCore : VaultRegistry {
    private val vaults: MutableMap<String, Vault> = mutableMapOf()

    override suspend fun add(vault: Vault) {
        val pathKey = vault.directory.absoluteNormalizedPathStr
        if (vaults.containsKey(pathKey)) {
            throw VaultAlreadyExistsException(
                MessageWithValues(
                    "Vault already exists at this location.",
                    Val(pathKey, ValType.FILE_PATH_STRING),
                ),
            )
        }
        vaults[pathKey] = vault
    }

    override suspend fun remove(directory: Directory): Vault? {
        return vaults.remove(directory.absoluteNormalizedPathStr)
    }

    override suspend fun getByPath(directory: Directory): Vault? =
        vaults[directory.absoluteNormalizedPathStr]

    override suspend fun getAll(): List<Vault> = vaults.values.toList()
}
