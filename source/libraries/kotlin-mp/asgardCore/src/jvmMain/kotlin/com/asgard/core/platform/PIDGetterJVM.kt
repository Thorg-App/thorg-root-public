package com.asgard.core.platform

/**
 * JVM implementation of [PIDGetter] that retrieves the process ID using ProcessHandle.
 *
 * The PID is cached after the first retrieval. Uses KISS principle: no locking is used
 * for cache population - it's acceptable if multiple threads call ProcessHandle.current().pid()
 * during a race condition before the cache is populated.
 */
class PIDGetterJVM : PIDGetter {
  private var cachedPID: Long? = null

  override fun getPID(): Long {
    // Simple caching without locking - KISS principle
    // Race condition during first call is acceptable
    if (cachedPID == null) {
      cachedPID = ProcessHandle.current().pid()
    }
    return cachedPID!!
  }
}
