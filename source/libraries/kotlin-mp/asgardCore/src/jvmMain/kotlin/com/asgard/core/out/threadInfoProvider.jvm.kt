package com.asgard.core.out

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.util.System
import com.asgard.core.util.system

@ThreadSafe
class ThreadInfoProviderImpl(
  system: System,
) : ThreadInfoProvider {
  /**
   * Checks whether [-Dkotlinx.coroutines.debug] is set, if it is not
   * set we will not provide thread info.
   *
   *  Without the kotlinx.coroutines.debug system property being set thread
   *  info is not going to have co-routine name, it will not contain the thread name.
   *  **Co-routines can hop between threads**. Hence, having only the thread name without
   *  the co-routine name can very well cause more confusion than help.
   *
   *  [kotlinx.coroutines.debug (System Property)](thorg://notes/igivoe25sgcu2wifakjn267)
   *  */
  private val shouldProvideThreadInfo: Boolean =
    system.getPropertyOrNull("kotlinx.coroutines.debug") != null

  override fun getThreadInfo(): ThreadInfo? {
    if (!shouldProvideThreadInfo) {
      return null
    }

    val currentThread = Thread.currentThread()

    return ThreadInfo(
      name = currentThread.name,
      id = currentThread.id,
    )
  }
}

/** Eager singleton. */
private val threadInfoProvider: ThreadInfoProvider = ThreadInfoProviderImpl(system())

actual fun threadInfoProvider(): ThreadInfoProvider = threadInfoProvider
