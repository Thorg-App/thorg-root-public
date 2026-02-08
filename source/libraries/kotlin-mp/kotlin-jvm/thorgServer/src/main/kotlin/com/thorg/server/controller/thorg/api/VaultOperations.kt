package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.vault.DeregisterVaultApiRequest
import com.thorg.serverInterface.data.request.vault.RegisterVaultApiRequest
import com.thorg.serverInterface.data.response.vault.DeregisterVaultApiReply
import com.thorg.serverInterface.data.response.vault.RegisterVaultApiReply
import com.thorg.serverInterface.data.response.vault.VaultApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post

/**
 * Operations for vault registration and de-registration.
 */
interface VaultOperations {
  /**
   * Registers a directory as a vault.
   *
   * If root.md does not exist, it will be created with a generated id.
   *
   * This operation triggers asynchronous indexing of all notes in the vault.
   * The response returns immediately; use kernel event system to await completion if needed.
   */
  @Post(
    uri = ThorgServerConstants.UrlPath.Vault.Suffix.REGISTER,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun register(
    @Body request: RegisterVaultApiRequest,
  ): RegisterVaultApiReply

  /**
   * De-registers a vault from the workspace.
   *
   * Removes the vault from the workspace configuration without deleting any files on disk.
   *
   * This operation triggers asynchronous de-indexing of all notes from this vault.
   * The response returns immediately; use kernel event system to await completion if needed.
   */
  @Post(
    uri = ThorgServerConstants.UrlPath.Vault.Suffix.DEREGISTER,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun deregister(
    @Body request: DeregisterVaultApiRequest,
  ): DeregisterVaultApiReply

  /**
   * Returns vaults ordered by likelihood for de-registration.
   *
   * Vaults that are least recently used appear first (most likely candidates for de-registration),
   * while vaults most recently used appear last.
   */
  @Get(
    uri = ThorgServerConstants.UrlPath.Vault.Suffix.GET_LIST_FOR_DEREGISTRATION,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getListForDeregistration(): List<VaultApiReply>

  /**
   * Returns directories eligible for vault registration.
   *
   * Scans workspace for folders with valid root.md that are not yet registered.
   */
  @Get(
    uri = ThorgServerConstants.UrlPath.Vault.Suffix.GET_LIST_FOR_REGISTRATION,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getListForRegistration(): List<VaultApiReply>
}
