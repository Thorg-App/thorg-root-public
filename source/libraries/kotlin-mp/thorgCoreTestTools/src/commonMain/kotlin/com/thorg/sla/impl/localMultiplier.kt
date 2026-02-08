package com.thorg.sla.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.envNullabe
import com.thorg.sla.data.PercentileSLAConfig
import com.thorg.sla.data.ValidationPercentiles

// TODO RENAME AS SLA MULTIPLIER

fun List<PercentileSLAConfig>.applyMultiplierIfNeeded(): List<PercentileSLAConfig> {
  val multiplier = getSLAMultiplier()

  return this.map {
    it.copyWithNewPercentile(
      ValidationPercentiles(
        p90 = it.expectedPercentiles.p90 * multiplier,
        p50 = it.expectedPercentiles.p50 * multiplier,
      ),
    )
  }
}

/** [Is running on Jenkins In Kotlin check](thorg://notes/k9415j3ujfdp5zzb5stagxa) */
@AnchorPoint("ap.k9415j3uj")
fun isUnderJenkins(): Boolean = envNullabe("BUILD_NUMBER") != null

/** [THORG_SLA_LOCAL_CPU_THRESHOLD_MULTIPLIER](thorg://notes/dxc6zcm0u06d1ubub0gk8le) */
@AnchorPoint("anchor_point.oIBb07KJD29mWYFD28BsDPbx")
fun getLocalCPUThresholdMultiplier(): Double {
  val envNullable = envNullabe("THORG_SLA_LOCAL_CPU_THRESHOLD_MULTIPLIER")

  return envNullable?.toDouble() ?: 1.0
}
