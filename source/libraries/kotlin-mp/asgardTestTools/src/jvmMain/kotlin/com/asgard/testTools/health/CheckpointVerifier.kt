package com.asgard.testTools.health

import com.asgard.core.health.HealthVerifier

/**
 * Aggregates multiple [HealthVerifier]s and executes them at a test checkpoint.
 */
class CheckpointVerifier(
  private val verifiers: List<HealthVerifier>,
) : HealthVerifier {
  /**
   * Executes each verifier in turn, throwing on first failure.
   */
  override suspend fun verify() = verifiers.forEach { it.verify() }
}
