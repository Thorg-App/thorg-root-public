package com.thorg.core.kernel.lifecycle.init.init_tracking

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.data.toSerializableThrowable
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.coordination.SyncFlags
import com.thorg.core.Constants

/**
 * Synchronization construct for knowing when Thorg has been initialized.
 *
 * Note use [[create]] function to get instance of this class.
 *  */
class InitializationTrackerImpl private constructor(
  outFactory: OutFactory,
) : InitializationTracker {
  private val syncFlags = SyncFlags(outFactory)
  private val out = outFactory.getOutForClass(InitializationTrackerImpl::class)

  // Initialization error state. Written once on failure, read multiple times by ping endpoint.
  // Thread-safe via @Volatile since there's only a single write (no CAS operations needed).
  @Volatile
  private var initializationError: SerializableThrowable? = null

  private fun getInitializationFlagNames(): List<String> = InitializationTracker.Flag.entries.map { it.name }

  companion object {
    suspend fun create(outFactory: OutFactory): InitializationTracker {
      val tracker = InitializationTrackerImpl(outFactory)

      // Register all the initialization flags as incomplete.
      tracker.getInitializationFlagNames().forEach {
        tracker.syncFlags.registerIncompleteFlag(it)
      }

      return tracker
    }
  }

  override suspend fun waitForInitializationFlags() {
    // We do not need to log much here as the syncFlags will log the progress.
    // But would be nice to know that we are going into the wait for initialization flags.
    out.info("Waiting for initialization flags to complete...")

    syncFlags.waitForFlagsWithTimeout(
      getInitializationFlagNames(),
      Constants.Initialization.INITIALIZATION_TIMEOUT,
      Constants.Initialization.INITIALIZATION_LOG_INTERVAL_ON_FLAG,
    )

    out.info("Completed waiting for initialization flags.")
  }

  override suspend fun markFlagAsComplete(flag: InitializationTracker.Flag) {
    syncFlags.completeFlag(flag.name)
  }

  override suspend fun markInitializationFailed(error: Exception) {
    // Convert to SerializableThrowable for storage. Note: the original exception is already
    // logged by the caller (Initializer) before this method is called.
    initializationError = error.toSerializableThrowable()
  }

  override fun getInitializationError(): SerializableThrowable? = initializationError
}
