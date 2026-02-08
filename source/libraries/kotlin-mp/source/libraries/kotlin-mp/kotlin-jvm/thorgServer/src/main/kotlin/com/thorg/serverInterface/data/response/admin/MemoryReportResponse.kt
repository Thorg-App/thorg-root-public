package com.thorg.serverInterface.data.response.admin

import io.micronaut.serde.annotation.Serdeable

/**
 * Response from memory report endpoint containing JVM memory usage information.
 *
 * All memory values are in megabytes (MB) for human readability.
 */
@Serdeable
data class MemoryReportResponse(
  /**
   * Total amount of memory currently available to the JVM in MB.
   * This can grow up to maxMemoryMb if needed.
   */
  val totalMemoryMb: Double,
  /**
   * Amount of free memory within the currently allocated memory in MB.
   * This is the unused portion of totalMemoryMb.
   */
  val freeMemoryMb: Double,
  /**
   * Amount of memory currently in use in MB.
   * Calculated as: totalMemoryMb - freeMemoryMb
   */
  val usedMemoryMb: Double,
  /**
   * Maximum amount of memory that the JVM will attempt to use in MB.
   * This is determined by -Xmx JVM parameter.
   */
  val maxMemoryMb: Double,
  /**
   * Available memory that can still be allocated in MB.
   * Calculated as: maxMemoryMb - usedMemoryMb
   */
  val availableMemoryMb: Double,
)
