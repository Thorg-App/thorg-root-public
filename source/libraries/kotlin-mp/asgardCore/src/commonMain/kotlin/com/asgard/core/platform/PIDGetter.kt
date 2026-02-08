package com.asgard.core.platform

/**
 * Gets the process ID (PID) of the current process.
 */
interface PIDGetter {
  /**
   * Returns the process ID of the current running process.
   * The result is cached after the first call.
   */
  fun getPID(): Long
}

/**
 * Returns the singleton [PIDGetter] instance for the current platform.
 *
 * This follows the same pattern as [com.asgard.core.out.threadInfoProvider] -
 * an eager singleton initialized at first access.
 */
expect fun pidGetter(): PIDGetter
