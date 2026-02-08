package com.thorg.core.health

/**
 * Deep health checker for ThorgKernel infrastructure components.
 *
 * "Deep" health checks exercise actual infrastructure (file watchers, indexes, etc.)
 * rather than just checking if services are instantiated.
 *
 * These checks are intended for:
 * - Startup diagnostics
 * - Manual troubleshooting
 * - CI/CD validation
 *
 * They are NOT intended for high-frequency monitoring.
 *
 * Related: [Deep Health Checks](thorg://notes/TODO)
 */
interface DeepHealthChecker {
  /**
   * Checks that directory monitoring (file watcher) is functioning correctly.
   *
   * How it works:
   * 1. Creates a unique test directory under .thorg/tmp/
   * 2. Starts a file watcher on that directory
   * 3. Creates a test file
   * 4. Waits for FileCreated event with [DIRECTORY_WATCH_TIMEOUT_MILLIS]
   * 5. Cleans up test directory and file watcher
   *
   * @return Result with success status, duration, error message, and event type
   * @throws com.thorg.core.health.impl.DirectoryMonitoringSetupFailedException if setup fails
   *         (e.g., can't create directory, can't start watcher)
   */
  suspend fun checkDirectoryMonitoring(): DirectoryMonitoringHealthResult

  companion object {
    const val DIRECTORY_WATCH_TIMEOUT_MILLIS = 1500L
  }
}
