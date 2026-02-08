package com.asgard.core.health

data class HealthVerifierThresholds(
  val memoryInMB: Long,
  val cpuLoadThreshold: Double,
) {
  init {
    require(cpuLoadThreshold in 0.0..1.0) {
      "CPU load threshold must be between 0.0 and 1.0, but was [$cpuLoadThreshold]"
    }
  }
}

/**
 * Common contract for all health verifiers executed at test checkpoints.
 *
 * Get instance of combined health verifier with [combinedHealthVerifier].
 */
interface HealthVerifier {
  /**
   * Performs verification of a single system health aspect.
   *
   * @throws Exception if verification fails
   */
  suspend fun verify()
}
