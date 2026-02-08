package com.thorg.core.health

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValConvertible
import com.asgard.core.data.value.ValType
import kotlinx.serialization.Serializable

/**
 * Result of directory monitoring health check.
 *
 * This health check verifies that the file system watcher is functioning
 * by creating a test file and checking that the corresponding file event
 * is received within the timeout period.
 */
@Serializable
data class DirectoryMonitoringHealthResult(
  /** Whether the health check succeeded (event received within timeout) */
  val success: Boolean,
  /** Duration of the health check in milliseconds */
  val durationMs: Long,
  /** Error message if the check failed, null if successful */
  val errorMessage: String?,
  /** The type of file event received (e.g., "FileCreated"), null if timeout */
  val eventType: String?,
) : ValConvertible {
  override fun toVal(): Val = Val(this, ValType.HEALTH_CHECK_RESULT)
}
