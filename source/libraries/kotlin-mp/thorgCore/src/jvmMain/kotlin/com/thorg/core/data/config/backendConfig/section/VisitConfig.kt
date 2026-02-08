package com.thorg.core.data.config.backendConfig.section

import kotlinx.serialization.Serializable

/**
 * External visit configuration. */
@Serializable
data class VisitConfig(
  /** Min Visitation Time: FOCUS event only gets recorded if you spent X amount of time within that note. [Min Visitation Time](thorg://notes/uuopjd9qtf8raq8b6dreoll) */
  val minVisitationTimeMillis: Long,
  /** Auto-unfocus TTL: After this duration without activity, a focused note will be automatically unfocused. [Auto Unfocus](thorg://notes/mxo8g632keryd5uutlxr87b) */
  val autoUnfocusTtlMillis: Long,
) {
  fun validateSanityCheck() {
    require(minVisitationTimeMillis >= 0)
    require(autoUnfocusTtlMillis >= 0)
  }
}
