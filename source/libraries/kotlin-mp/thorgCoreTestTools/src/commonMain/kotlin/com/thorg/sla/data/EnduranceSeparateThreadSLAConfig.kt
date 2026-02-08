package com.thorg.sla.data

import com.asgard.core.health.HealthVerifierThresholds
import kotlin.time.Duration

data class EnduranceSeparateThreadSLAConfig(
  /** How long do you want the endurance test to go. */
  val howLongToEndure: Duration,
  /**
   * Note number of notes corresponds how many individual co-routines will be spun up as
   * each note in this test gets its own co-routine. */
  val howManyNotes: Int,
  val healthVerifierThresholds: HealthVerifierThresholds,
  val delayInEachThreadPriorToAssertions: Duration,
)
