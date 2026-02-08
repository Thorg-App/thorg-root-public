package com.asgard.testTools.health.memory

import java.lang.management.ManagementFactory

private suspend fun main() {
  demo()
}

/**
 * Demonstrates MemoryHealthVerifier success and failure.
 */
private suspend fun demo() {
  val thresholdBytes = 10L * 1024 * 1024 // 10MB
  val verifier = MemoryHealthVerifier(thresholdBytes)

  // --- SUCCESS CASE ---
  println("▶ Running verification before allocation")
  verifier.verify()
  println("✅ Verification passed (heap usage is below $thresholdBytes bytes)\n")

  // --- FAILURE CASE ---
  println("▶ Allocating >20MB to exceed threshold")
  // Allocate roughly twice the threshold
  val leak = ByteArray((thresholdBytes * 2).toInt())

  // Print current heap usage for clarity
  val usedAfterAlloc = ManagementFactory.getMemoryMXBean().heapMemoryUsage.used
  println("Current heap usage = $usedAfterAlloc bytes")

  println("▶ Running verification after allocation")
  try {
    verifier.verify()
    throw RuntimeException("❌ Verification should have failed due to high memory usage")
  } catch (ex: MemoryLeakDetectedException) {
    println("🚨 Verification failed as expected: ${ex.message}")
  }
}
