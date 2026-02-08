package com.thorg.core.kernel.impl.internalApi

import com.thorg.core.kernel.internalApi.SyncInternalAPI
import com.thorg.core.orchestration.events.EventSystem
import kotlin.time.Duration

/**
 * Implementation of [SyncInternalAPI] that delegates to [EventSystem].
 */
class SyncInternalAPIImpl(
  private val eventSystem: EventSystem,
) : SyncInternalAPI {

  override suspend fun awaitSettled(timeout: Duration) {
    eventSystem.awaitZeroOutstandingEventsNoMinDelay(timeout)
  }
}
