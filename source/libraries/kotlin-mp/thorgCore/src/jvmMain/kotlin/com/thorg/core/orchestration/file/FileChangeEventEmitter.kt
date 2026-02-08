package com.thorg.core.orchestration.file

import com.thorg.core.data.core.Vault
import com.thorg.core.index.fileChangeProcessor.FileChangeEventListener
import com.thorg.core.orchestration.events.EventSystem

/**
 * Listens to changes in the file system for a given vault, and emits events using the [[EventSystem]]
 * when changes are detected.
 *
 * Related classes:
 * - [[FileChangeEventListener]]
 */
interface FileChangeEventEmitter {
  suspend fun addVaults(vararg newVaults: Vault)

  suspend fun removeVaults(vararg vaultsToRemove: Vault)

  suspend fun start(startedToWatchDirectoriesCallback: suspend () -> Unit)

  suspend fun stop()
}
