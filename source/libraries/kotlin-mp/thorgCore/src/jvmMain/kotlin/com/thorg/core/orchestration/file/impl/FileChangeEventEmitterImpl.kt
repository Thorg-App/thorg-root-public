package com.thorg.core.orchestration.file.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Vault
import com.thorg.core.exception.VaultAlreadyBeingWatchedException
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.file.FileChangeEventEmitter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

@AnchorPoint("anchor_point.hir6eMVkMJBCsnAVM5FPFRQr")
class FileChangeEventEmitterImpl(
  private val outFactory: OutFactory,
  private val fileWatcher: FileWatcher,
  private val eventSystem: EventSystem,
) : FileChangeEventEmitter {
  private var vaults: Set<Vault> = setOf()

  @Volatile
  private var currentlyWatchingVaults = false

  private val coroutineFriendlyMutex = Mutex()

  override suspend fun addVaults(vararg newVaults: Vault) {
    val newVaults = newVaults.toSet()

    addVaults(newVaults)
  }

  private suspend fun addVaults(newVaults: Set<Vault>) {
    coroutineFriendlyMutex.withLock {
      if (doConflictingDirectoryPathsExist(newVaults)) {
        throw createVaultAlreadyBeingWatchedException(newVaults)
      }
      this.vaults += newVaults
      fileWatcher.addToWatchedDirectories(newVaults.map { it.directory })
    }
  }

  private fun doConflictingDirectoryPathsExist(newVaults: Set<Vault>): Boolean {
    val prevVaultPaths = vaults.map { it -> it.directory.absoluteNormalizedPathStr }.toSet()
    return newVaults.map { it.directory.absoluteNormalizedPathStr }.intersect(prevVaultPaths.toSet()).isNotEmpty()
  }

  private fun createVaultAlreadyBeingWatchedException(newVaults: Set<Vault>) =
    VaultAlreadyBeingWatchedException(
      MessageWithValues(
        message =
          "Attempted to add vaults that are already being watched. This is not allowed" +
            " to prevent duplicate events from being emitted.",
        Val(vaults.toString(), ValType.LIST_OF_VAULT_NAMES, "vaults already being watched"),
        Val(newVaults.toString(), ValType.LIST_OF_VAULT_NAMES, "vaults requested to be added"),
      ),
    )

  override suspend fun removeVaults(vararg vaultsToRemove: Vault) {
    coroutineFriendlyMutex.withLock {
      // In theory, the below line could be confusing if a Vault is added, and then a new Vault with the same
      // directory path is removed. However, responsibility for proecting against this case is delegated to
      // [com.thorg.core.data.core.vault.impl.VaultLocationMapImpl], which prevents two vaults to the same path
      // from existing.
      this.vaults = this.vaults - vaultsToRemove.toSet()
      fileWatcher.removeFromWatchedDirectories(vaultsToRemove.map { it.directory })
    }
  }

  override suspend fun start(startedToWatchDirectoriesCallback: (suspend () -> Unit)) {
    coroutineFriendlyMutex.withLock {
      if (!currentlyWatchingVaults) {
        startWatchingVaults(startedToWatchDirectoriesCallback)
        currentlyWatchingVaults = true
      }
    }
  }

  override suspend fun stop() {
    coroutineFriendlyMutex.withLock {
      if (currentlyWatchingVaults) {
        stopWatchingVaults()
        currentlyWatchingVaults = false
      }
    }
  }

  private suspend fun startWatchingVaults(startedToWatchDirectoriesCallback: (suspend () -> Unit)) {
    fileWatcher.startWatching({ fileWatcherEvent ->
      eventSystem.enqueueEventForEmission(
        FileNotificationEvent(
          filePath = fileWatcherEvent.filePath,
          updateType = fileWatcherEvent.eventType,
        ),
      )
    }, startedToWatchDirectoriesCallback)
  }

  private suspend fun stopWatchingVaults() {
    fileWatcher.stopWatching()
  }
}
