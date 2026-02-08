package com.asgard.testTools.health

import com.asgard.core.health.HealthVerifier
import com.asgard.core.health.HealthVerifierThresholds
import com.asgard.core.out.OutFactory

expect fun combinedHealthVerifier(
  thresholds: HealthVerifierThresholds,
  outFactory: OutFactory,
): HealthVerifier
