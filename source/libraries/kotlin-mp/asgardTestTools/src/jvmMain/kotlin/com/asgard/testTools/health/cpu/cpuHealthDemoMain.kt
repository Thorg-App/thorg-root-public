package com.asgard.testTools.health.cpu

import com.asgard.testTools.InternalAsgardTestToolsFactory
import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory
import kotlin.concurrent.thread

private suspend fun main() {
  cpuDemo()
}

/**
 * Demonstrates CpuHealthVerifier success and failure.
 */
private suspend fun cpuDemo() {
  val threshold = 0.5 // 50% CPU usage threshold
  val verifier = CpuHealthVerifier(threshold, InternalAsgardTestToolsFactory.outFactory)
  val osMxBean = ManagementFactory.getOperatingSystemMXBean() as OperatingSystemMXBean

  // --- SUCCESS CASE ---
  println("▶ Running verification before CPU-intensive task")
  val initialLoad = osMxBean.processCpuLoad
  println("Current CPU load = ${formatCpuLoad(initialLoad)}")
  verifier.verify()
  println("✅ Verification passed (CPU load is below $threshold)\n")

  // --- FAILURE CASE ---
  println("▶ Starting CPU-intensive task to exceed threshold")

  // Start multiple threads to generate CPU load
  val numThreads = Runtime.getRuntime().availableProcessors()
  val howManySeconds = 6
  val loadThreads =
    List(numThreads) { threadIndex ->
      thread(start = true) {
        generateCpuLoad(durationSeconds = howManySeconds)

        println("Thread $threadIndex completed CPU load generation")
      }
    }

  // Print out CPU load every second
  thread {
    // Loop over a range from 1 to 10 (inclusive)
    for (i in 1..howManySeconds) {
      Thread.sleep(1000)
      val loadAfterTask = osMxBean.processCpuLoad
      println("Current CPU load = ${formatCpuLoad(loadAfterTask)}")
    }
  }

  // Wait for CPU load to increase
  Thread.sleep(((howManySeconds * 1000) / 2).toLong())

  verifyExpectToFail(verifier)

  // Wait for load threads to complete
  loadThreads.forEach { it.join() }

  // Check after the threads have completed giving some time for the CPU to settle
  Thread.sleep(50)
  verifier.verify()

  println("CPU load test completed")
}

private suspend fun verifyExpectToFail(verifier: CpuHealthVerifier) {
  println("▶ Running verification during high CPU load")
  try {
    verifier.verify()
    throw RuntimeException("❌ Verification unexpectedly passed. Try increasing load or lowering threshold.")
  } catch (ex: CpuOverloadDetectedException) {
    println("🚨 Verification failed as expected: ${ex.message}")
  }
}

/**
 * Generates CPU load by performing intensive calculations.
 *
 * @param durationSeconds How long to generate load
 */
private fun generateCpuLoad(durationSeconds: Int) {
  val endTime = System.currentTimeMillis() + durationSeconds * 1000

  // Perform CPU-intensive calculation until time expires
  while (System.currentTimeMillis() < endTime) {
    // Matrix operations are CPU intensive
    val matrix = Array(100) { DoubleArray(100) { Math.random() } }
    for (i in matrix.indices) {
      for (j in matrix[i].indices) {
        matrix[i][j] = Math.sin(matrix[i][j]) + Math.cos(matrix[i][j])
      }
    }
  }
}

/**
 * Formats CPU load as a percentage with proper handling of negative values.
 * (JVM may return negative values when CPU metrics are unavailable)
 */
private fun formatCpuLoad(load: Double): String = if (load < 0) "unavailable" else "%.2f%%".format(load * 100)
