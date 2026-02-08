package com.asgard.core.threading.awaitable

import com.asgard.core.annotation.ThreadSafe

/**
 * A thread-safe boolean flag that supports suspending until the flag becomes true.
 *
 * See [com.asgard.core.threading.coordination.FlagLatch].
 *
 *  Part of the motivation for existence of this class is to enable navigation
 *  to awaitable boolean name. */
@ThreadSafe("implementation of this must be thread safe.")
abstract class AwaitableBoolean : Awaitable {
  final override suspend fun _protectedAwait() {
    awaitForTrue()
  }

  abstract suspend fun awaitForTrue()

  abstract suspend fun getValue(): Boolean

  abstract suspend fun setValue(value: Boolean)
}
