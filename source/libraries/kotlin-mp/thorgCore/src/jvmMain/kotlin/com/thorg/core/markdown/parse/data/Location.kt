package com.thorg.core.markdown.parse.data

/** Location in file. */
data class Location(
  val startOffsetZeroBasedInclusive: Int,
  val endOffsetExclusive: Int,
)
