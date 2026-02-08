package com.asgard.core.util.hash.data

import kotlinx.serialization.Serializable

@Serializable
data class Hash128(
  val part1: ULong,
  val part2: ULong,
) {
  override fun toString(): String = toHexString()

  /**
   * Convert to 32-character hex string (16 hex chars per ULong part)
   * */
  public fun toHexString(): String = "${part1.toString(16).padStart(16, '0')}${part2.toString(16).padStart(16, '0')}"

  public fun toHexStringWithPrefix(prefix: String): String = "$prefix${toHexString()}"
}
