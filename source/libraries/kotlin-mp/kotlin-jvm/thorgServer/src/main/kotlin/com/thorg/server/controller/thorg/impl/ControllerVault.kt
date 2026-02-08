package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.VaultOperations
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.vault.DeregisterVaultApiRequest
import com.thorg.serverInterface.data.request.vault.RegisterVaultApiRequest
import com.thorg.serverInterface.data.response.vault.DeregisterVaultApiReply
import com.thorg.serverInterface.data.response.vault.RegisterVaultApiReply
import com.thorg.serverInterface.data.response.vault.VaultApiReply
import com.thorg.serverInterface.data.response.vault.toDirectoryApiReply
import com.thorg.serverInterface.data.response.vault.toVaultApiRepply
import io.micronaut.http.annotation.Controller

/**
 * Controller for vault registration and de-registration operations.
 */
@Controller(ThorgServerConstants.UrlPath.Vault.PATH)
class ControllerVault(
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) : VaultOperations {
  private val out: Out = outFactory.getOutForClass(ControllerVault::class)

  override suspend fun register(request: RegisterVaultApiRequest): RegisterVaultApiReply =
    withRequestContext(out) {
      val result = thorgKernel.api.vault.register(request.toDirectory())
      RegisterVaultApiReply.from(result)
    }

  override suspend fun deregister(request: DeregisterVaultApiRequest): DeregisterVaultApiReply =
    withRequestContext(out) {
      val vault = thorgKernel.api.vault.deregister(request.toDirectory())
      DeregisterVaultApiReply.from(vault)
    }

  override suspend fun getListForDeregistration(): List<VaultApiReply> =
    withRequestContext(out) {
      thorgKernel.api.vault.getVaultsForDeregistration().toVaultApiRepply()
    }

  override suspend fun getListForRegistration(): List<VaultApiReply> =
    withRequestContext(out) {
      thorgKernel.api.vault.getVaultsForRegistration().toDirectoryApiReply()
    }
}
