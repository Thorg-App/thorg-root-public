package com.asgard.testTools.health.cpu

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.health.HealthVerifier
import com.asgard.core.out.OutFactory
import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory

/**
 * Verifies that process CPU load remains under the given threshold (0.0–1.0).
 */
class CpuHealthVerifier(
  private val threshold: Double,
  private val outFactory: OutFactory,
  private val osMxBean: OperatingSystemMXBean =
    ManagementFactory.getOperatingSystemMXBean() as OperatingSystemMXBean,
) : HealthVerifier {
  val out = outFactory.getOutForClass(CpuHealthVerifier::class)

  override suspend fun verify() {
    val load = osMxBean.processCpuLoad

    out.info(
      "verifying-cpu-load-is-under-threshold",
      Val(
        load,
        ValType.CPU_LOAD,
        "current_cpu_load",
      ),
      Val(
        threshold,
        ValType.CPU_LOAD,
        "threshold_cpu_load",
      ),
    )

    if (load >= 0 && load > threshold) {
      throw CpuOverloadDetectedException("CPU load is too high: current=[$load] > threshold=[$threshold]")
    }
  }
}

/**
 * Thrown when process CPU load exceeds the configured threshold.
 */
class CpuOverloadDetectedException(
  message: String,
) : Exception(message)
