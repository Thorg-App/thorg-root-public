package com.thorg.sla.data

import com.asgard.core.health.HealthVerifierThresholds
import kotlin.time.Duration

data class EnduranceNoSettlingSLAConfig(
  /** How long do you want the endurance test to go. */
  val howLongToEndure: Duration,
  val howManyNotes: Int,
  val healthVerifierThresholds: HealthVerifierThresholds,
)
