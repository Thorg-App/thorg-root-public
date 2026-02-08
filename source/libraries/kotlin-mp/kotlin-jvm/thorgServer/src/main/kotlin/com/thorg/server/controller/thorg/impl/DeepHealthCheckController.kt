package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.DeepHealthCheckOperations
import com.thorg.server.controller.thorg.supporter.DirectoryMonitoringMessageFormatter
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.response.health.DirectoryMonitoringHealthResponse
import io.micronaut.http.annotation.Controller

/**
 * Controller for deep health checks of ThorgKernel infrastructure.
 *
 * Provides endpoints to verify that core infrastructure components
 * (file watchers, indexes, etc.) are functioning correctly.
 */
@Controller(ThorgServerConstants.UrlPath.Health.Deep.PATH)
class DeepHealthCheckController(
  private val thorgKernel: ThorgKernel,
  private val messageFormatter: DirectoryMonitoringMessageFormatter,
  outFactory: OutFactory,
) : DeepHealthCheckOperations {
  private val out = outFactory.getOutForClass(DeepHealthCheckController::class)

  override suspend fun checkDirectoryMonitoring(): DirectoryMonitoringHealthResponse =
    withRequestContext(out) {
      val result = thorgKernel.deepHealthChecker.checkDirectoryMonitoring()
      messageFormatter.formatResponse(result)
    }
}
