package com.thorg.serverInterface.data.response.health

import io.micronaut.serde.annotation.Serdeable

/**
 * Response from directory monitoring health check endpoint.
 *
 * Contains both machine-readable status and human-readable message
 * formatted in markdown for direct display to users.
 */
@Serdeable
data class DirectoryMonitoringHealthResponse(
  /**
   * Whether the directory monitoring health check passed.
   * Based on DirectoryMonitoringHealthResult.success.
   */
  val passed: Boolean,
  /**
   * User-facing message in markdown format, ready for display.
   *
   * Message content varies by operating system and health check result:
   * - Linux: Includes inotify limit info and link to increase limit docs
   * - Other OS: Generic failure message and link to file issue
   */
  val message: String,
)
