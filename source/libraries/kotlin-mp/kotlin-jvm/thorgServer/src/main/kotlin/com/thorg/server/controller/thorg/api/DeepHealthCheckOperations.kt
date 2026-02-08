package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.response.health.DirectoryMonitoringHealthResponse
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Get

/**
 * Operations for deep health checks of ThorgKernel infrastructure.
 *
 * These endpoints perform actual infrastructure checks (file watchers, indexes, etc.)
 * to verify system health beyond simple "is it running" checks.
 */
interface DeepHealthCheckOperations {
  @Get(
    uri = ThorgServerConstants.UrlPath.Health.Deep.Suffix.DIRECTORY_MONITORING,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun checkDirectoryMonitoring(): DirectoryMonitoringHealthResponse
}
