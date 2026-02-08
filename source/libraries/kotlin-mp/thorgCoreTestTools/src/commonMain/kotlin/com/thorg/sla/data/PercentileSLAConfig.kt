package com.thorg.sla.data

/**
 * This SLA config is to be used when we are running a test multiple times
 * and getting actual Percentile values to assert against. */
data class PercentileSLAConfig(
  val howManyRuns: Int,
  val howManyNotes: Int,
  val expectedPercentiles: ValidationPercentiles,
  val shouldExclude: Boolean = false,
) {
  fun copyWithNewPercentile(percentile: ValidationPercentiles) =
    PercentileSLAConfig(
      howManyRuns = howManyRuns,
      howManyNotes = howManyNotes,
      expectedPercentiles = percentile,
      shouldExclude = shouldExclude,
    )
}
