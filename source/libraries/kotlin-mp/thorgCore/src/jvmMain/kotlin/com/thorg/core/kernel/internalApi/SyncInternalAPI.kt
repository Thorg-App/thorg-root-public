package com.thorg.core.kernel.internalApi

import kotlin.time.Duration

/**
 * API for synchronization operations.
 *
 * Provides methods to wait for the kernel to reach a settled state
 * where all outstanding events have been processed.
 */
interface SyncInternalAPI {
  /**
   * Awaits until all outstanding events have been processed.
   *
   * This is useful for ensuring consistency after operations that trigger
   * asynchronous events (e.g., vault registration, file modifications).
   *
   * NOTE: Be careful of this method, as it does NOT add any minimum delays for file modification
   * propagation prior to awaiting for settlement. See
   * [Modify Events take time to reach EventSystem](thorg://notes/oupaxlyt0va98romyo9vfcf)
   *
   * @param timeout Maximum time to wait for settlement
   * @throws kotlinx.coroutines.TimeoutCancellationException if timeout is exceeded
   */
  suspend fun awaitSettled(timeout: Duration)
}
