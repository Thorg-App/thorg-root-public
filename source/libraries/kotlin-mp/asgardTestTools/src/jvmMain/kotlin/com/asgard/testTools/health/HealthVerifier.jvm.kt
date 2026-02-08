package com.asgard.testTools.health

import com.asgard.core.health.HealthVerifier
import com.asgard.core.health.HealthVerifierThresholds
import com.asgard.core.out.OutFactory
import com.asgard.testTools.health.cpu.CpuHealthVerifier
import com.asgard.testTools.health.javaDeadLock.JavaThreadDeadlockHealthVerifier
import com.asgard.testTools.health.memory.MemoryHealthVerifier

actual fun combinedHealthVerifier(
  thresholds: HealthVerifierThresholds,
  outFactory: OutFactory,
): HealthVerifier =
  CheckpointVerifier(
    listOf(
      CpuHealthVerifier(thresholds.cpuLoadThreshold, outFactory),
      MemoryHealthVerifier(thresholds.memoryInMB),
      // Note this does not check co-routines deadlocking.
      JavaThreadDeadlockHealthVerifier(),
    ),
  )
