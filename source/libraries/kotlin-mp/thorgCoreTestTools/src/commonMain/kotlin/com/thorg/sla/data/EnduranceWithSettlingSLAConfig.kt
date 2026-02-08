package com.thorg.sla.data

import com.asgard.core.health.HealthVerifierThresholds
import kotlin.time.Duration

data class EnduranceWithSettlingSLAConfig(
  /** How long do you want the endurance test to go. */
  val howLongToEndure: Duration,
  val howManyNotes: Int,
  /**
   * How long to wait for index/ThorgKernel to settle after each change
   * prior to doing assertions. Aim to be a bit more lenient than load tests
   * as fow now we won't have retries of settlement. */
  val maxAllowedTimeForSettling: Duration,
  val healthVerifierThresholds: HealthVerifierThresholds,
  /** This is the delay that we give prior to performing the health checks. p*/
  val howLongToWaitBeforeHealthChecks: Duration,
  /** When performing assertions how big is the sample size */
  val sampleSize: Int,
)
