package com.thorg.core.kernel.lifecycle.init.init_tracking

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.out.OutFactory
import com.thorg.core.orchestration.events.EventType

/**
 * This interface is for helping to track when the initialization is complete.
 * Primary motivation use case of this interface is getting integration test
 * in order.
 *
 * Use [[create]] to create instance of this interface. */
interface InitializationTracker {
  enum class Flag {
    /** [[EventType.DirectoriesAreNowBeingMonitored]] is expected to be emitted when this
     *  flag is set. */
    DIRECTORIES_ARE_MONITORED,
    SEARCH_IS_READY,
  }

  /** Waits for all the initialization flags to complete. */
  suspend fun waitForInitializationFlags()

  suspend fun markFlagAsComplete(flag: Flag)

  /** Mark initialization as failed with the given exception. */
  suspend fun markInitializationFailed(error: Exception)

  /** Get initialization error if one occurred, null otherwise. */
  fun getInitializationError(): SerializableThrowable?

  companion object {
    suspend fun create(outFactory: OutFactory): InitializationTracker = InitializationTrackerImpl.create(outFactory)
  }
}
