package com.thorg.core.kernel.internalApi

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.thorg.core.data.core.Vault
import com.thorg.core.kernel.data.internalApi.vault.VaultRegistrationResult

/**
 * API for vault registration and de-registration operations.
 *
 * Provides high-level operations for managing vaults in the workspace,
 * including validation and root.md creation.
 */
interface VaultInternalAPI {
  /**
   * Registers a directory as a vault.
   *
   * If the directory does not exist, it will be created.
   * If root.md does not exist, it will be created with a generated id.
   * If root.md exists but is malformed (missing id), throws [com.thorg.core.exception.VaultRootMdMalformedException].
   *
   * After successful registration, [com.thorg.core.orchestration.events.data.IndexChangeRequestEvent] events
   * are emitted for all note candidate files in the vault, triggering asynchronous indexing. Use
   * [com.thorg.core.orchestration.events.EventSystem.awaitZeroOutstandingEventsNoMinDelay] to wait for
   * indexing to complete if needed.
   *
   * @param directory The directory to register as a vault
   * @return The registration result containing the vault and whether root.md was created
   * @throws com.thorg.core.exception.VaultAlreadyExistsException if a vault already exists at this path
   * @throws com.thorg.core.exception.VaultRootMdMalformedException if root.md exists but is malformed
   */
  suspend fun register(directory: Directory): VaultRegistrationResult

  /**
   * Powers action of: [thorg.workspace.vault.deregister](thorg://notes/1b22fik4xbcs7dpuo12n906)
   *
   * De-registers a vault from the workspace.
   *
   * Removes the vault from the workspace configuration without deleting any files on disk.
   *
   * After successful de-registration, [com.thorg.core.orchestration.events.data.IndexChangeRequestEvent] events
   * are emitted for all notes that belonged to this vault, triggering asynchronous de-indexing. Use
   * [com.thorg.core.orchestration.events.EventSystem.awaitZeroOutstandingEventsNoMinDelay] to wait for
   * de-indexing to complete if needed.
   *
   * @param directory The directory of the vault to de-register
   * @return The removed vault
   * @throws com.thorg.core.exception.VaultNotRegisteredException if no vault was registered at that path
   */
  @AnchorPoint("anchor_point.PndlDCyfp8sG9ye83t7kVxNm.E")
  suspend fun deregister(directory: Directory): Vault

  /**
   * Powers list of choices for: [thorg.workspace.vault.deregister](thorg://notes/1b22fik4xbcs7dpuo12n906)
   *
   * Returns vaults ordered by likelihood for de-registration.
   *
   * Vaults that are least recently used appear first (most likely candidates for de-registration),
   * while vaults most recently used appear last.
   *
   * This is the reverse order of [com.thorg.core.data.core.vault.RecentVaultsProvider.getRecentlyUsedVaultsImperfectly].
   *
   * @return List of vaults ordered from least recently used to most recently used
   */
  @AnchorPoint("anchor_point.36dj3iqzvHitr5bOXfobotG4.E")
  suspend fun getVaultsForDeregistration(): List<Vault>

  /**
   * Returns directories eligible for vault registration.
   *
   * Scans workspace child directories for folders that:
   * - Have a valid root.md with an id field
   * - Are NOT already registered as vaults
   *
   * @return List of directories that can be registered as vaults
   */
  suspend fun getVaultsForRegistration(): List<Directory>
}