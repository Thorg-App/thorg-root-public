package com.asgard.testTools.health.memory

import com.asgard.core.health.HealthVerifier
import java.lang.management.ManagementFactory
import java.lang.management.MemoryMXBean

/**
 * Verifies that heap usage remains under the given threshold.
 */
class MemoryHealthVerifier(
  thresholdMB: Long,
  private val mxBean: MemoryMXBean = ManagementFactory.getMemoryMXBean(),
) : HealthVerifier {
  private val thresholdBytes: Long = thresholdMB.megabytesToBytes()

  override suspend fun verify() {
    val used = mxBean.heapMemoryUsage.used
    if (used > thresholdBytes) {
      throw MemoryLeakDetectedException(
        "Memory usage high: used=[%.2f MB] > threshold=[%.2f MB]"
          .format(used.bytesToMB(), thresholdBytes.bytesToMB()),
      )
    }
  }
}

/**
 * Extension to convert bytes into megabytes.
 */
private fun Long.bytesToMB(): Double = this.toDouble() / (1024 * 1024)

private fun Long.megabytesToBytes(): Long = this * 1024 * 1024

/**
 * Thrown when heap memory usage exceeds the configured threshold.
 */
class MemoryLeakDetectedException(
  message: String,
) : Exception(message)
