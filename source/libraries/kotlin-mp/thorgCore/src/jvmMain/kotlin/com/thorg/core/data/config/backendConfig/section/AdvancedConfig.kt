package com.thorg.core.data.config.backendConfig.section

import com.asgard.core.out.LogLevel
import kotlinx.serialization.Serializable

/**
 * Advanced configuration options for Thorg backend.
 *
 * These settings are for advanced use cases and fine-tuning server behavior.
 */
@Serializable
data class AdvancedConfig(
  /**
   * Minimum log level for server output.
   *
   * Logs at this level and above will be included in server output.
   * Lower levels will be filtered out.
   *
   * Common configurations:
   * - Production: INFO or WARN (reduces noise)
   * - Development: DEBUG or INFO (helpful debugging)
   * - Troubleshooting: TRACE or DEBUG (maximum detail)
   *
   * See [LogLevel] for all available options.
   */
  val logLevel: LogLevel,
)
