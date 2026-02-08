package com.asgard.testTools.health.javaDeadLock

import com.asgard.core.health.HealthVerifier
import java.lang.management.ManagementFactory
import java.lang.management.ThreadMXBean

/**
 * Verifies absence of JVM thread deadlocks.
 *
 * NOTE: Only works for JVM threads, NOT coroutines.
 *
 * TODO: come up with a way to detect coroutine deadlocks.
 * Potentially Related: [DebugProbes](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-debug/kotlinx.coroutines.debug/-debug-probes/)
 */
class JavaThreadDeadlockHealthVerifier(
  private val mxBean: ThreadMXBean = ManagementFactory.getThreadMXBean(),
) : HealthVerifier {
  override suspend fun verify() {
    mxBean.findDeadlockedThreads()?.takeIf { it.isNotEmpty() }?.let { threads ->
      throw DeadlockDetectedException("Deadlock detected in thread tIDs=[${threads.joinToString()}]")
    }
  }
}

/**
 * Thrown when a deadlock is detected among JVM threads.
 */
class DeadlockDetectedException(
  message: String,
) : Exception(message)
