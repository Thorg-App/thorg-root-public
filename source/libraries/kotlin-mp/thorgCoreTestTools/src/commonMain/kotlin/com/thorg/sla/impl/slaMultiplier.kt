package com.thorg.sla.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.envNullabe
import com.thorg.sla.data.SLAConfigImpl
import kotlin.math.max

/** If there is no multiplier will return 1.0 which should keep the data as is. */
fun getSLAMultiplier(): Double {
  // We only want a single multiplier to be applied to avoid
  // accidental compounding effects.
  return max(
    getLocalSlaMultiplier(),
    getOSMultiplier(),
  )
}

/** [THORG_SLA_LOCAL_PERCENTILE_MULTIPLIER](thorg://notes/ysd09sbfrciyjlbr1x4hh0o)
 * To account for local machines running differently than build machine. */
@AnchorPoint("anchor_point.HnpR2JXomPoamxbRh2uTT1qn")
private fun getLocalSlaMultiplier(): Double {
  if (isUnderJenkins()) {
    // If running on Jenkins, we do not apply local multiplier.
    return 1.0
  }

  val envNullable = envNullabe("THORG_SLA_LOCAL_PERCENTILE_MULTIPLIER")
  return envNullable?.toDouble() ?: 1.0
}

private fun getOSMultiplier(): Double =
  when (SimplifiedOS.CURRENT) {
    SimplifiedOS.Unixy -> 1.0

    /**
     * Our current windows build box is much weaker than Mac/Linux.
     * Hence, making the SLAs much more permissive for Windows and we will
     * mostly focus on monitoring Mac performance. While we still want the
     * load tests to be able to run on Windows, even if they do take much longer.
     *
     * NOTE: 4.0 is not a benchmarked number but a VERY rough estimate.
     * */
    SimplifiedOS.Windows -> 4.0
  }

fun List<SLAConfigImpl>.applyMultiplierIfNeeded(): List<SLAConfigImpl> =
  this.map {
    it.applyMultiplier(getSLAMultiplier())
  }
